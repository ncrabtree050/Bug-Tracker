package server;

import java.sql.SQLException;
import server.Models.User;

public final class LoginFlow {
    public static final String SUCCESS_LOCATION = "/issues";
    private static final String INVALID_MESSAGE = "Username or password is not correct.";
    private static final String THROTTLED_MESSAGE = "Too many failed sign-in attempts. Try again in 15 minutes.";

    private LoginFlow() {
    }

    public static Attempt authenticate(String client, String username, char[] password,
                                       LoginLimiter limiter, Authenticator authenticator) throws SQLException {
        if (limiter.isBlocked(client)) {
            return new Attempt(null, 429, THROTTLED_MESSAGE, null);
        }
        User user = authenticator.authenticate(username, password);
        if (user == null) {
            limiter.failed(client);
            return new Attempt(null, 401, INVALID_MESSAGE, null);
        }
        limiter.succeeded(client);
        return new Attempt(user, 303, null, SUCCESS_LOCATION);
    }

    public record Attempt(User user, int status, String message, String location) {
        public boolean authenticated() {
            return user != null;
        }
    }

    @FunctionalInterface
    public interface Authenticator {
        User authenticate(String username, char[] password) throws SQLException;
    }
}