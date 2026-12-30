package server;

import java.time.Instant;
import java.util.List;

public final class Models {
    private Models() {
    }

    public enum Role {
        ADMIN,
        REPORTER,
        DEVELOPER;

        public static Role parse(String value) {
            return Role.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        }
    }

    public record User(long id, String username, String displayName, Role role, boolean active) {
    }

    public record History(Instant occurredAt, String event, String actor) {
    }

    public record Issue(long id, String title, String description, String stepsToReproduce,
                 String severity, String priority, String status, String reporter,
                 String assignedDeveloper, Instant createdAt, List<History> history) {
        public Issue {
            history = List.copyOf(history);
        }
    }
}