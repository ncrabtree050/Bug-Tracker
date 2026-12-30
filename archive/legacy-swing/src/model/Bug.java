package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Bug {
    private final int id;
    private final String title;
    private final String description;
    private final String stepsToReproduce;
    private final String severity;
    private final String priority;
    private String status;
    private final String reporter;
    private String assignedDeveloper;
    private final LocalDateTime createdAt;

    public Bug(int id, String title, String description, String stepsToReproduce,
               String severity, String priority, String reporter) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.stepsToReproduce = stepsToReproduce;
        this.severity = severity;
        this.priority = priority;
        this.reporter = reporter;
        this.status = "Open";
        this.assignedDeveloper = "Unassigned";
        this.createdAt = LocalDateTime.now();
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStepsToReproduce() { return stepsToReproduce; }
    public String getSeverity() { return severity; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getReporter() { return reporter; }
    public String getAssignedDeveloper() { return assignedDeveloper; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setAssignedDeveloper(String assignedDeveloper) {
        this.assignedDeveloper = assignedDeveloper;
    }

    public String getFormattedCreatedAt() {
        return createdAt.format(DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm"));
    }
}
