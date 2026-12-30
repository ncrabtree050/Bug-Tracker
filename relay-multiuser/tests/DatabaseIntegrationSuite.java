package tests;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import server.AccountService;
import server.Database;
import server.IssueService;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;
import server.PasswordHasher;
import server.ServerConfig;

public final class DatabaseIntegrationSuite {
    private static final String DB_URL = "BUGTRACKER_TEST_DB_URL";
    private static final String DB_USER = "BUGTRACKER_TEST_DB_USER";
    private static final String DB_PASSWORD = "BUGTRACKER_TEST_DB_PASSWORD";

    private DatabaseIntegrationSuite() {
    }

    static void runIfConfigured() throws Exception {
        String url = System.getenv(DB_URL);
        String user = System.getenv(DB_USER);
        String password = System.getenv(DB_PASSWORD);
        if (isBlank(url) && isBlank(user) && isBlank(password)) {
            System.out.println("PostgreSQL integration tests skipped: configure the dedicated local test DB variables in README.txt.");
            return;
        }
        if (isBlank(url) || isBlank(user) || isBlank(password)) {
            throw new IllegalStateException("PostgreSQL integration tests require all three dedicated test DB variables; no values were displayed.");
        }
        Class.forName("org.postgresql.Driver");
        URI uri = URI.create(url.substring("jdbc:".length()));
        String host = uri.getHost();
        String databaseName = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
        String query = uri.getRawQuery() == null ? "" : uri.getRawQuery().toLowerCase(Locale.ROOT);
        boolean hasInlineCredential = query.matches(".*(?:^|&)(?:password|user)=.*");
        if (!"postgresql".equalsIgnoreCase(uri.getScheme()) || host == null
            || !("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "::1".equals(host) || "[::1]".equals(host))
                || databaseName.isBlank() || !databaseName.toLowerCase(Locale.ROOT).contains("test")
            || uri.getUserInfo() != null || hasInlineCredential || query.contains("currentschema=")) {
            throw new IllegalArgumentException("Test URL must target a localhost PostgreSQL database whose name contains 'test'; keep credentials out of the URL.");
        }

        String schema = "it_" + UUID.randomUUID().toString().replace("-", "");
        Properties properties = new Properties();
        properties.setProperty("user", user);
        properties.setProperty("password", password);
        boolean created = false;
        boolean completed = false;
        try (Connection root = DriverManager.getConnection(url, properties)) {
            try (Statement statement = root.createStatement()) {
                statement.execute("CREATE SCHEMA \"" + schema + "\"");
                created = true;
            }
            String schemaUrl = url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema;
            ServerConfig config = new ServerConfig(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0),
                    false, schemaUrl, user, password);
            runDatabaseChecks(new Database(config), config);
                completed = true;
        } finally {
            if (created) {
                try (Connection cleanup = DriverManager.getConnection(url, properties);
                     Statement statement = cleanup.createStatement()) {
                    statement.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
                }
            }
        }
        if (completed) {
            System.out.println("PostgreSQL integration tests passed: migrations, scoped roles, issue workflow/history, persistence and concurrent writes.");
        }
    }

    private static void runDatabaseChecks(Database database, ServerConfig config) throws Exception {
        Path migrations = Path.of("db", "migrations");
        database.migrate(migrations);
        database.migrate(migrations);
        require(scalar(database, "SELECT count(*) FROM schema_migrations WHERE version = 1") == 1,
                "migration applies exactly once");
        require(scalar(database, "SELECT count(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name IN ('accounts', 'issues', 'issue_history', 'legacy_imports')") == 4,
                "migration creates all core tables");

        long adminId = seedAccount(database, "admin", Role.ADMIN);
        long secondAdminId = seedAccount(database, "admin2", Role.ADMIN);
        long reporterId = seedAccount(database, "reporter", Role.REPORTER);
        long otherReporterId = seedAccount(database, "reporter2", Role.REPORTER);
        long developerId = seedAccount(database, "developer", Role.DEVELOPER);
        long secondDeveloperId = seedAccount(database, "developer2", Role.DEVELOPER);
        AccountService accounts = new AccountService(database, new PasswordHasher());
        IssueService issues = new IssueService(database);
        User admin = user(accounts, adminId);
        User reporter = user(accounts, reporterId);
        User otherReporter = user(accounts, otherReporterId);
        User developer = user(accounts, developerId);
        User secondDeveloper = user(accounts, secondDeveloperId);

        accounts.updateAccount(secondAdminId, admin, Role.REPORTER, true, null);
        require(user(accounts, secondAdminId).role() == Role.REPORTER, "admin can change a user's role");
        expectInvalid(() -> accounts.updateAccount(adminId, admin, Role.REPORTER, true, null),
                "last active admin cannot demote itself");
        accounts.updateAccount(secondAdminId, admin, Role.ADMIN, true, null);
        accounts.updateAccount(secondAdminId, admin, Role.REPORTER, false, null);
        require(accounts.currentUser(secondAdminId) == null, "disabled accounts are not current users");

        Issue created = issues.create(reporter, "Integration workflow", "Description", "Steps", "High", "Urgent");
        require(created.id() >= 1001, "database-generated issue ID starts at configured floor");
        require(issues.list(reporter, null, null, "id", "desc").size() == 1, "reporter sees own issue");
        require(issues.list(otherReporter, null, null, "id", "desc").isEmpty(), "reporter cannot see another reporter's issue");
        require(issues.list(developer, null, null, "id", "desc").isEmpty(), "developer sees only assigned issues");
        require(accounts.activeDevelopers().size() == 2, "developer directory is role-scoped");
        require(issues.list(admin, "workflow", "Open", "created", "desc").size() == 1,
                "admin queue supports search, status filter and sort");
        require(issues.list(admin, "not-a-match", null, "id", "desc").isEmpty(), "search excludes non-matching issues");
        expectDenied(() -> issues.create(developer, "Denied", "Description", "Steps", "Low", "Low"),
                "developer cannot create reporter issue");
        expectInvalid(() -> issues.assign(admin, created.id(), secondAdminId),
            "admin cannot assign issues to an account without developer role");

        issues.assign(admin, created.id(), developerId);
        require(issues.find(developer, created.id()).history().size() == 3,
                "assignment and status history persist with issue");
        issues.updateStatus(developer, created.id(), "In Progress");
        require("In Progress".equals(issues.find(admin, created.id()).status()), "assigned developer updates status");
        expectInvalid(() -> issues.updateStatus(secondDeveloper, created.id(), "Testing"),
                "different developer cannot update assigned issue");
        require(issues.find(otherReporter, created.id()) == null, "direct issue lookup respects reporter ownership");

        Issue concurrent = issues.create(reporter, "Concurrent assignment", "Description", "Steps", "Medium", "High");
        runConcurrentAssignments(issues, admin, concurrent.id(), developerId, secondDeveloperId);
        Issue assigned = issues.find(admin, concurrent.id());
        require(assigned.history().size() == 1 + (12 * 2), "concurrent assignments retain each committed history pair");
        User owner = assigned.assignedDeveloper().equals("it_developer") ? developer : secondDeveloper;
        runConcurrentStatuses(issues, owner, concurrent.id());
        Issue afterConcurrentStatus = issues.find(admin, concurrent.id());
        require(afterConcurrentStatus.history().size() == 1 + (12 * 2) + 12,
                "concurrent status writes retain every history event");

        runConcurrentCreates(issues, reporter);
        Database restarted = new Database(config);
        IssueService restartedIssues = new IssueService(restarted);
        require(restartedIssues.find(user(new AccountService(restarted, new PasswordHasher()), adminId), created.id()) != null,
                "issue and history persist through a new repository/service instance");
        require(scalar(restarted, "SELECT count(*) FROM issues") == 14,
                "all concurrent issue creations persist");
    }

    private static void runConcurrentCreates(IssueService issues, User reporter) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Issue>> tasks = new ArrayList<>();
            for (int index = 0; index < 12; index++) {
                int task = index;
                tasks.add(() -> issues.create(reporter, "Concurrent create " + task,
                        "Description " + task, "Steps", "Low", "Low"));
            }
            Set<Long> ids = new HashSet<>();
            for (Future<Issue> result : pool.invokeAll(tasks)) {
                ids.add(result.get().id());
            }
            require(ids.size() == tasks.size(), "concurrent creates receive unique IDs");
        } finally {
            pool.shutdownNow();
        }
    }

    private static void runConcurrentAssignments(IssueService issues, User admin, long issueId,
                                                 long firstDeveloper, long secondDeveloper) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int index = 0; index < 12; index++) {
                long target = index % 2 == 0 ? firstDeveloper : secondDeveloper;
                tasks.add(() -> {
                    issues.assign(admin, issueId, target);
                    return null;
                });
            }
            for (Future<Void> result : pool.invokeAll(tasks)) {
                result.get();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static void runConcurrentStatuses(IssueService issues, User owner, long issueId) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            List<String> statuses = List.of("In Progress", "Testing", "Resolved", "Closed");
            for (int index = 0; index < 12; index++) {
                String status = statuses.get(index % statuses.size());
                tasks.add(() -> {
                    issues.updateStatus(owner, issueId, status);
                    return null;
                });
            }
            for (Future<Void> result : pool.invokeAll(tasks)) {
                result.get();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static long seedAccount(Database database, String suffix, Role role) throws SQLException {
        String username = "it_" + suffix;
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO accounts (username, display_name, role, password_hash) VALUES (?, ?, ?, 'integration-test-fixture-no-login') RETURNING id")) {
            statement.setString(1, username);
            statement.setString(2, "Integration " + suffix);
            statement.setString(3, role.name());
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private static User user(AccountService accounts, long id) throws SQLException {
        User user = accounts.currentUser(id);
        if (user == null) {
            throw new AssertionError("Expected active test account.");
        }
        return user;
    }

    private static long scalar(Database database, String sql) throws SQLException {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void expectDenied(CheckedAction action, String message) throws Exception {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (SecurityException expected) {
            // Expected authorization result.
        }
    }

    private static void expectInvalid(CheckedAction action, String message) throws Exception {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            // Expected workflow rejection.
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Database integration test failed: " + message);
        }
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}