package ui;

import java.util.List;
import java.util.Scanner;
import model.Bug;
import model.User;
import service.BugService;

public class DeveloperUI {
    private final BugService bugService;

    public DeveloperUI(BugService bugService) {
        this.bugService = bugService;
    }

    public void showMenu(Scanner scanner, User user) {
        System.out.println("\n--- Developer Dashboard ---");
        System.out.println("1. View Assigned Bugs");
        System.out.println("2. Update Bug Status");
        System.out.print("Choose option: ");
        String choice = scanner.nextLine();

        if (choice.equals("1")) {
            showAssignedBugs(user.getUsername());
        } else if (choice.equals("2")) {
            showAssignedBugs(user.getUsername());
            System.out.print("Enter Bug ID: ");
            int bugId = Integer.parseInt(scanner.nextLine());
            System.out.print("Enter New Status: ");
            String newStatus = scanner.nextLine();

            boolean updated = bugService.updateStatus(bugId, newStatus);
            if (updated) {
                System.out.println("Bug status updated successfully.");
            } else {
                System.out.println("Bug not found.");
            }
        } else {
            System.out.println("Invalid option.");
        }
    }

    private void showAssignedBugs(String developerUsername) {
        List<Bug> bugs = bugService.getDeveloperBugs(developerUsername);

        if (bugs.isEmpty()) {
            System.out.println("No bugs assigned to " + developerUsername + ".");
            return;
        }

        System.out.println("\n--- Assigned Bugs ---");
        for (Bug bug : bugs) {
            System.out.println(bug);
            System.out.println();
        }
    }
}
