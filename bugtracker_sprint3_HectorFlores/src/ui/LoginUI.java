package ui;

import java.util.Scanner;

public class LoginUI {
    public String promptForUsername(Scanner scanner) {
        System.out.println("\n--- Bug Tracking System ---");
        System.out.print("Enter username (reporter/admin/dev) or 'exit': ");
        return scanner.nextLine();
    }
}
