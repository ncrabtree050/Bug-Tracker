package model;

import java.time.LocalDateTime;

public class Bug {
    private static int idCounter = 1000;

    private final int id;
    private final String title;
    private final String description;
    private final String steps;
    private final String severity;
    private final String priority;
    private String status;
    private String assignedDeveloper;
    private final String reporter;
    private final LocalDateTime createdAt;

    public Bug(String title, String description, String steps, String severity, String priority, String reporter) {
        this.id = idCounter++;
        this.title = title;
        this.description = description;
        this.steps = steps;
        this.severity = severity;
        this.priority = priority;
        this.status = "Open";
        this.assignedDeveloper = "Unassigned";
        this.reporter = reporter;
        this.createdAt = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getSteps() {
        return steps;
    }

    public String getSeverity() {
        return severity;
    }

    public String getPriority() {
        return priority;
    }

    public String getStatus() {
        return status;
    }

    public String getAssignedDeveloper() {
        return assignedDeveloper;
    }

    public String getReporter() {
        return reporter;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setAssignedDeveloper(String assignedDeveloper) {
        this.assignedDeveloper = assignedDeveloper;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Bug ID: " + id + "\n"
                + "Title: " + title + "\n"
                + "Description: " + description + "\n"
                + "Steps: " + steps + "\n"
                + "Severity: " + severity + "\n"
                + "Priority: " + priority + "\n"
                + "Status: " + status + "\n"
                + "Reporter: " + reporter + "\n"
                + "Assigned Developer: " + assignedDeveloper + "\n"
                + "Created At: " + createdAt;
    }
}
