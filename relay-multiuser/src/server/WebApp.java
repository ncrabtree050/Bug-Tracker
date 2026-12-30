package server;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import server.Models.History;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;
import server.SessionManager.Session;

public final class WebApp {
    private static final String COOKIE = "bt_session";
    private static final int MAX_BODY_BYTES = 24 * 1024;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.systemDefault());
    private final ServerConfig config;
    private final AccountService accounts;
    private final IssueService issues;
    private final SessionManager sessions = new SessionManager();
    private final LoginLimiter loginLimiter = new LoginLimiter();
    private final LoginFormTokens loginFormTokens = new LoginFormTokens();

    public WebApp(ServerConfig config, AccountService accounts, IssueService issues) {
        this.config = config;
        this.accounts = accounts;
        this.issues = issues;
    }

    void start() throws IOException {
        HttpServer server = createServer(config.address());
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Issue Desk listening on http://" + config.address().getHostString() + ":"
                + config.address().getPort() + "/ (database configured; no credentials printed).");
    }

    public HttpServer createServer(java.net.InetSocketAddress address) throws IOException {
        HttpServer server = HttpServer.create(address, 64);
        server.createContext("/", this::handle);
        return server;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
        String path = exchange.getRequestURI().getPath();
        try {
            if ("GET".equals(exchange.getRequestMethod()) && "/assets/app.css".equals(path)) {
                sendAsset(exchange);
                return;
            }
            if ("GET".equals(exchange.getRequestMethod()) && "/login".equals(path)) {
                Session current = session(exchange);
                if (current != null) {
                    redirect(exchange, "/issues");
                } else {
                    html(exchange, 200, loginPage(""));
                }
                return;
            }
            if ("POST".equals(exchange.getRequestMethod()) && "/login".equals(path)) {
                login(exchange);
                return;
            }
            Session session = session(exchange);
            if (session == null) {
                if ("GET".equals(exchange.getRequestMethod())) {
                    redirect(exchange, "/login");
                } else {
                    html(exchange, 401, loginPage("Sign in to continue."));
                }
                return;
            }
            if ("POST".equals(exchange.getRequestMethod())) {
                Map<String, String> form = requireCsrf(exchange, session);
                post(exchange, path, session, form);
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                html(exchange, 405, errorPage(session, "Method not allowed."));
                return;
            }
            get(exchange, path, session);
        } catch (IllegalArgumentException ex) {
            Session current = storedSession(exchange);
            html(exchange, 400, current == null ? loginPage(ex.getMessage()) : errorPage(current, ex.getMessage()));
        } catch (SecurityException ex) {
            Session current = storedSession(exchange);
            if (current == null) {
                redirect(exchange, "/login");
            } else {
                html(exchange, 403, errorPage(current, ex.getMessage()));
            }
        } catch (SQLException ex) {
            System.err.println("Database request failed: " + ex.getSQLState());
            Session current = storedSession(exchange);
            String page = current == null ? loginPage("The database is temporarily unavailable.")
                    : errorPage(current, "The database is temporarily unavailable. Check the service configuration.");
            html(exchange, 503, page);
        } catch (RuntimeException ex) {
            System.err.println("Request failed: " + ex.getClass().getSimpleName());
            Session current = storedSession(exchange);
            html(exchange, 500, current == null ? loginPage("The request could not be completed.")
                    : errorPage(current, "The request could not be completed."));
        }
        }
    }

    private void login(HttpExchange exchange) throws IOException, SQLException {
        Map<String, String> form = form(readBody(exchange));
        String submittedUsername = form.getOrDefault("username", "");
        if (!isOriginAllowed(exchange)) {
            html(exchange, 403, loginPage("Sign-in request could not be verified. Reload the page and try again.",
                    submittedUsername));
            return;
        }
        if (!loginFormTokens.consume(form.get("loginToken"))) {
            html(exchange, 403, loginPage("This sign-in form expired. Reload the page and try again.",
                    submittedUsername));
            return;
        }
        String source = exchange.getRemoteAddress().getAddress().getHostAddress();
        String client = source + ":" + submittedUsername.trim().toLowerCase(java.util.Locale.ROOT);
        char[] password = form.getOrDefault("password", "").toCharArray();
        try {
            LoginFlow.Attempt attempt = LoginFlow.authenticate(client, form.get("username"), password,
                    loginLimiter, accounts::authenticate);
            if (!attempt.authenticated()) {
                html(exchange, attempt.status(), loginPage(attempt.message(), form.getOrDefault("username", "")));
                return;
            }
            sessions.revoke(cookieValue(exchange, COOKIE));
            Session session = sessions.create(attempt.user());
            setCookie(exchange, session.id(), SessionManager.LIFETIME.toSeconds());
            redirect(exchange, attempt.location());
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }

    private void get(HttpExchange exchange, String path, Session session) throws SQLException, IOException {
        if ("/".equals(path) || "/issues".equals(path)) {
            Map<String, String> query = form(exchange.getRequestURI().getRawQuery());
            List<Issue> results = issues.list(session.user(), query.get("q"), query.get("status"),
                    query.get("sort"), query.get("dir"));
            html(exchange, 200, issuePage(session, results, query));
            return;
        }
        if (path.matches("/issues/[0-9]+")) {
            long id = Long.parseLong(path.substring("/issues/".length()));
            Issue issue = issues.find(session.user(), id);
            if (issue == null) {
                html(exchange, 404, errorPage(session, "Issue not found."));
                return;
            }
            html(exchange, 200, detailPage(session, issue));
            return;
        }
        if ("/admin/accounts".equals(path)) {
            AccessPolicy.requireRole(session.user(), Role.ADMIN);
            html(exchange, 200, accountsPage(session, accounts.listAccounts(), ""));
            return;
        }
        html(exchange, 404, errorPage(session, "Page not found."));
    }

    private void post(HttpExchange exchange, String path, Session session, Map<String, String> form) throws SQLException, IOException {
        if ("/logout".equals(path)) {
            sessions.revoke(session.id());
            clearCookie(exchange);
            redirect(exchange, "/login");
            return;
        }
        if ("/issues".equals(path)) {
            Issue issue = issues.create(session.user(), form.get("title"), form.get("description"),
                    form.get("steps"), form.get("severity"), form.get("priority"));
            redirect(exchange, "/issues/" + issue.id());
            return;
        }
        if (path.matches("/issues/[0-9]+/assign")) {
            String[] parts = path.split("/");
            issues.assign(session.user(), Long.parseLong(parts[2]), parseLong(form.get("developerId"), "Developer"));
            redirect(exchange, "/issues/" + parts[2]);
            return;
        }
        if (path.matches("/issues/[0-9]+/status")) {
            String[] parts = path.split("/");
            issues.updateStatus(session.user(), Long.parseLong(parts[2]), form.get("status"));
            redirect(exchange, "/issues/" + parts[2]);
            return;
        }
        if ("/admin/accounts".equals(path)) {
            AccessPolicy.requireRole(session.user(), Role.ADMIN);
            char[] password = form.getOrDefault("password", "").toCharArray();
            try {
                accounts.createAccount(session.user(), form.get("username"), form.get("displayName"),
                        Role.parse(form.get("role")), password);
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
            redirect(exchange, "/admin/accounts");
            return;
        }
        if (path.matches("/admin/accounts/[0-9]+")) {
            AccessPolicy.requireRole(session.user(), Role.ADMIN);
            char[] password = form.getOrDefault("password", "").toCharArray();
            try {
                long accountId = parseLong(path.substring("/admin/accounts/".length()), "Account");
                accounts.updateAccount(accountId,
                        session.user(), Role.parse(form.get("role")), "true".equals(form.get("active")), password);
                sessions.revokeUser(accountId);
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
            redirect(exchange, "/admin/accounts");
            return;
        }
        html(exchange, 404, errorPage(session, "Action not found."));
    }

    private Session session(HttpExchange exchange) throws SQLException {
        String id = cookieValue(exchange, COOKIE);
        Session session = sessions.find(id);
        if (session == null) {
            return null;
        }
        User current = accounts.currentUser(session.user().id());
        if (current == null) {
            sessions.revoke(id);
            clearCookie(exchange);
            return null;
        }
        return sessions.refresh(id, current);
    }

    private Session storedSession(HttpExchange exchange) {
        return sessions.find(cookieValue(exchange, COOKIE));
    }

    private Map<String, String> requireCsrf(HttpExchange exchange, Session session) throws IOException {
        Map<String, String> values = form(readBody(exchange));
        String supplied = values.getOrDefault("csrf", "");
        boolean valid = MessageDigest.isEqual(session.csrfToken().getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new SecurityException("Your session form token expired. Reload the page and try again.");
        }
        if (!isOriginAllowed(exchange)) {
            throw new SecurityException("Cross-origin form submission rejected.");
        }
        return values;
    }

    private boolean isOriginAllowed(HttpExchange exchange) {
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        String host = exchange.getRequestHeaders().getFirst("Host");
        if (origin == null || "null".equalsIgnoreCase(origin)) {
            return true;
        }
        try {
            URI originUri = URI.create(origin);
            return host != null && host.equalsIgnoreCase(originUri.getRawAuthority())
                    && ("http".equalsIgnoreCase(originUri.getScheme())
                            || "https".equalsIgnoreCase(originUri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String loginPage(String error) {
        return loginPage(error, "");
    }

    private String loginPage(String error, String username) {
        return loginPage(error, username, loginFormTokens.issue());
    }

    private String loginPage(String error, String username, String token) {
        String body = "<main class=\"signin\"><a class=\"brand brand-login\" href=\"/login\"><span class=\"brand-mark\">R</span><span>relay<span class=\"brand-dot\">.</span></span></a>"
                + "<p class=\"eyebrow\">ISSUE OPERATIONS</p><h1>Good work starts with a clear signal.</h1>"
                + "<p class=\"signin-copy\">Sign in to your team's issue desk.</p>" + alert(error)
                + "<form class=\"signin-form\" method=\"post\" action=\"/login\"><input type=\"hidden\" name=\"loginToken\" value=\"" + attr(token) + "\"><label>Username<input name=\"username\" value=\"" + attr(username) + "\" autocomplete=\"username\" required maxlength=\"32\" autofocus></label>"
                + "<label>Password<input type=\"password\" name=\"password\" autocomplete=\"current-password\" required></label>"
                + "<button class=\"button button-primary button-wide\" type=\"submit\">Sign in <span aria-hidden=\"true\">&rarr;</span></button></form>"
                + "<p class=\"signin-foot\">Accounts are issued by your workspace administrator.</p></main>";
        return document("Sign in | Relay", body, null, null);
    }

    private String issuePage(Session session, List<Issue> rows, Map<String, String> filters) throws SQLException {
        User user = session.user();
        boolean admin = user.role() == Role.ADMIN;
        boolean reporter = user.role() == Role.REPORTER;
        long open = rows.stream().filter(issue -> "Open".equals(issue.status())).count();
        long active = rows.stream().filter(issue -> List.of("Assigned", "In Progress", "Testing").contains(issue.status())).count();
        long resolved = rows.stream().filter(issue -> List.of("Resolved", "Closed").contains(issue.status())).count();
        String title = admin ? "All issues" : reporter ? "Reported by me" : "My work queue";
        String subtitle = admin ? "Triage, assign and keep the whole queue moving." : reporter
                ? "Track the issues you have sent to the team." : "Your assigned work, from intake to resolution.";
        StringBuilder body = new StringBuilder("<main class=\"workspace\"><div class=\"page-heading\"><div><p class=\"eyebrow\">WORKSPACE / QUEUE</p><h1>")
                .append(esc(title)).append("</h1><p class=\"lede\">").append(esc(subtitle)).append("</p></div><div class=\"heading-meta\"><span class=\"live-dot\"></span>Synced to workspace</div></div>")
                .append("<section class=\"metric-row\"><div class=\"metric\"><span>Visible issues</span><strong>").append(rows.size()).append("</strong><small>Current view</small></div>")
                .append("<div class=\"metric metric-open\"><span>Open</span><strong>").append(open).append("</strong><small>Awaiting next step</small></div>")
                .append("<div class=\"metric metric-active\"><span>In motion</span><strong>").append(active).append("</strong><small>Assigned or being tested</small></div>")
                .append("<div class=\"metric metric-done\"><span>Resolved</span><strong>").append(resolved).append("</strong><small>Closed or resolved</small></div></section>");
        if (reporter) {
            body.append(createIssueForm(session));
        }
        if (admin) {
            long unassigned = rows.stream().filter(issue -> "Open".equals(issue.status()) && "Unassigned".equals(issue.assignedDeveloper())).count();
            body.append("<div class=\"queue-note\"><span class=\"queue-mark\">!</span><span><strong>").append(unassigned)
                    .append(unassigned == 1 ? " issue needs" : " issues need").append(" triage</strong><small>Open items without an owner</small></span><a href=\"/admin/accounts\">Manage accounts <span aria-hidden=\"true\">&rarr;</span></a></div>");
        }
        body.append("<section class=\"queue-section\"><div class=\"section-heading\"><div><p class=\"eyebrow\">ISSUE REGISTER</p><h2>")
                .append(rows.size()).append(" records</h2></div><span class=\"section-note\">Select a row to inspect activity</span></div>")
                .append(filterForm(filters)).append(issueTable(rows, filters, admin)).append("</section></main>");
        return document(esc(title) + " | Relay", body.toString(), session, "issues");
    }

    private String createIssueForm(Session session) {
        return "<details class=\"create-panel\"><summary><span class=\"summary-icon\">+</span><span><strong>Report an issue</strong><small>Send a clear, reproducible signal to the team.</small></span><span class=\"summary-arrow\">&darr;</span></summary>"
                + "<form class=\"issue-form\" method=\"post\" action=\"/issues\">" + csrf(session)
                + "<label class=\"field-wide\">Issue title<input name=\"title\" maxlength=\"120\" required placeholder=\"Short, specific summary\"></label>"
                + "<label>Description<textarea name=\"description\" maxlength=\"4000\" rows=\"3\" required></textarea></label>"
                + "<label>Steps to reproduce<textarea name=\"steps\" maxlength=\"4000\" rows=\"3\" required></textarea></label>"
                + "<label>Severity<select name=\"severity\"><option>Low</option><option>Medium</option><option selected>High</option><option>Critical</option></select></label>"
                + "<label>Priority<select name=\"priority\"><option>Low</option><option>Medium</option><option selected>High</option><option>Urgent</option></select></label>"
                + "<div class=\"form-actions field-wide\"><button class=\"button button-primary\" type=\"submit\">Submit issue</button></div></form></details>";
    }

    private String filterForm(Map<String, String> filters) {
        String selected = filters.getOrDefault("status", "");
        StringBuilder html = new StringBuilder("<form class=\"filters\" method=\"get\" action=\"/issues\"><label class=\"search-field\"><span class=\"search-icon\" aria-hidden=\"true\"></span><input name=\"q\" value=\"")
                .append(attr(filters.getOrDefault("q", ""))).append("\" placeholder=\"Search title, issue ID, description or owner\" aria-label=\"Search issues\"></label><label class=\"status-filter\"><span>Status</span><select name=\"status\"><option value=\"\">All statuses</option>");
        for (String status : IssueService.statuses()) {
            html.append("<option value=\"").append(attr(status)).append("\"")
                    .append(status.equals(selected) ? " selected" : "").append(">").append(esc(status)).append("</option>");
        }
        return html.append("</select></label><button class=\"button button-outline\" type=\"submit\">Filter</button>")
                .append("<a class=\"clear-filter\" href=\"/issues\">Clear</a></form>").toString();
    }

    private String issueTable(List<Issue> rows, Map<String, String> filters, boolean admin) {
        StringBuilder html = new StringBuilder("<div class=\"table-scroll\"><table class=\"issue-table\"><thead><tr>");
        html.append(heading("id", "ID", filters));
        html.append(heading("title", "Issue", filters));
        html.append(heading("status", "Status", filters));
        html.append(heading("severity", "Severity", filters));
        html.append(heading("priority", "Priority", filters));
        if (admin) {
            html.append(heading("reporter", "Reported by", filters));
            html.append(heading("developer", "Owner", filters));
        }
        html.append(heading("created", "Created", filters)).append("</tr></thead><tbody>");
        if (rows.isEmpty()) {
            html.append("<tr><td class=\"empty-state\" colspan=\"").append(admin ? 8 : 6).append("\">No issues match this view. Try clearing a filter or submit a new report.</td></tr>");
        }
        for (Issue issue : rows) {
            html.append("<tr><td class=\"issue-id\"><a href=\"/issues/").append(issue.id()).append("\">#").append(issue.id())
                    .append("</a></td><td class=\"issue-title\"><a href=\"/issues/").append(issue.id()).append("\"><strong>")
                    .append(esc(issue.title())).append("</strong><small>").append(esc(issue.description().replace('\n', ' '))).append("</small></a></td>")
                    .append("<td><span class=\"status status-").append(cssToken(issue.status())).append("\">").append(esc(issue.status())).append("</span></td>")
                    .append("<td><span class=\"severity-dot severity-").append(cssToken(issue.severity())).append("\"></span>").append(esc(issue.severity())).append("</td>")
                    .append("<td>").append(esc(issue.priority())).append("</td>");
            if (admin) {
                html.append("<td>").append(esc(issue.reporter())).append("</td><td>").append(esc(issue.assignedDeveloper())).append("</td>");
            }
            html.append("<td class=\"date-cell\">").append(DATE_FORMAT.format(issue.createdAt())).append("</td></tr>");
        }
        return html.append("</tbody></table></div>").toString();
    }

    private String heading(String column, String label, Map<String, String> filters) {
        String current = filters.getOrDefault("sort", "id");
        String direction = filters.getOrDefault("dir", "desc");
        String next = current.equals(column) && "asc".equalsIgnoreCase(direction) ? "desc" : "asc";
        String query = "?q=" + encode(filters.getOrDefault("q", "")) + "&status=" + encode(filters.getOrDefault("status", ""))
                + "&sort=" + encode(column) + "&dir=" + next;
        return "<th><a href=\"/issues" + query + "\">" + esc(label)
                + (current.equals(column) ? " <span aria-hidden=\"true\">" + ("asc".equalsIgnoreCase(direction) ? "&uarr;" : "&darr;") + "</span>" : "")
                + "</a></th>";
    }

    private String detailPage(Session session, Issue issue) throws SQLException {
        StringBuilder body = new StringBuilder("<main class=\"workspace detail-workspace\"><a class=\"back-link\" href=\"/issues\">&larr; Back to issue register</a><div class=\"detail-heading\"><div><p class=\"eyebrow\">ISSUE / #")
                .append(issue.id()).append("</p><h1>").append(esc(issue.title())).append("</h1><p class=\"lede\">Reported by ").append(esc(issue.reporter()))
                .append(" &middot; ").append(DATE_FORMAT.format(issue.createdAt())).append("</p></div><span class=\"status status-").append(cssToken(issue.status())).append("\">")
                .append(esc(issue.status())).append("</span></div><div class=\"detail-grid\"><section class=\"detail-main\"><div class=\"detail-block\"><p class=\"eyebrow\">DESCRIPTION</p><p class=\"preserve\">")
                .append(esc(issue.description())).append("</p></div><div class=\"detail-block\"><p class=\"eyebrow\">STEPS TO REPRODUCE</p><p class=\"preserve\">")
                .append(esc(issue.stepsToReproduce())).append("</p></div><section class=\"history-panel\"><div class=\"section-heading\"><div><p class=\"eyebrow\">ACTIVITY</p><h2>History</h2></div><span class=\"section-note\">").append(issue.history().size()).append(" events</span></div><ol class=\"history-list\">");
        for (History entry : issue.history()) {
            body.append("<li><span class=\"history-dot\"></span><div><strong>").append(esc(entry.event())).append("</strong><small>")
                    .append(entry.actor() == null ? "Legacy record" : esc(entry.actor())).append(" &middot; ").append(DATE_FORMAT.format(entry.occurredAt())).append("</small></div></li>");
        }
        body.append("</ol></section></section><aside class=\"detail-aside\"><p class=\"eyebrow\">DETAILS</p><dl><div><dt>Severity</dt><dd><span class=\"severity-dot severity-").append(cssToken(issue.severity())).append("\"></span>").append(esc(issue.severity()))
                .append("</dd></div><div><dt>Priority</dt><dd>").append(esc(issue.priority())).append("</dd></div><div><dt>Reporter</dt><dd>").append(esc(issue.reporter()))
                .append("</dd></div><div><dt>Assigned to</dt><dd>").append(esc(issue.assignedDeveloper())).append("</dd></div></dl>");
        if (session.user().role() == Role.ADMIN) {
            body.append("<form class=\"side-action\" method=\"post\" action=\"/issues/").append(issue.id()).append("/assign\">").append(csrf(session))
                    .append("<label>Assign developer<select name=\"developerId\" required><option value=\"\">Choose an active developer</option>");
            for (User developer : accounts.activeDevelopers()) {
                body.append("<option value=\"").append(developer.id()).append("\"").append(developer.username().equals(issue.assignedDeveloper()) ? " selected" : "")
                        .append(">").append(esc(developer.displayName())).append(" (@").append(esc(developer.username())).append(")</option>");
            }
            body.append("</select></label><button class=\"button button-primary button-wide\" type=\"submit\">Assign issue</button></form>");
        } else if (session.user().role() == Role.DEVELOPER) {
            body.append("<form class=\"side-action\" method=\"post\" action=\"/issues/").append(issue.id()).append("/status\">").append(csrf(session))
                    .append("<label>Update status<select name=\"status\">");
            for (String status : List.of("Assigned", "In Progress", "Testing", "Resolved", "Closed")) {
                body.append("<option").append(status.equals(issue.status()) ? " selected" : "").append(">").append(esc(status)).append("</option>");
            }
            body.append("</select></label><button class=\"button button-primary button-wide\" type=\"submit\">Save status</button></form>");
        }
        body.append("</aside></div></main>");
        return document("Issue #" + issue.id() + " | Relay", body.toString(), session, "issues");
    }

    private String accountsPage(Session session, List<User> users, String error) {
        StringBuilder body = new StringBuilder("<main class=\"workspace\"><div class=\"page-heading\"><div><p class=\"eyebrow\">WORKSPACE / ACCESS</p><h1>Accounts</h1><p class=\"lede\">Issue and maintain named team access. Roles are checked on every request.</p></div><span class=\"heading-count\">")
                .append(users.size()).append(" accounts</span></div><section class=\"account-create\"><div><p class=\"eyebrow\">NEW TEAM MEMBER</p><h2>Create account</h2><p>Set a temporary password and share it through your approved channel.</p></div><form method=\"post\" action=\"/admin/accounts\" class=\"account-form\">")
                .append(csrf(session)).append("<label>Username<input name=\"username\" minlength=\"3\" maxlength=\"32\" pattern=\"[A-Za-z0-9._-]+\" required></label><label>Display name<input name=\"displayName\" maxlength=\"80\" required></label><label>Role<select name=\"role\"><option value=\"REPORTER\">Reporter</option><option value=\"DEVELOPER\">Developer</option><option value=\"ADMIN\">Admin</option></select></label><label>Initial password<input name=\"password\" type=\"password\" minlength=\"12\" maxlength=\"128\" autocomplete=\"new-password\" required></label><button class=\"button button-primary\" type=\"submit\">Create account</button></form></section>")
                .append(alert(error)).append("<section class=\"queue-section account-list\"><div class=\"section-heading\"><div><p class=\"eyebrow\">ACCESS DIRECTORY</p><h2>People and roles</h2></div><span class=\"section-note\">Passwords are never shown</span></div><div class=\"account-rows\">");
        for (User user : users) {
            body.append("<article class=\"account-row\"><div class=\"account-identity\"><span class=\"avatar\">").append(esc(user.displayName().substring(0, 1).toUpperCase(java.util.Locale.ROOT)))
                    .append("</span><div><strong>").append(esc(user.displayName())).append("</strong><small>@").append(esc(user.username())).append("</small></div></div><form method=\"post\" action=\"/admin/accounts/").append(user.id()).append("\" class=\"account-edit\">").append(csrf(session))
                    .append("<select name=\"role\" aria-label=\"Role for ").append(attr(user.username())).append("\">");
            for (Role role : Role.values()) {
                body.append("<option value=\"").append(role.name()).append("\"").append(role == user.role() ? " selected" : "").append(">").append(roleLabel(role)).append("</option>");
            }
            body.append("</select><label class=\"active-toggle\"><input type=\"checkbox\" name=\"active\" value=\"true\"").append(user.active() ? " checked" : "").append("><span>Active</span></label><input class=\"reset-password\" type=\"password\" name=\"password\" minlength=\"12\" maxlength=\"128\" autocomplete=\"new-password\" placeholder=\"Optional password reset\" aria-label=\"Optional password reset for ").append(attr(user.username())).append("\"><button class=\"button button-outline button-small\" type=\"submit\">Save</button></form></article>");
        }
        return document("Accounts | Relay", body.append("</div></section></main>").toString(), session, "accounts");
    }

    private String errorPage(Session session, String message) {
        String body = "<main class=\"workspace error-workspace\"><p class=\"eyebrow\">REQUEST STATUS</p><h1>We couldn't complete that.</h1>"
                + alert(message) + "<a class=\"button button-outline\" href=\"/issues\">Return to issue register</a></main>";
        return document("Request status | Relay", body, session, "");
    }

    private String document(String title, String body, Session session, String active) {
        StringBuilder html = new StringBuilder("<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><meta name=\"color-scheme\" content=\"light\"><title>")
                .append(esc(title)).append("</title><link rel=\"stylesheet\" href=\"/assets/app.css\"></head><body>");
        if (session != null) {
            User user = session.user();
            html.append("<header class=\"topbar\"><a class=\"brand\" href=\"/issues\"><span class=\"brand-mark\">R</span><span>relay<span class=\"brand-dot\">.</span></span></a><nav class=\"primary-nav\"><a class=\"")
                    .append("issues".equals(active) ? "current" : "").append("\" href=\"/issues\">Issue register</a>");
            if (user.role() == Role.ADMIN) {
                html.append("<a class=\"").append("accounts".equals(active) ? "current" : "").append("\" href=\"/admin/accounts\">Accounts</a>");
            }
            html.append("</nav><div class=\"user-tools\"><span class=\"user-role\">").append(roleLabel(user.role())).append(" access</span><span class=\"user-name\">").append(esc(user.displayName()))
                    .append("</span><form method=\"post\" action=\"/logout\">").append(csrf(session)).append("<button class=\"icon-button\" type=\"submit\" aria-label=\"Sign out\" title=\"Sign out\">&#8599;</button></form></div></header>");
        }
        return html.append(body).append("<footer class=\"site-footer\"><span>RELAY ISSUE DESK</span><span>Shared queue &middot; recorded history</span></footer></body></html>").toString();
    }

    private String csrf(Session session) {
        return "<input type=\"hidden\" name=\"csrf\" value=\"" + attr(session.csrfToken()) + "\">";
    }

    private String alert(String message) {
        return message == null || message.isBlank() ? "" : "<div class=\"alert\" role=\"alert\">" + esc(message) + "</div>";
    }

    private String roleLabel(Role role) {
        return switch (role) {
            case ADMIN -> "Admin";
            case REPORTER -> "Reporter";
            case DEVELOPER -> "Developer";
        };
    }

    private static String cssToken(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
    }

    private static String esc(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String attr(String value) {
        return esc(value);
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static long parseLong(String value, String field) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException | NullPointerException ex) {
            throw new IllegalArgumentException(field + " selection is not valid.");
        }
    }

    private static Map<String, String> form(String encoded) {
        Map<String, String> values = new LinkedHashMap<>();
        if (encoded == null || encoded.isBlank()) {
            return values;
        }
        for (String pair : encoded.split("&")) {
            int equals = pair.indexOf('=');
            String key = decode(equals < 0 ? pair : pair.substring(0, equals));
            String value = decode(equals < 0 ? "" : pair.substring(equals + 1));
            if (values.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Repeated form field.");
            }
        }
        return values;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Form data is not valid URL encoding.");
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new IllegalArgumentException("Form is too large.");
        }
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT).startsWith("application/x-www-form-urlencoded")) {
            throw new IllegalArgumentException("Form content type is not supported.");
        }
        return new String(body, StandardCharsets.UTF_8);
    }

    private static String cookieValue(HttpExchange exchange, String name) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null) {
            return null;
        }
        for (String item : cookieHeader.split(";")) {
            String[] pair = item.trim().split("=", 2);
            if (pair.length == 2 && name.equals(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private void setCookie(HttpExchange exchange, String id, long maxAge) {
        exchange.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + id + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=" + maxAge
                + (config.secureCookie() ? "; Secure" : ""));
    }

    private void clearCookie(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0"
                + (config.secureCookie() ? "; Secure" : ""));
    }

    private static void sendAsset(HttpExchange exchange) throws IOException {
        Path path = Path.of("web", "app.css");
        if (!Files.isRegularFile(path)) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }
        Headers headers = exchange.getResponseHeaders();
        secureHeaders(headers);
        headers.set("Content-Type", "text/css; charset=utf-8");
        byte[] css = Files.readAllBytes(path);
        exchange.sendResponseHeaders(200, css.length);
        exchange.getResponseBody().write(css);
    }

    private static void html(HttpExchange exchange, int status, String value) throws IOException {
        secureHeaders(exchange.getResponseHeaders());
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static void secureHeaders(Headers headers) {
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Cache-Control", "no-store");
        headers.set("Content-Security-Policy", "default-src 'self'; style-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'; object-src 'none'");
        headers.set("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
    }

    private static void redirect(HttpExchange exchange, String path) throws IOException {
        exchange.getResponseHeaders().set("Location", path);
        exchange.sendResponseHeaders(303, -1);
    }
}