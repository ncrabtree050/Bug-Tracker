package ui;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import model.Bug;
import model.User;

public class ReporterFrame extends BaseFrame {
    private final User user;
    private final JTextField titleField = new JTextField();
    private final JTextArea descriptionArea = new JTextArea(3, 24);
    private final JTextArea stepsArea = new JTextArea(3, 24);
    private final JComboBox<String> severityBox = new JComboBox<>(new String[]{"Low", "Medium", "High", "Critical"});
    private final JComboBox<String> priorityBox = new JComboBox<>(new String[]{"Low", "Medium", "High", "Urgent"});
    private final BugTableModel tableModel = new BugTableModel();

    public ReporterFrame(User user) {
        super("Reporter Dashboard");
        this.user = user;
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(WHITE);
        add(createHeader("Reporter Dashboard - Hello " + user.getDisplayName()), BorderLayout.NORTH);
        add(createFormPanel(), BorderLayout.WEST);
        add(createTablePanel(), BorderLayout.CENTER);
        refreshTable();
        showNotification("Welcome " + user.getDisplayName() + ". Submit a bug and it will appear for the admin.");
    }

    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 8));

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.setBackground(WHITE);
        form.add(new JLabel("Bug Title"));
        form.add(titleField);
        form.add(new JLabel("Description"));
        form.add(new JScrollPane(descriptionArea));
        form.add(new JLabel("Steps to Reproduce"));
        form.add(new JScrollPane(stepsArea));
        form.add(new JLabel("Severity"));
        form.add(severityBox);
        form.add(new JLabel("Priority"));
        form.add(priorityBox);

        JButton submitButton = new JButton("Submit Bug");
        styleButton(submitButton);
        submitButton.addActionListener(e -> submitBug());

        JButton logoutButton = new JButton("Logout");
        styleSecondaryButton(logoutButton);
        logoutButton.addActionListener(e -> logout());

        form.add(submitButton);
        form.add(logoutButton);

        panel.add(form, BorderLayout.NORTH);
        return panel;
    }

    private JScrollPane createTablePanel() {
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createTitledBorder("My Submitted Bugs"));
        return scrollPane;
    }

    private void submitBug() {
        try {
            Bug bug = AppContext.bugService.submitBug(
                    titleField.getText(),
                    descriptionArea.getText(),
                    stepsArea.getText(),
                    severityBox.getSelectedItem().toString(),
                    priorityBox.getSelectedItem().toString(),
                    user.getUsername()
            );
            clearForm();
            refreshTable();
            showNotification("Bug submitted successfully. Bug ID: " + bug.getId() + ". Admin will see it as ready to assign.");
        } catch (IllegalArgumentException ex) {
            showNotification(ex.getMessage());
        }
    }

    private void clearForm() {
        titleField.setText("");
        descriptionArea.setText("");
        stepsArea.setText("");
        severityBox.setSelectedIndex(0);
        priorityBox.setSelectedIndex(0);
    }

    private void refreshTable() {
        tableModel.setBugs(AppContext.bugService.getReporterBugs(user.getUsername()));
    }

    private void logout() {
        dispose();
        new LoginFrame().setVisible(true);
    }
}
