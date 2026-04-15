package ui;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import model.Bug;
import model.User;
import repository.UserRepository;
import service.AssignmentService;
import service.BugService;

public class AdminUI {
    private final BugService bugService;
    private final AssignmentService assignmentService;
    private final UserRepository userRepository;

    public AdminUI(BugService bugService, AssignmentService assignmentService, UserRepository userRepository) {
        this.bugService = bugService;
        this.assignmentService = assignmentService;
        this.userRepository = userRepository;
    }

    public void showMenu(Scanner scanner, User user) {
        System.out.println("\n--- Admin Dashboard ---");
        System.out.println("1. View All Bugs");
        System.out.println("2. Assign Bug");
        System.out.println("3. View System Dashboard");
        System.out.println("4. View Team Users");
        System.out.print("Choose option: ");
        String choice = scanner.nextLine();

        if (choice.equals("1")) {
            showAllBugs();
        } else if (choice.equals("2")) {
            viewAvailableBugs();
            System.out.print("Enter Bug ID: ");
            int bugId = Integer.parseInt(scanner.nextLine());
            System.out.print("Enter Developer Username: ");
            String developer = scanner.nextLine();
            String result = assignmentService.assignBug(bugId, developer);
            System.out.println(result);
        } else if (choice.equals("3")) {
            displayStatistics();
        } else if (choice.equals("4")) {
            viewUserManagement();
        } else {
            System.out.println("Invalid option.");
        }
    }

    private void showAllBugs() {
        List<Bug> bugs = bugService.getAllBugs();

        if (bugs.isEmpty()) {
            System.out.println("No bugs found.");
            return;
        }

        System.out.println("\n--- All Bugs ---");
        for (Bug bug : bugs) {
            System.out.println(bug);
            System.out.println();
        }
    }

    private void viewAvailableBugs() {
        System.out.println("\n--- Bugs Awaiting Assignment ---");
        List<Bug> allBugs = bugService.getAllBugs();
        boolean found = false;

        for (Bug bug : allBugs) {
            if (bug.getStatus().equalsIgnoreCase("Open")) {
                System.out.println(bug.getId() + ": " + bug.getTitle() + " [" + bug.getPriority() + "]");
                found = true;
            }
        }

        if (!found) {
            System.out.println("No open bugs currently need assignment.");
        }
    }

    private void displayStatistics() {
        Map<String, Integer> stats = bugService.getStatistics();

        System.out.println("\n==================================");
        System.out.println("   SYSTEM HEALTH DASHBOARD");
        System.out.println("==================================");
        System.out.printf("Total Bugs Tracked: %d\n", stats.get("Total"));
        System.out.println("----------------------------------");
        System.out.printf("Open (Unassigned):  %d\n", stats.get("Open"));
        System.out.printf("In Development:     %d\n", stats.get("InDevelopment"));
        System.out.printf("Resolved/Fixed:     %d\n", stats.get("Resolved"));
        System.out.println("----------------------------------");
        System.out.printf("CRITICAL/URGENT:    %d\n", stats.get("Urgent"));
        System.out.println("==================================");
    }

    private void viewUserManagement() {
        System.out.println("\n--- USER MANAGEMENT & WORKLOAD ---");
        List<User> allUsers = userRepository.getAllUsers();
        
        System.out.printf("%-15s | %-10s | %-15s\n", "USERNAME", "ROLE", "ACTIVE BUGS");
        System.out.println("--------------------------------------------------");
        
        for (User user : allUsers) {
            int workload = 0;
            
            if (user.getRole().equalsIgnoreCase("Developer")) {
                workload = bugService.getWorkloadCount(user.getUsername());
            }
            
            System.out.printf("%-15s | %-10s | %-15d\n", 
                user.getUsername(), user.getRole(), workload);
        }
    }
}
