import java.time.LocalDateTime;

public class Bug {
    //counter for unique bug IDs
    private static int idCounter = 1000;
    private int id;
    private String title, description, steps, severity, priority, status, assignedDeveloper, reporter;

    
    //capture creation time of bug
    private LocalDateTime createdAt;
    ;
    public Bug(String title, String description, String steps, String severity, String priority, String reporter) {
        this.id = idCounter++;
        this.title = title;
        this.description = description;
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
    public void setAssignedDeveloper(String developer) {
        this.assignedDeveloper = developer;
    }
    public void setStatus(String status) {
        this.status = status;
    }

    public String getAssignedDeveloper() {
        return assignedDeveloper;
    }
}

