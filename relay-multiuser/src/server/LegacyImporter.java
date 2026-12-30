package server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import server.Models.Role;

public final class LegacyImporter {
    private final Database database;

    LegacyImporter(Database database) {
        this.database = database;
    }

    public static List<LegacyIssue> parse(Path source) throws IOException {
        return parseText(Files.readString(source, StandardCharsets.UTF_8));
    }

    int importFile(Path source) throws Exception {
        byte[] sourceBytes = Files.readAllBytes(source);
        String hash = java.util.HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(sourceBytes));
        List<LegacyIssue> rows = parseText(new String(sourceBytes, StandardCharsets.UTF_8));
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement("SELECT pg_advisory_xact_lock(?)")) {
                    lock.setLong(1, 761903249L);
                    lock.execute();
                }
                try (PreparedStatement check = connection.prepareStatement(
                        "SELECT 1 FROM legacy_imports WHERE sha256 = ?")) {
                    check.setString(1, hash);
                    try (ResultSet result = check.executeQuery()) {
                        if (result.next()) {
                            connection.commit();
                            return 0;
                        }
                    }
                }
                Map<String, LegacyAccount> accountIds = loadAccounts(connection);
                for (LegacyIssue issue : rows) {
                    long reporter = accountId(accountIds, issue.reporter(), Role.REPORTER, "reporter");
                    Long developer = "Unassigned".equalsIgnoreCase(issue.assignedDeveloper())
                            ? null : accountId(accountIds, issue.assignedDeveloper(), Role.DEVELOPER,
                                    "assigned developer");
                    insertIssue(connection, issue, reporter, developer);
                }
                try (PreparedStatement sequence = connection.prepareStatement(
                        "SELECT setval('issue_id_seq', GREATEST(COALESCE((SELECT max(id) FROM issues), 1000), 1000), true)")) {
                    sequence.execute();
                }
                try (PreparedStatement marker = connection.prepareStatement(
                        "INSERT INTO legacy_imports (sha256, source_name, issue_count) VALUES (?, ?, ?)")) {
                    marker.setString(1, hash);
                    marker.setString(2, source.getFileName().toString());
                    marker.setInt(3, rows.size());
                    marker.executeUpdate();
                }
                connection.commit();
                return rows.size();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    private static List<LegacyIssue> parseText(String content) throws IOException {
        Map<Long, LegacyIssue> issues = new HashMap<>();
        for (String line : content.lines().toList()) {
            if (line.isEmpty()) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            try {
                if ("I".equals(fields[0]) && fields.length == 11) {
                    long id = Long.parseLong(fields[1]);
                    LegacyIssue issue = new LegacyIssue(id, LocalDateTime.parse(fields[2]), decode(fields[3]),
                            decode(fields[4]), decode(fields[5]), decode(fields[6]), decode(fields[7]),
                            decode(fields[8]), decode(fields[9]), decode(fields[10]), new ArrayList<>());
                    if (issues.putIfAbsent(id, issue) != null) {
                        throw new IllegalArgumentException("Duplicate legacy issue ID " + id);
                    }
                } else if ("H".equals(fields[0]) && fields.length == 4) {
                    LegacyIssue issue = issues.get(Long.valueOf(fields[1]));
                    if (issue == null) {
                        throw new IllegalArgumentException("Legacy history row precedes its issue.");
                    }
                    issue.history().add(new LegacyHistory(LocalDateTime.parse(fields[2]), decode(fields[3])));
                } else {
                    throw new IllegalArgumentException("Unknown or incomplete legacy row.");
                }
            } catch (RuntimeException ex) {
                throw new IOException("Legacy issue file has an invalid row; source was not changed.", ex);
            }
        }
        return List.copyOf(issues.values().stream()
                .sorted(java.util.Comparator.comparingLong(LegacyIssue::id)).toList());
    }

    private Map<String, LegacyAccount> loadAccounts(Connection connection) throws SQLException {
        Map<String, LegacyAccount> ids = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, username, role FROM accounts");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                ids.put(result.getString("username").toLowerCase(Locale.ROOT),
                        new LegacyAccount(result.getLong("id"), Role.parse(result.getString("role"))));
            }
        }
        return ids;
    }

    private long accountId(Map<String, LegacyAccount> ids, String username, Role expectedRole, String description) {
        LegacyAccount account = ids.get(username.toLowerCase(Locale.ROOT));
        if (account == null) {
            throw new IllegalArgumentException(
                    "Create the matching " + description + " account (@" + username + ") before importing.");
        }
        if (account.role() != expectedRole) {
            throw new IllegalArgumentException("Set @" + username + " to the " + description + " role before importing.");
        }
        return account.id();
    }

    private void insertIssue(Connection connection, LegacyIssue issue, long reporter, Long developer) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO issues (id, title, description, steps_to_reproduce, severity, priority, status, reporter_id, assigned_developer_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            insert.setLong(1, issue.id());
            insert.setString(2, issue.title());
            insert.setString(3, issue.description());
            insert.setString(4, issue.steps());
            insert.setString(5, issue.severity());
            insert.setString(6, issue.priority());
            insert.setString(7, issue.status());
            insert.setLong(8, reporter);
            if (developer == null) {
                insert.setNull(9, java.sql.Types.BIGINT);
            } else {
                insert.setLong(9, developer);
            }
            insert.setTimestamp(10, Timestamp.valueOf(issue.createdAt().atZone(ZoneId.systemDefault()).toLocalDateTime()));
            insert.executeUpdate();
        }
        try (PreparedStatement history = connection.prepareStatement(
                "INSERT INTO issue_history (issue_id, occurred_at, event, actor_id) VALUES (?, ?, ?, NULL)")) {
            for (LegacyHistory entry : issue.history()) {
                history.setLong(1, issue.id());
                history.setTimestamp(2, Timestamp.valueOf(entry.occurredAt().atZone(ZoneId.systemDefault()).toLocalDateTime()));
                history.setString(3, entry.event());
                history.addBatch();
            }
            history.executeBatch();
        }
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    public record LegacyIssue(long id, LocalDateTime createdAt, String title, String description, String steps,
                              String severity, String priority, String status, String reporter,
                              String assignedDeveloper, List<LegacyHistory> history) {
    }

    public record LegacyHistory(LocalDateTime occurredAt, String event) {
    }

    private record LegacyAccount(long id, Role role) {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: java -cp \"out;lib\\*\" server.LegacyImporter <path-to-bugs.db>");
        }
        Class.forName("org.postgresql.Driver");
        ServerConfig config = ServerConfig.fromEnvironment();
        Database database = new Database(config);
        database.migrate(Path.of("db", "migrations"));
        int imported = new LegacyImporter(database).importFile(Path.of(args[0]));
        System.out.println(imported == 0 ? "This exact legacy file was already imported."
                : "Imported " + imported + " issues; source remains unchanged.");
    }
}