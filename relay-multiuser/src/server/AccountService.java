package server;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import server.Models.Role;
import server.Models.User;

public class AccountService {
    private static final long ACCOUNT_LOCK = 761903248L;
    private final Database database;
    private final PasswordHasher hasher;
    private final String dummyHash;

    public AccountService(Database database, PasswordHasher hasher) {
        this.database = database;
        this.hasher = hasher;
        this.dummyHash = hasher.hash("unusable-random-login-marker".toCharArray());
    }

    public User authenticate(String username, char[] password) throws SQLException {
        String normalized = username == null ? "" : username.trim();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, username, display_name, role, active, password_hash FROM accounts WHERE lower(username) = lower(?)")) {
            statement.setString(1, normalized);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    hasher.verify(password, dummyHash);
                    return null;
                }
                boolean validPassword = hasher.verify(password, result.getString("password_hash"));
                if (!validPassword || !result.getBoolean("active")) {
                    return null;
                }
                return user(result);
            }
        }
    }

    public User currentUser(long id) throws SQLException {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, username, display_name, role, active FROM accounts WHERE id = ? AND active")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? user(result) : null;
            }
        }
    }

    public List<User> listAccounts() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, username, display_name, role, active FROM accounts ORDER BY lower(username)");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                users.add(user(result));
            }
        }
        return users;
    }

    public List<User> activeDevelopers() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, username, display_name, role, active FROM accounts WHERE role = 'DEVELOPER' AND active ORDER BY lower(username)");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                users.add(user(result));
            }
        }
        return users;
    }

    public void createAccount(User actor, String username, String displayName, Role role, char[] password) throws SQLException {
        AccessPolicy.requireRole(actor, Role.ADMIN);
        validateAccount(username, displayName, password);
        String encoded = hasher.hash(password);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement admin = connection.prepareStatement(
                        "SELECT id FROM accounts WHERE id = ? AND role = 'ADMIN' AND active FOR SHARE")) {
                    admin.setLong(1, actor.id());
                    try (ResultSet result = admin.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException("Current administrator access is no longer active.");
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO accounts (username, display_name, role, password_hash) VALUES (?, ?, ?, ?)")) {
                    statement.setString(1, username.trim());
                    statement.setString(2, displayName.trim());
                    statement.setString(3, role.name());
                    statement.setString(4, encoded);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
            }
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {
                throw new IllegalArgumentException("That username is already in use.");
            }
            throw ex;
        }
    }

    public void updateAccount(long id, User actor, Role role, boolean active, char[] newPassword) throws SQLException {
        AccessPolicy.requireRole(actor, Role.ADMIN);
        if (newPassword != null && newPassword.length > 0) {
            validatePassword(newPassword);
        }
        String encoded = newPassword == null || newPassword.length == 0 ? null : hasher.hash(newPassword);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                lockAccounts(connection);
                try (PreparedStatement admin = connection.prepareStatement(
                        "SELECT id FROM accounts WHERE id = ? AND role = 'ADMIN' AND active FOR SHARE")) {
                    admin.setLong(1, actor.id());
                    try (ResultSet result = admin.executeQuery()) {
                        if (!result.next()) {
                            throw new SecurityException("Current administrator access is no longer active.");
                        }
                    }
                }
                User target;
                try (PreparedStatement select = connection.prepareStatement(
                        "SELECT id, username, display_name, role, active FROM accounts WHERE id = ? FOR UPDATE")) {
                    select.setLong(1, id);
                    try (ResultSet result = select.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("Account not found.");
                        }
                        target = user(result);
                    }
                }
                if (target.id() == actor.id() && (role != Role.ADMIN || !active)) {
                    throw new IllegalArgumentException("You cannot remove your own administrator access.");
                }
                if (target.role() == Role.ADMIN && target.active() && (role != Role.ADMIN || !active)
                        && countActiveAdmins(connection) <= 1) {
                    throw new IllegalArgumentException("At least one active administrator must remain.");
                }
                String sql = encoded == null
                        ? "UPDATE accounts SET role = ?, active = ? WHERE id = ?"
                        : "UPDATE accounts SET role = ?, active = ?, password_hash = ? WHERE id = ?";
                try (PreparedStatement update = connection.prepareStatement(sql)) {
                    update.setString(1, role.name());
                    update.setBoolean(2, active);
                    if (encoded == null) {
                        update.setLong(3, id);
                    } else {
                        update.setString(3, encoded);
                        update.setLong(4, id);
                    }
                    update.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
            }
        }
    }

    public void provisionFirstAdmin(String username, String displayName, char[] password) throws SQLException {
        validateAccount(username, displayName, password);
        String encoded = hasher.hash(password);
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                lockAccounts(connection);
                if (countActiveAdmins(connection) != 0) {
                    throw new IllegalStateException("An active administrator already exists; no account was created.");
                }
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO accounts (username, display_name, role, password_hash) VALUES (?, ?, 'ADMIN', ?)")) {
                    insert.setString(1, username.trim());
                    insert.setString(2, displayName.trim());
                    insert.setString(3, encoded);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                rethrow(ex);
            }
        }
    }

    public static void validateAccount(String username, String displayName, char[] password) {
        if (username == null || !username.trim().matches("[A-Za-z0-9._-]{3,32}")) {
            throw new IllegalArgumentException("Username must be 3-32 letters, numbers, dots, underscores or hyphens.");
        }
        if (displayName == null || displayName.trim().isEmpty() || displayName.trim().length() > 80) {
            throw new IllegalArgumentException("Display name must contain 1-80 characters.");
        }
        validatePassword(password);
    }

    public static void validatePassword(char[] password) {
        if (password == null || password.length < 12 || password.length > 128) {
            throw new IllegalArgumentException("Password must contain 12-128 characters.");
        }
    }

    private static void lockAccounts(Connection connection) throws SQLException {
        try (PreparedStatement lock = connection.prepareStatement("SELECT pg_advisory_xact_lock(?)")) {
            lock.setLong(1, ACCOUNT_LOCK);
            lock.execute();
        }
    }

    private int countActiveAdmins(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT count(*) FROM accounts WHERE role = 'ADMIN' AND active");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    static User user(ResultSet result) throws SQLException {
        return new User(result.getLong("id"), result.getString("username"),
                result.getString("display_name"), Role.parse(result.getString("role")),
                result.getBoolean("active"));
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