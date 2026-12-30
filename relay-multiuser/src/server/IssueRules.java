package server;

import java.util.List;
import java.util.Locale;

public final class IssueRules {
    private static final List<String> STATUSES = List.of("Open", "Assigned", "In Progress", "Testing", "Resolved", "Closed");

    private IssueRules() {
    }

    public static List<String> statuses() {
        return STATUSES;
    }

    public static void validateCreate(String title, String description, String steps, String severity, String priority) {
        required(title, "Title");
        required(description, "Description");
        required(steps, "Steps to reproduce");
        maxLength(title, "Title", 120);
        maxLength(description, "Description", 4000);
        maxLength(steps, "Steps to reproduce", 4000);
        choice(severity, "Severity", "Low", "Medium", "High", "Critical");
        choice(priority, "Priority", "Low", "Medium", "High", "Urgent");
    }

    public static void validateStatus(String status) {
        if (status == null || !List.of("Assigned", "In Progress", "Testing", "Resolved", "Closed").contains(status)) {
            throw new IllegalArgumentException("Choose a valid issue status.");
        }
    }

    private static void required(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
    }

    private static void maxLength(String value, String field, int maximum) {
        if (value.trim().length() > maximum) {
            throw new IllegalArgumentException(field + " must be " + maximum + " characters or fewer.");
        }
    }

    private static void choice(String value, String field, String... allowed) {
        for (String option : allowed) {
            if (option.equals(value)) {
                return;
            }
        }
        throw new IllegalArgumentException("Choose a valid " + field.toLowerCase(Locale.ROOT) + ".");
    }
}