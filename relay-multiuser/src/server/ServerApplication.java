package server;

import java.nio.file.Path;

public final class ServerApplication {
    private ServerApplication() {
    }

    public static void start() throws Exception {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(
                    "PostgreSQL JDBC driver is missing. Place an approved driver jar in lib before starting the service.");
        }
        ServerConfig config = ServerConfig.fromEnvironment();
        Database database = new Database(config);
        database.migrate(Path.of("db", "migrations"));
        AccountService accounts = new AccountService(database, new PasswordHasher());
        IssueService issues = new IssueService(database);
        new WebApp(config, accounts, issues).start();
    }
}