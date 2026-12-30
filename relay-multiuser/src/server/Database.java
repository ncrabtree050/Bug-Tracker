package server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private final ServerConfig config;

    public Database(ServerConfig config) {
        this.config = config;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(config.databaseUrl(), config.databaseUser(), config.databasePassword());
    }

    public void migrate(Path migrationDirectory) throws SQLException, IOException {
        Path migration = migrationDirectory.resolve("V1__core.sql");
        String[] statements = Files.readString(migration).split(";");
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS schema_migrations (version integer PRIMARY KEY, applied_at timestamptz NOT NULL DEFAULT now())");
                statement.execute("SELECT pg_advisory_xact_lock(761903247)");
                try (var result = statement.executeQuery("SELECT 1 FROM schema_migrations WHERE version = 1")) {
                    if (result.next()) {
                        connection.commit();
                        return;
                    }
                }
                for (String sql : statements) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
                statement.executeUpdate("INSERT INTO schema_migrations (version) VALUES (1)");
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }
}