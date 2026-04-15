import java.util.Scanner;
import model.Bug;
import model.User;
import repository.BugRepository;
import repository.UserRepository;
import service.AssignmentService;
import service.AuthService;
import service.BugService;
import ui.AdminUI;
import ui.DeveloperUI;
import ui.LoginUI;
import ui.ReporterUI;

public class Main {
    public static void main(String[] args) {
        UserRepository userRepository = new UserRepository();
        BugRepository bugRepository = new BugRepository();

        AuthService authService = new AuthService(userRepository);
        BugService bugService = new BugService(bugRepository);
        AssignmentService assignmentService = new AssignmentService(bugRepository, userRepository);

        seedSampleData(bugService, assignmentService);

        LoginUI loginUI = new LoginUI();
        ReporterUI reporterUI = new ReporterUI(bugService);
        AdminUI adminUI = new AdminUI(bugService, assignmentService, userRepository);
        DeveloperUI developerUI = new DeveloperUI(bugService);

        Scanner scanner = new Scanner(System.in);

        while (true) {
            String username = loginUI.promptForUsername(scanner);

            if (username.equalsIgnoreCase("exit")) {
                break;
            }

            User user = authService.login(username);
            if (user == null) {
                System.out.println("Invalid user.");
                continue;
            }

            System.out.println("Logged in as: " + user.getRole());

            if (user.getRole().equalsIgnoreCase("Reporter")) {
                reporterUI.showMenu(scanner, user);
            } else if (user.getRole().equalsIgnoreCase("Admin")) {
                adminUI.showMenu(scanner, user);
            } else if (user.getRole().equalsIgnoreCase("Developer")) {
                developerUI.showMenu(scanner, user);
            }
        }

        scanner.close();
    }

    private static void seedSampleData(BugService bugService, AssignmentService assignmentService) {
        Bug firstBug = bugService.submitBug(
                "Login button not responding",
                "Reporter clicks login button but nothing happens.",
                "Open app, enter valid username, click login.",
                "high",
                "high",
                "reporter"
        );

        Bug secondBug = bugService.submitBug(
                "Dashboard text overlap",
                "Bug title overlaps with status label on smaller screens.",
                "Open dashboard, resize window, view assigned bugs panel.",
                "medium",
                "medium",
                "reporter"
        );

        assignmentService.assignBug(firstBug.getId(), "dev");
        assignmentService.assignBug(secondBug.getId(), "dev");
    }
}
