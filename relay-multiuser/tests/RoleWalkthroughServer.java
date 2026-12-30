package tests;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import server.AccessPolicy;
import server.AccountService;
import server.IssueService;
import server.Models.History;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;
import server.PasswordHasher;
import server.ServerConfig;
import server.WebApp;

public final class RoleWalkthroughServer {
    private static final User ADMIN = new User(9100, "walkthrough_admin", "Morgan Admin", Role.ADMIN, true);
    private static final User REPORTER = new User(9101, "walkthrough_reporter", "Riley Reporter", Role.REPORTER, true);
    private static final User DEVELOPER = new User(9102, "walkthrough_developer", "Jordan Developer", Role.DEVELOPER, true);
    private static final User SECOND_REPORTER = new User(9103, "walkthrough_other", "Casey Reporter", Role.REPORTER, true);
    private static final List<User> ACCOUNTS = List.of(ADMIN, REPORTER, DEVELOPER, SECOND_REPORTER);
    private static final List<Issue> ISSUES = List.of(
            new Issue(4201, "CSV export omits filtered rows",
                    "Exporting the filtered issue list produces an incomplete CSV file.",
                    "1. Open the issue register.\n2. Filter by Open.\n3. Export the visible rows.",
                    "High", "Urgent", "Open", REPORTER.username(), "Unassigned",
                    Instant.parse("2026-03-16T14:20:00Z"),
                    List.of(new History(Instant.parse("2026-03-16T14:20:00Z"), "Issue created", REPORTER.username()))),
            new Issue(4202, "Session expires after returning to a tab",
                    "A signed-in user is unexpectedly returned to the sign-in page.",
                    "1. Sign in.\n2. Leave the tab idle.\n3. Return and open an issue.",
                    "Medium", "High", "In Progress", REPORTER.username(), DEVELOPER.username(),
                    Instant.parse("2026-03-15T10:05:00Z"),
                    List.of(new History(Instant.parse("2026-03-15T10:05:00Z"), "Issue created", REPORTER.username()),
                            new History(Instant.parse("2026-03-15T10:30:00Z"), "Assigned to " + DEVELOPER.username(), ADMIN.username()),
                            new History(Instant.parse("2026-03-15T11:00:00Z"), "Status changed to In Progress", DEVELOPER.username()))),
            new Issue(4203, "Status label is clipped on narrow screens",
                    "The issue status label overlaps the owner column on a compact viewport.",
                    "1. Set a narrow browser viewport.\n2. Open the issue register.",
                    "Low", "Medium", "Testing", SECOND_REPORTER.username(), DEVELOPER.username(),
                    Instant.parse("2026-03-14T09:10:00Z"),
                    List.of(new History(Instant.parse("2026-03-14T09:10:00Z"), "Issue created", SECOND_REPORTER.username()),
                            new History(Instant.parse("2026-03-14T09:40:00Z"), "Assigned to " + DEVELOPER.username(), ADMIN.username()),
                            new History(Instant.parse("2026-03-14T10:15:00Z"), "Status changed to Testing", DEVELOPER.username()))));

    private RoleWalkthroughServer() {
    }

    public static void main(String[] args) throws Exception {
        AccountService fakeAccounts = new AccountService(null, new PasswordHasher()) {
            @Override
            public User authenticate(String username, char[] password) {
                if (password == null || password.length < 12) {
                    return null;
                }
                return ACCOUNTS.stream().filter(user -> user.username().equals(username)).findFirst().orElse(null);
            }

            @Override
            public User currentUser(long id) {
                return ACCOUNTS.stream().filter(user -> user.id() == id && user.active()).findFirst().orElse(null);
            }

            @Override
            public List<User> listAccounts() {
                return ACCOUNTS;
            }

            @Override
            public List<User> activeDevelopers() {
                return ACCOUNTS.stream().filter(user -> user.active() && user.role() == Role.DEVELOPER).toList();
            }
        };

        IssueService fakeIssues = new IssueService(null) {
            @Override
            public List<Issue> list(User user, String query, String status, String sort, String direction) {
                String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
                return ISSUES.stream()
                        .filter(issue -> AccessPolicy.canView(user, issue))
                        .filter(issue -> status == null || status.isBlank() || status.equals(issue.status()))
                        .filter(issue -> needle.isEmpty() || (issue.title() + " " + issue.description() + " "
                                + issue.id() + " " + issue.reporter() + " " + issue.assignedDeveloper())
                                .toLowerCase(Locale.ROOT).contains(needle))
                        .toList();
            }

            @Override
            public Issue find(User user, long id) {
                return ISSUES.stream().filter(issue -> issue.id() == id)
                        .filter(issue -> AccessPolicy.canView(user, issue)).findFirst().orElse(null);
            }
        };

        InetSocketAddress address = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0);
        ServerConfig config = new ServerConfig(address, false,
                "jdbc:postgresql://127.0.0.1:1/walkthrough_test", "synthetic", "synthetic");
        HttpServer server = new WebApp(config, fakeAccounts, fakeIssues).createServer(address);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        System.out.println("Synthetic role fixture listening at http://127.0.0.1:" + server.getAddress().getPort()
            + "; use only walkthrough_* usernames and an ephemeral placeholder password.");
    }
}