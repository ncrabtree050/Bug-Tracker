package ui;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import model.User;

public class AdminFrame extends BaseFrame {
    private final JTextField bugIdField = new JTextField(8);
    private final JComboBox<String> developerBox = new JComboBox<>();
    private final BugTableModel tableModel = new BugTableModel();

    public AdminFrame(User user) {
        super("Admin Dashboard");
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(WHITE);
        add(createHeader("Admin Dashboard - Hello " + user.getDisplayName()), BorderLayout.NORTH);
        add(createActionPanel(), BorderLayout.SOUTH);
        add(createTablePanel(), BorderLayout.CENTER);
        loadDevelopers();
        refreshTable();
        showAdminNotification();
    }

    private JScrollPane createTablePanel() {
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("All Bugs"));
        return scrollPane;
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(6, 14, 14, 14));
        panel.add(new JLabel("Bug ID:"));
        panel.add(bugIdField);
        panel.add(new JLabel("Assign To:"));
        panel.add(developerBox);

        JButton assignButton = new JButton("Assign Bug");
        styleButton(assignButton);
        assignButton.addActionListener(e -> assignBug());

        JButton refreshButton = new JButton("Refresh");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> {
            refreshTable();
            showAdminNotification();
        });

        JButton logoutButton = new JButton("Logout");
        styleSecondaryButton(logoutButton);
        logoutButton.addActionListener(e -> logout());

        panel.add(assignButton);
        panel.add(refreshButton);
        panel.add(logoutButton);
        return panel;
    }

    private void loadDevelopers() {
        List<User> developers = AppContext.userRepository.findDevelopers();
        for (User developer : developers) {
            developerBox.addItem(developer.getUsername());
        }
    }

    private void assignBug() {
        try {
            int bugId = Integer.parseInt(bugIdField.getText().trim());
            String developer = developerBox.getSelectedItem().toString();
            boolean success = AppContext.assignmentService.assignBug(bugId, developer);
            if (success) {
                bugIdField.setText("");
                refreshTable();
                showNotification("Bug assigned successfully to " + developer + ". That developer will see an assignment notification.");
            } else {
                showNotification("Assignment failed. Check the bug ID and developer username.");
            }
        } catch (NumberFormatException ex) {
            showNotification("Bug ID must be a number.");
        }
    }

    private void refreshTable() {
        tableModel.setBugs(AppContext.bugService.getAllBugs());
    }

    private void showAdminNotification() {
        int count = AppContext.bugService.countOpenUnassignedBugs();
        if (count == 0) {
            showNotification("No new unassigned bugs right now.");
        } else if (count == 1) {
            showNotification("1 new bug was submitted and is ready to assign.");
        } else {
            showNotification(count + " new bugs were submitted and are ready to assign.");
        }
    }

    private void logout() {
        dispose();
        new LoginFrame().setVisible(true);
    }
}
