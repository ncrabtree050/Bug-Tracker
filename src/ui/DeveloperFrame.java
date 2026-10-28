package ui;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import model.User;

public class DeveloperFrame extends BaseFrame {
    private final User user;
    private final JTextField bugIdField = new JTextField(8);
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{"Assigned", "In Progress", "Testing", "Resolved", "Closed"});
    private final BugTableModel tableModel = new BugTableModel();

    public DeveloperFrame(User user) {
        super("Developer Dashboard");
        this.user = user;
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(WHITE);
        add(createHeader("Developer Dashboard - Hello " + user.getDisplayName()), BorderLayout.NORTH);
        add(createActionPanel(), BorderLayout.SOUTH);
        add(createTablePanel(), BorderLayout.CENTER);
        refreshTable();
        showDeveloperNotification();
    }

    private JScrollPane createTablePanel() {
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("My Assigned Bugs"));
        return scrollPane;
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(6, 14, 14, 14));
        panel.add(new JLabel("Bug ID:"));
        panel.add(bugIdField);
        panel.add(new JLabel("New Status:"));
        panel.add(statusBox);

        JButton updateButton = new JButton("Update Status");
        styleButton(updateButton);
        updateButton.addActionListener(e -> updateStatus());

        JButton refreshButton = new JButton("Refresh");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> {
            refreshTable();
            showDeveloperNotification();
        });

        JButton logoutButton = new JButton("Logout");
        styleSecondaryButton(logoutButton);
        logoutButton.addActionListener(e -> logout());

        panel.add(updateButton);
        panel.add(refreshButton);
        panel.add(logoutButton);
        return panel;
    }

    private void updateStatus() {
        try {
            int bugId = Integer.parseInt(bugIdField.getText().trim());
            String status = statusBox.getSelectedItem().toString();
            boolean success = AppContext.bugService.updateStatus(bugId, user.getUsername(), status);
            if (success) {
                bugIdField.setText("");
                refreshTable();
                showNotification("Bug status updated successfully to " + status + ".");
            } else {
                showNotification("Update failed. Make sure this bug is assigned to you.");
            }
        } catch (NumberFormatException ex) {
            showNotification("Bug ID must be a number.");
        }
    }

    private void refreshTable() {
        tableModel.setBugs(AppContext.bugService.getDeveloperBugs(user.getUsername()));
    }

    private void showDeveloperNotification() {
        int count = AppContext.bugService.countNewAssignmentsForDeveloper(user.getUsername());
        if (count == 0) {
            showNotification("No new assigned bugs right now.");
        } else if (count == 1) {
            showNotification("You have been assigned 1 new bug.");
        } else {
            showNotification("You have been assigned " + count + " new bugs.");
        }
    }

    private void logout() {
        dispose();
        new LoginFrame().setVisible(true);
    }
}
