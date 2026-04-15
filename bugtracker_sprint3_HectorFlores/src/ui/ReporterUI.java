package ui;

import java.util.Scanner;
import model.Bug;
import model.User;
import service.BugService;

public class ReporterUI {
    private final BugService bugService;

    public ReporterUI(BugService bugService) {
        this.bugService = bugService;
    }

    public void showMenu(Scanner scanner, User user) {
        System.out.println("\n--- Reporter Dashboard ---");
        System.out.println("1. Submit Bug");
        System.out.print("Choose option: ");
        String choice = scanner.nextLine();

        if (!choice.equals("1")) {
            System.out.println("Invalid option.");
            return;
        }

        System.out.print("Enter Title: ");
        String title = scanner.nextLine();
        System.out.print("Enter Description: ");
        String description = scanner.nextLine();
        System.out.print("Enter Steps to Reproduce: ");
        String steps = scanner.nextLine();
        System.out.print("Enter Severity (low/medium/high): ");
        String severity = scanner.nextLine();
        System.out.print("Enter Priority (low/medium/high): ");
        String priority = scanner.nextLine();

        Bug bug = bugService.submitBug(title, description, steps, severity, priority, user.getUsername());
        System.out.println("Bug submitted successfully. Bug ID: " + bug.getId());
    }
}
