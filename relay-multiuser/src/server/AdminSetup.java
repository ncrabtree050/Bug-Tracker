package server;

import java.io.Console;
import java.nio.file.Path;

public final class AdminSetup {
    private AdminSetup() {
    }

    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("Run this command in a terminal that supports masked password entry.");
        }
        String username = console.readLine("Initial administrator username: ");
        String displayName = console.readLine("Display name: ");
        char[] password = console.readPassword("Choose a password (12-128 characters): ");
        char[] confirmation = console.readPassword("Confirm password: ");
        try {
            if (password == null || confirmation == null || !java.util.Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Passwords did not match; no account was created.");
            }
            ServerConfig config = ServerConfig.fromEnvironment();
            Database database = new Database(config);
            database.migrate(Path.of("db", "migrations"));
            new AccountService(database, new PasswordHasher()).provisionFirstAdmin(username, displayName, password);
            console.printf("Initial administrator created. No password was displayed or saved by this tool.%n");
        } finally {
            if (password != null) {
                java.util.Arrays.fill(password, '\0');
            }
            if (confirmation != null) {
                java.util.Arrays.fill(confirmation, '\0');
            }
        }
    }
}