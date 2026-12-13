package gui;

import database.DatabaseSetup;
import security.Session;
import service.EventService;
import service.RegistrationService;
import service.UserService;

import javax.swing.*;
import java.awt.*;

/**
 * GUI entry point for the Event Management System.
 */
public class EMSApplication extends JFrame {

    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_MAIN = "MAIN";

    private final UserService userService = new UserService();
    private final EventService eventService = new EventService();
    private final RegistrationService registrationService = new RegistrationService();

    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout);
    private final MainShellPanel mainShell;

    public EMSApplication() {
        super("Event Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);

        mainShell = new MainShellPanel(userService, eventService, registrationService, this::handleLogout);
        LoginPanel loginPanel = new LoginPanel(userService, this::handleLoginSuccess);

        rootPanel.add(loginPanel, CARD_LOGIN);
        rootPanel.add(mainShell, CARD_MAIN);
        setContentPane(rootPanel);
        rootLayout.show(rootPanel, CARD_LOGIN);
    }

    private void handleLoginSuccess() {
        mainShell.onSessionStarted();
        rootLayout.show(rootPanel, CARD_MAIN);
    }

    private void handleLogout() {
        Session.logout();
        rootLayout.show(rootPanel, CARD_LOGIN);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing L&F
            }

            boolean isDbReady = DatabaseSetup.verifyDatabase();
            if (!isDbReady) {
                JOptionPane.showMessageDialog(null,
                        "Database verification failed. Please check db.properties and MySQL, then restart.",
                        "Database Connection Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            new EMSApplication().setVisible(true);
        });
    }
}
