import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        BugSystem system = new BugSystem();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n--- Bug Tracking System ---");
            System.out.print("Enter username (reporter/admin/dev) or 'exit': ");
            String username = scanner.nextLine();

            if (username.equalsIgnoreCase("exit")) break;

            User user = system.login(username);

            if (user == null) {
                System.out.println("Invalid user.");
                continue;
            }

            System.out.println("Logged in as: " + user.getRole());

            // Reporter
            if (user.getRole().equals("Reporter")) {
                System.out.println("1. Submit Bug");

                System.out.print("Choose option: ");
                int choice = scanner.nextInt();
                scanner.nextLine();

                if (choice == 1) {
                    System.out.println("Feature not implemented yet");
                    // later: system.submitBug(scanner);
                }
            }

            // Admin
            else if (user.getRole().equals("Admin")) {
                System.out.println("1. Assign Bug");

                System.out.print("Choose option: ");
                int choice = scanner.nextInt();
                scanner.nextLine();

                if (choice == 1) {
                    System.out.println("Feature not implemented yet");
                    // later: system.assignBug(scanner);
                }
            }

            // Developer
            else if (user.getRole().equals("Developer")) {
                System.out.println("1. View Bugs");

                System.out.print("Choose option: ");
                int choice = scanner.nextInt();
                scanner.nextLine();

                if (choice == 1) {
                    System.out.println("Feature not implemented yet");
                    // later: system.viewDeveloperBugs(scanner, user);
                }
            }
        }

        scanner.close();
    }
}