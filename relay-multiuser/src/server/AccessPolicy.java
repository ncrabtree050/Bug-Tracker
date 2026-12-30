package server;

import server.Models.Issue;
import server.Models.Role;
import server.Models.User;

public final class AccessPolicy {
    private AccessPolicy() {
    }

    public static void requireRole(User user, Role required) {
        if (user == null || !user.active() || user.role() != required) {
            throw new SecurityException("This action is not permitted for this account.");
        }
    }

    public static boolean canView(User user, Issue issue) {
        if (user == null || !user.active()) {
            return false;
        }
        return switch (user.role()) {
            case ADMIN -> true;
            case REPORTER -> issue.reporter().equalsIgnoreCase(user.username());
            case DEVELOPER -> issue.assignedDeveloper().equalsIgnoreCase(user.username());
        };
    }
}