package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class BaseFrame extends JFrame {
    protected static final Color RED = new Color(178, 34, 34);
    protected static final Color DARK_RED = new Color(130, 20, 20);
    protected static final Color WHITE = Color.WHITE;
    protected static final Color LIGHT_RED = new Color(255, 240, 240);
    protected static final Color TEXT = new Color(35, 35, 35);

    private final JLabel notificationLabel = new JLabel(" ", SwingConstants.LEFT);

    public BaseFrame(String title) {
        super(title);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 560);
        setMinimumSize(new Dimension(760, 480));
        setLocationRelativeTo(null);
    }

    protected JPanel createHeader(String text) {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(WHITE);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(RED);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel label = new JLabel(text, SwingConstants.LEFT);
        label.setForeground(WHITE);
        label.setFont(new Font("Arial", Font.BOLD, 22));
        header.add(label, BorderLayout.CENTER);

        notificationLabel.setOpaque(true);
        notificationLabel.setBackground(LIGHT_RED);
        notificationLabel.setForeground(DARK_RED);
        notificationLabel.setFont(new Font("Arial", Font.BOLD, 13));
        notificationLabel.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 18));

        top.add(header, BorderLayout.NORTH);
        top.add(notificationLabel, BorderLayout.SOUTH);
        return top;
    }

    protected void showNotification(String message) {
        notificationLabel.setText(message == null || message.isEmpty() ? " " : "  " + message);
    }

    protected void styleButton(JButton button) {
        button.setBackground(RED);
        button.setForeground(WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    protected void styleSecondaryButton(JButton button) {
        button.setBackground(WHITE);
        button.setForeground(RED);
        button.setFocusPainted(false);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBorder(BorderFactory.createLineBorder(RED, 1));
    }

    protected void setWhiteBackground(Component component) {
        component.setBackground(WHITE);
    }
}
