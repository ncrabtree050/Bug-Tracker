import java.util.ArrayList;

public class BugSystem {
    ArrayList<User> users = new ArrayList<>();
    ArrayList<Bug> bugs = new ArrayList<>();

    public BugSystem() {
        users.add(new User("reporter", "Reporter"));
        users.add(new User("admin", "Admin"));
        users.add(new User("dev", "Developer"));

        // Sample bugs for testing and demonstration
        SubmitBug("Sample Bug", "This is a sample bug description.", "1. Do this\n2. Do that", "high", "medium", "reporter");
        SubmitBug("Another Bug", "This is another bug description.", "1. Step one\n2. Step two", "medium", "low", "reporter");
    }

    public User login(String username) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }
    
    public void SubmitBug(String title, String description, String steps, String severity, String Priority, String reporter) {
        Bug newBug = new Bug(title, description, steps, severity, Priority, reporter);
        bugs.add(newBug);
        System.out.println("Bug submitted with ID: " + newBug.getId());
    }

    public void AssignBug(int bugId, String developer) {
        for (Bug b : bugs) {
            if (b.getId() == bugId) {
                b.setAssignedDeveloper(developer);
                b.setStatus("Assigned");
                System.out.println("Bug " + bugId + " assigned to " + developer);
                return;
            }
        }
        System.out.println("Bug with ID " + bugId + " not found.");
    }

    public void viewDeveloperBugs(String developer) {
        boolean found = false;

        for (Bug b : bugs) {
            if (b.getAssignedDeveloper().equalsIgnoreCase(developer)) {
                System.out.println("Bug ID: " + b.getId());
                System.out.println("Title: " + b.getTitle());
                System.out.println("Status: " + b.getStatus());
                System.out.println("Priority: " + b.getPriority());
                found = true;
            }
        }

        if (!found) {
            System.out.println("No bugs assigned to " + developer);
        }
    }

    public void updateStatus(int bugId, String newStatus) {
        for (Bug b : bugs) {
            if (b.getId() == bugId) {
                b.setStatus(newStatus);
                System.out.println("Bug " + bugId + " status updated to " + newStatus);
                return;
            }
        }
        System.out.println("Bug with ID " + bugId + " not found.");
    }
}
