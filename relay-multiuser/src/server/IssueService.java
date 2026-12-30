package server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import server.Models.History;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;

public class IssueService {
    private final Database database;

    public IssueService(Database database) {
        this.database = database;
    }

    public List<Issue> list(User user, String query, String status, String sort, String direction) throws SQLException {
        if (user == null || !user.active()) {
            throw new SecurityException("Sign in to view issues.");
        }
        StringBuilder sql = new StringBuilder(selectIssues());
        List<Object> parameters = new ArrayList<>();
        if (user.role() == Role.REPORTER) {
            sql.append(" WHERE i.reporter_id = ?");
            parameters.add(user.id());
        } else if (user.role() == Role.DEVELOPER) {
            sql.append(" WHERE i.assigned_developer_id = ?");
            parameters.add(user.id());
        }
        if (query != null && !query.isBlank()) {
            sql.append(sql.indexOf(" WHERE ") >= 0 ? " AND " : " WHERE ");
            sql.append("(i.title ILIKE ? OR i.description ILIKE ? OR CAST(i.id AS text) ILIKE ? OR reporter.username ILIKE ? OR developer.username ILIKE ?)");
            String pattern = "%" + query.trim() + "%";
            for (int index = 0; index < 5; index++) {
                parameters.add(pattern);
            }
        }
        if (status != null && !status.isBlank() && IssueRules.statuses().contains(status)) {
            sql.append(sql.indexOf(" WHERE ") >= 0 ? " AND " : " WHERE ").append("i.status = ?");
            parameters.add(status);
        }
        sql.append(" ORDER BY ").append(sortColumn(sort)).append(" ")
                .append("asc".equalsIgnoreCase(direction) ? "ASC" : "DESC").append(", i.id DESC");
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet result = statement.executeQuery()) {
                List<Issue> issues = new ArrayList<>();
                while (result.next()) {
                    issues.add(issue(result, List.of()));
                }
                return issues;
            }
        }
    }

    public Issue find(User user, long id) throws SQLException {
        if (user == null || !user.active()) {
            throw new SecurityException("Sign in to view this issue.");
        }
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(selectIssues() + " WHERE i.id = ?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Issue issue = issue(result, loadHistory(connection, id));
                return AccessPolicy.canView(user, issue) ? issue : null;
            }
        }
    }

    public Issue create(User reporter, String title, String description, String steps,
                 String severity, String priority) throws SQLException {
        AccessPolicy.requireRole(reporter, Role.REPORTER);
        IssueRules.validateCreate(title, description, steps, severity, priority);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement account = connection.prepareStatement(
                        "SELECT id FROM accounts WHERE id = ? AND role = 'REPORTER' AND active FOR SHARE")) {
                    account.setLong(1, reporter.id());
                    try (ResultSet result = account.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException("Reporter access is no longer active.");
                        }
                    }
                }
                long id;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO issues (title, description, steps_to_reproduce, severity, priority, status, reporter_id) VALUES (?, ?, ?, ?, ?, 'Open', ?) RETURNING id")) {
                    insert.setString(1, title.trim());
                    insert.setString(2, description.trim());
                    insert.setString(3, steps.trim());
                    insert.setString(4, severity);
                    insert.setString(5, priority);
                    insert.setLong(6, reporter.id());
                    try (ResultSet result = insert.executeQuery()) {
                        result.next();
                        id = result.getLong(1);
                    }
                }
                history(connection, id, reporter.id(), "Issue created");
                connection.commit();
                return find(reporter, id);
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
                return null;
            }
        }
    }

    public void assign(User admin, long issueId, long developerId) throws SQLException {
        AccessPolicy.requireRole(admin, Role.ADMIN);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement account = connection.prepareStatement(
                        "SELECT id FROM accounts WHERE id = ? AND role = 'ADMIN' AND active FOR SHARE")) {
                    account.setLong(1, admin.id());
                    try (ResultSet result = account.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException("Administrator access is no longer active.");
                        }
                    }
                }
                String developerName;
                try (PreparedStatement developer = connection.prepareStatement(
                    "SELECT username FROM accounts WHERE id = ? AND role = 'DEVELOPER' AND active FOR SHARE")) {
                    developer.setLong(1, developerId);
                    try (ResultSet result = developer.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("Choose an active developer account.");
                        }
                        developerName = result.getString(1);
                    }
                }
                try (PreparedStatement issue = connection.prepareStatement(
                        "SELECT id FROM issues WHERE id = ? FOR UPDATE")) {
                    issue.setLong(1, issueId);
                    try (ResultSet result = issue.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("Issue not found.");
                        }
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE issues SET assigned_developer_id = ?, status = 'Assigned', version = version + 1 WHERE id = ?")) {
                    update.setLong(1, developerId);
                    update.setLong(2, issueId);
                    if (update.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Issue not found.");
                    }
                }
                history(connection, issueId, admin.id(), "Assigned to " + developerName);
                history(connection, issueId, admin.id(), "Status changed to Assigned");
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
            }
        }
    }

    public void updateStatus(User developer, long issueId, String status) throws SQLException {
        AccessPolicy.requireRole(developer, Role.DEVELOPER);
        IssueRules.validateStatus(status);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement account = connection.prepareStatement(
                        "SELECT id FROM accounts WHERE id = ? AND role = 'DEVELOPER' AND active FOR SHARE")) {
                    account.setLong(1, developer.id());
                    try (ResultSet result = account.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException("Developer access is no longer active.");
                        }
                    }
                }
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE issues SET status = ?, version = version + 1 WHERE id = ? AND assigned_developer_id = ?")) {
                    update.setString(1, status);
                    update.setLong(2, issueId);
                    update.setLong(3, developer.id());
                    if (update.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Issue not found in your assigned queue.");
                    }
                }
                history(connection, issueId, developer.id(), "Status changed to " + status);
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
            }
        }
    }

    public static List<String> statuses() {
        return IssueRules.statuses();
    }

    private List<History> loadHistory(Connection connection, long issueId) throws SQLException {
        List<History> history = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT h.occurred_at, h.event, a.username FROM issue_history h LEFT JOIN accounts a ON a.id = h.actor_id WHERE h.issue_id = ? ORDER BY h.occurred_at, h.id")) {
            statement.setLong(1, issueId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    history.add(new History(result.getTimestamp(1).toInstant(), result.getString(2), result.getString(3)));
                }
            }
        }
        return history;
    }

    private void history(Connection connection, long issueId, long actorId, String event) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO issue_history (issue_id, actor_id, event) VALUES (?, ?, ?)")) {
            statement.setLong(1, issueId);
            statement.setLong(2, actorId);
            statement.setString(3, event);
            statement.executeUpdate();
        }
    }

    private static String selectIssues() {
        return "SELECT i.id, i.title, i.description, i.steps_to_reproduce, i.severity, i.priority, i.status, reporter.username AS reporter, COALESCE(developer.username, 'Unassigned') AS developer, i.created_at FROM issues i JOIN accounts reporter ON reporter.id = i.reporter_id LEFT JOIN accounts developer ON developer.id = i.assigned_developer_id";
    }

    private static Issue issue(ResultSet result, List<History> history) throws SQLException {
        Timestamp created = result.getTimestamp("created_at");
        return new Issue(result.getLong("id"), result.getString("title"), result.getString("description"),
                result.getString("steps_to_reproduce"), result.getString("severity"), result.getString("priority"),
                result.getString("status"), result.getString("reporter"), result.getString("developer"),
                created.toInstant(), history);
    }

    private static String sortColumn(String sort) {
        return switch (sort == null ? "" : sort.toLowerCase(Locale.ROOT)) {
            case "title" -> "i.title";
            case "status" -> "i.status";
            case "severity" -> "i.severity";
            case "priority" -> "i.priority";
            case "reporter" -> "reporter.username";
            case "developer" -> "developer.username";
            case "created" -> "i.created_at";
            default -> "i.id";
        };
    }

    private static void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int index = 0; index < parameters.size(); index++) {
            Object value = parameters.get(index);
            if (value instanceof Long number) {
                statement.setLong(index + 1, number);
            } else {
                statement.setString(index + 1, (String) value);
            }
        }
    }

    private static void rethrow(Exception ex) throws SQLException {
        if (ex instanceof SQLException sqlException) {
            throw sqlException;
        }
        if (ex instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }
        throw new IllegalStateException(ex);
    }
}