package tests.server;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import server.AccessPolicy;
import server.AccountService;
import server.IssueRules;
import server.LegacyImporter;
import server.LoginFlow;
import server.LoginLimiter;
import server.IssueService;
import server.PasswordHasher;
import server.ServerConfig;
import server.SessionManager;
import server.WebApp;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;

public final class ServerSecurityTest {
    public static void runAll() throws Exception {
        testPasswordHashing();
        testRoleBoundaries();
        testSyntheticLoginFlow();
        testHttpLoginSmoke();
        testSessionControls();
        testIssueRules();
        testLegacyParsing();
    }

    private static void testPasswordHashing() {
        PasswordHasher hasher = new PasswordHasher();
        char[] password = "A long, unique passphrase!".toCharArray();
        String first = hasher.hash(password);
        String second = hasher.hash(password);
        require(!first.equals(second), "password hashes use independent salts");
        require(hasher.verify(password, first), "correct password verifies");
        require(!hasher.verify("incorrect passphrase".toCharArray(), first), "incorrect password is rejected");
        require(!hasher.verify(password, "plaintext"), "malformed password hash is rejected");
    }

    private static void testRoleBoundaries() {
        User reporter = new User(1, "riley", "Riley", Role.REPORTER, true);
        User otherReporter = new User(2, "casey", "Casey", Role.REPORTER, true);
        User developer = new User(3, "dev", "Dev", Role.DEVELOPER, true);
        User admin = new User(4, "ops", "Ops", Role.ADMIN, true);
        User disabledAdmin = new User(5, "disabled", "Disabled", Role.ADMIN, false);
        Issue issue = new Issue(1001, "Title", "Description", "Steps", "High", "Urgent",
                "In Progress", "riley", "dev", Instant.now(), List.of());

        require(AccessPolicy.canView(reporter, issue), "reporter can view own issue");
        require(!AccessPolicy.canView(otherReporter, issue), "reporter cannot view another account's issue");
        require(AccessPolicy.canView(developer, issue), "assigned developer can view issue");
        require(!AccessPolicy.canView(new User(6, "other", "Other", Role.DEVELOPER, true), issue),
                "unassigned developer cannot view issue");
        require(AccessPolicy.canView(admin, issue), "administrator can view all issues");
        require(!AccessPolicy.canView(disabledAdmin, issue), "disabled account cannot view issues");
        expectDenied(() -> AccessPolicy.requireRole(reporter, Role.ADMIN));
        expectDenied(() -> AccessPolicy.requireRole(disabledAdmin, Role.ADMIN));
    }

    private static void testSessionControls() {
        SessionManager manager = new SessionManager();
        User user = new User(21, "current", "Current", Role.REPORTER, true);
        SessionManager.Session first = manager.create(user);
        SessionManager.Session second = manager.create(user);
        require(!first.id().equals(second.id()), "each login receives a new session identifier");
        require(!first.csrfToken().equals(second.csrfToken()), "each session receives a separate CSRF token");
        require(manager.find(first.id()) != null, "new session is active");
        require(manager.refresh(first.id(), new User(21, "current", "Current", Role.ADMIN, true)).user().role() == Role.ADMIN,
                "session identity can refresh current account role");
        manager.revoke(first.id());
        require(manager.find(first.id()) == null, "logout revokes the session");
        require(manager.find(second.id()) != null, "revoking one session leaves another session intact");
        manager.revokeUser(user.id());
        require(manager.find(second.id()) == null, "account changes revoke every active session");

        LoginLimiter limiter = new LoginLimiter();
        for (int attempt = 0; attempt < 10; attempt++) {
            limiter.failed("127.0.0.1");
        }
        require(limiter.isBlocked("127.0.0.1"), "repeated failures throttle a client");
        limiter.succeeded("127.0.0.1");
        require(!limiter.isBlocked("127.0.0.1"), "successful login clears the failure window");
    }

        private static void testSyntheticLoginFlow() {
        LoginLimiter limiter = new LoginLimiter();
        User syntheticUser = new User(88, "synthetic_admin", "Synthetic Admin", Role.ADMIN, true);
        char[] syntheticPassword = "synthetic-only-test-value".toCharArray();
        LoginFlow.Authenticator fixture = (username, password) ->
            "synthetic_admin".equals(username) && java.util.Arrays.equals(password, syntheticPassword)
                ? syntheticUser : null;

        LoginFlow.Attempt success = authenticate("synthetic_admin", syntheticPassword, limiter, fixture);
        require(success.authenticated(), "synthetic valid account succeeds");
        require(success.status() == 303 && "/issues".equals(success.location()),
            "successful login transitions to the issue queue");
        SessionManager sessions = new SessionManager();
        SessionManager.Session session = sessions.create(success.user());
        require(sessions.find(session.id()) != null && !session.csrfToken().isBlank(),
            "successful login supplies an active session and CSRF token");

        char[] wrongPassword = "another-synthetic-value".toCharArray();
        LoginFlow.Attempt rejected = authenticate("synthetic_admin", wrongPassword, limiter, fixture);
        require(!rejected.authenticated() && rejected.status() == 401,
            "synthetic invalid password is rejected without creating a session");
        require("Username or password is not correct.".equals(rejected.message()),
            "invalid login returns generic visible feedback");
        require(!rejected.message().contains(new String(wrongPassword)),
            "invalid login feedback never reflects the supplied password");
        for (int attempt = 1; attempt < 10; attempt++) {
            authenticate("synthetic_admin", wrongPassword, limiter, fixture);
        }
        LoginFlow.Attempt throttled = authenticate("synthetic_admin", syntheticPassword, limiter, fixture);
        require(throttled.status() == 429 && !throttled.authenticated(),
            "rate-limited login does not authenticate even a valid synthetic account");
        }

        private static LoginFlow.Attempt authenticate(String username, char[] password, LoginLimiter limiter,
                               LoginFlow.Authenticator authenticator) {
        try {
            return LoginFlow.authenticate("synthetic-client", username, password, limiter, authenticator);
        } catch (java.sql.SQLException ex) {
            throw new AssertionError("Synthetic authenticator unexpectedly used SQL", ex);
        }
        }

    private static void testIssueRules() {
        IssueRules.validateCreate("Title", "Description", "Steps", "High", "Urgent");
        IssueRules.validateStatus("In Progress");
        expectInvalid(() -> IssueRules.validateCreate(" ", "Description", "Steps", "Low", "Low"));
        expectInvalid(() -> IssueRules.validateCreate("Title", "Description", "Steps", "Extreme", "Low"));
        expectInvalid(() -> IssueRules.validateCreate("x".repeat(121), "Description", "Steps", "Low", "Low"));
        expectInvalid(() -> IssueRules.validateStatus("Open"));
        expectInvalid(() -> AccountService.validateAccount("x", "Name", "short".toCharArray()));
    }

        private static void testHttpLoginSmoke() throws Exception {
        char[] syntheticPassword = "synthetic-http-test-value".toCharArray();
        User syntheticUser = new User(901, "synthetic_admin", "Synthetic Admin", Role.REPORTER, true);
        AccountService fakeAccounts = new AccountService(null, new PasswordHasher()) {
            @Override
            public User authenticate(String username, char[] password) {
            return "synthetic_admin".equals(username) && java.util.Arrays.equals(password, syntheticPassword)
                ? syntheticUser : null;
            }

            @Override
            public User currentUser(long id) {
            return id == syntheticUser.id() ? syntheticUser : null;
            }
        };
        IssueService fakeIssues = new IssueService(null) {
            @Override
            public List<Issue> list(User user, String query, String status, String sort, String direction) {
            return List.of();
            }
        };
        InetSocketAddress loopback = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0);
        ServerConfig config = new ServerConfig(loopback, false,
            "jdbc:postgresql://127.0.0.1:1/synthetic_test", "synthetic", "synthetic");
        WebApp app = new WebApp(config, fakeAccounts, fakeIssues);
        HttpServer server = app.createServer(loopback);
        server.start();
        try {
            URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(java.time.Duration.ofSeconds(3)).build();

            HttpResponse<String> denied = postLogin(client, base, "synthetic_admin<script>", "wrong-synthetic-password");
            require(denied.statusCode() == 401, "HTTP invalid login responds 401");
            require(denied.body().contains("Username or password is not correct."),
                "HTTP invalid login shows generic feedback");
            require(denied.body().contains("synthetic_admin&lt;script&gt;"),
                "failed login preserves the escaped username");
            require(!denied.body().contains("wrong-synthetic-password"),
                "failed login never returns the submitted password");
            require(denied.headers().firstValue("Set-Cookie").isEmpty(),
                "failed login does not issue a session cookie");
            HttpResponse<String> foreignOrigin = postLogin(client, base, "synthetic_admin", "wrong-synthetic-password",
                "https://untrusted.invalid");
            require(foreignOrigin.statusCode() == 403
                    && foreignOrigin.body().contains("Sign-in request could not be verified."),
                "login rejects explicit foreign origins with visible feedback");
            require(foreignOrigin.headers().firstValue("Set-Cookie").isEmpty(),
                "foreign-origin login does not issue a session cookie");

            HttpResponse<String> unauthenticated = client.send(
                HttpRequest.newBuilder(base.resolve("/issues")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            require(unauthenticated.statusCode() == 303
                    && "/login".equals(unauthenticated.headers().firstValue("Location").orElse("")),
                "protected issue queue redirects unauthenticated clients to login");

            HttpResponse<String> accepted = postLogin(client, base, "synthetic_admin", new String(syntheticPassword));
            require(accepted.statusCode() == 303
                    && "/issues".equals(accepted.headers().firstValue("Location").orElse("")),
                "HTTP successful login redirects to the issue queue");
            String setCookie = accepted.headers().firstValue("Set-Cookie").orElse("");
            require(setCookie.startsWith("bt_session=") && setCookie.contains("HttpOnly")
                    && setCookie.contains("SameSite=Strict"),
                "successful login issues an HttpOnly, SameSite session cookie");
            String cookie = setCookie.substring(0, setCookie.indexOf(';'));
            HttpResponse<String> protectedPage = client.send(HttpRequest.newBuilder(base.resolve("/issues"))
                    .header("Cookie", cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
            require(protectedPage.statusCode() == 200 && protectedPage.body().contains("Reported by me"),
                "session cookie opens the role-scoped protected issue page");
            require("no-store".equalsIgnoreCase(protectedPage.headers().firstValue("Cache-Control").orElse("")),
                "authenticated page is marked non-cacheable");
        } finally {
            server.stop(0);
            java.util.Arrays.fill(syntheticPassword, '\0');
        }
        }

        private static HttpResponse<String> postLogin(HttpClient client, URI base,
                               String username, String password) throws Exception {
            return postLogin(client, base, username, password, base.toString());
        }

        private static HttpResponse<String> postLogin(HttpClient client, URI base,
                                                       String username, String password, String origin) throws Exception {
            HttpResponse<String> loginPage = client.send(HttpRequest.newBuilder(base.resolve("/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
            String marker = "name=\"loginToken\" value=\"";
            int tokenStart = loginPage.body().indexOf(marker);
            require(tokenStart >= 0, "login form includes a one-use request token");
            tokenStart += marker.length();
            int tokenEnd = loginPage.body().indexOf('"', tokenStart);
            String loginToken = loginPage.body().substring(tokenStart, tokenEnd);
        String form = "username=" + java.net.URLEncoder.encode(username, StandardCharsets.UTF_8)
                + "&password=" + java.net.URLEncoder.encode(password, StandardCharsets.UTF_8)
                + "&loginToken=" + java.net.URLEncoder.encode(loginToken, StandardCharsets.UTF_8);
        return client.send(HttpRequest.newBuilder(base.resolve("/login"))
                        .header("Origin", origin)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(),
            HttpResponse.BodyHandlers.ofString());
        }

    private static void testLegacyParsing() {
        Path file = null;
        try {
            file = Files.createTempFile("legacy-issues-", ".db");
            String issue = String.join("\t", "I", "1207", "2026-04-04T10:15:00",
                    encode("Line one\nLine two"), encode("Details"), encode("Step 1"),
                    "High", "Urgent", encode("In Progress"), encode("reporter"), encode("dev"));
            String history = String.join("\t", "H", "1207", "2026-04-04T10:18:00", encode("Status changed to In Progress"));
            Files.writeString(file, issue + "\n" + history + "\n", StandardCharsets.UTF_8);
            String original = Files.readString(file, StandardCharsets.UTF_8);
            List<LegacyImporter.LegacyIssue> parsed = LegacyImporter.parse(file);
            require(parsed.size() == 1, "legacy issue is parsed");
            require(parsed.get(0).id() == 1207, "legacy issue ID is retained");
            require(parsed.get(0).title().equals("Line one\nLine two"), "legacy content round-trips");
            require(parsed.get(0).history().size() == 1, "legacy history is parsed");
            require(Files.readString(file, StandardCharsets.UTF_8).equals(original), "legacy source stays unchanged");
        } catch (java.io.IOException ex) {
            throw new AssertionError("Legacy parsing test failed", ex);
        } finally {
            if (file != null) {
                try {
                    Files.deleteIfExists(file);
                } catch (java.io.IOException ex) {
                    throw new AssertionError("Could not clean test data", ex);
                }
            }
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static void expectInvalid(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected invalid input to be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected validation result.
        }
    }

    private static void expectDenied(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected role check to deny the action");
        } catch (SecurityException expected) {
            // Expected authorization result.
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Security test failed: " + message);
        }
    }
}