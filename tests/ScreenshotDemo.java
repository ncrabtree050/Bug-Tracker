import app.AppContext;
import javax.swing.*;
import ui.*;
public class ScreenshotDemo {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame;
            if (args[0].equals("login")) frame = new LoginFrame();
            else {
                AppContext.bugService.submitBug("Login error", "Invalid login feedback is unclear.", "Enter incorrect password and select Login.", "High", "High", "reporter01");
                AppContext.bugService.submitBug("Table refresh", "List does not refresh after editing.", "Update a report and return to the list.", "Medium", "Medium", "reporter01");
                if (args[0].equals("reporter")) frame = new ReporterFrame(AppContext.userRepository.findByUsername("reporter01"));
                else if (args[0].equals("admin")) frame = new AdminFrame(AppContext.userRepository.findByUsername("admin01"));
                else {
                    AppContext.assignmentService.assignBug(1001, "teesee23");
                    AppContext.bugService.updateStatus(1001, "teesee23", "In Progress");
                    frame = new DeveloperFrame(AppContext.userRepository.findByUsername("teesee23"));
                }
            }
            frame.setSize(1440, 1000);
            frame.setLocation(0, 0);
            frame.setAlwaysOnTop(true); frame.setVisible(true); frame.toFront();
            javax.swing.Timer capture = new javax.swing.Timer(1200, e -> {
                try {
                    java.awt.image.BufferedImage image = new java.awt.Robot().createScreenCapture(new java.awt.Rectangle(frame.getContentPane().getLocationOnScreen(), frame.getContentPane().getSize()));
                    javax.imageio.ImageIO.write(image, "png", new java.io.File("docs/screenshots/" + args[0] + ".png"));
                    System.out.println("Captured " + args[0]);
                } catch (Exception ex) { ex.printStackTrace(); System.exit(1); }
                frame.dispose();
            });
            capture.setRepeats(false);
            capture.start();
        });
    }
}
