public class Bug {
    String title;
    String description;
    String severity;
    String priority;
    String status;
    String assignedDeveloper;

    public Bug(String title, String description, String severity) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.priority = "None";
        this.status = "Open";
        this.assignedDeveloper = "Unassigned";
    }
}

