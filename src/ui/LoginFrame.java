package ui;

import app.AppContext;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import model.User;

public class LoginFrame extends BaseFrame {
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);

    public LoginFrame() {
        super("Bug Tracking System - Login");
        setLayout(new BorderLayout());
        add(createHeader("Bug Tracking System"), BorderLayout.NORTH);
        add(createLoginPanel(), BorderLayout.CENTER);
        showNotification("Enter a username and password to open the correct role dashboard.");
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Username:"), gbc);

        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Password:"), gbc);

        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        JButton loginButton = new JButton("Login");
        styleButton(loginButton);
        loginButton.addActionListener(e -> login());
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        panel.add(loginButton, gbc);

        return panel;
    }

    private void login() {
        String password = new String(passwordField.getPassword());
        User user = AppContext.authService.login(usernameField.getText(), password);
        if (user == null) {
            showNotification("Invalid login. Check the username and password.");
            return;
        }

        dispose();
        if (user.getRole().equalsIgnoreCase("Reporter")) {
            new ReporterFrame(user).setVisible(true);
        } else if (user.getRole().equalsIgnoreCase("Admin")) {
            new AdminFrame(user).setVisible(true);
        } else if (user.getRole().equalsIgnoreCase("Developer")) {
            new DeveloperFrame(user).setVisible(true);
        }
    }
}
