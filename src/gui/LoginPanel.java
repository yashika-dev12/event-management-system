package gui;

import dto.UserDTO;
import security.Session;
import service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Login screen with email/password authentication and participant sign-up.
 */
public class LoginPanel extends JPanel {

    private final UserService userService;
    private final Runnable onLoginSuccess;

    private final Theme.RoundedTextField emailField = new Theme.RoundedTextField(22);
    private final Theme.RoundedPasswordField passwordField = new Theme.RoundedPasswordField(22);
    private final Theme.RoundedButton loginButton = Theme.primaryButton("Login");
    private final Theme.RoundedButton signUpButton = Theme.secondaryButton("Sign Up");

    public LoginPanel(UserService userService, Runnable onLoginSuccess) {
        this.userService = userService;
        this.onLoginSuccess = onLoginSuccess;
        setBackground(Theme.MAIN_BACKGROUND);
        setLayout(new GridBagLayout());
        initUI();
    }

    private void initUI() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(18, Theme.CARD_BG, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(36, 40, 36, 40));
        card.setPreferredSize(new Dimension(420, 410));

        JLabel title = new JLabel("Event Management System");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.PRIMARY_DARK_PURPLE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in to continue to your workspace");
        subtitle.setFont(Theme.regular(13));
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel emailLabel = new JLabel("Email Address");
        emailLabel.setFont(Theme.bold(13));
        emailLabel.setForeground(Theme.TEXT_DARK);
        emailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setFont(Theme.bold(13));
        passwordLabel.setForeground(Theme.TEXT_DARK);
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setOpaque(false);
        buttonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonRow.add(loginButton);
        buttonRow.add(signUpButton);

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(26));
        card.add(emailLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(emailField);
        card.add(Box.createVerticalStrut(16));
        card.add(passwordLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(passwordField);
        card.add(Box.createVerticalStrut(26));
        card.add(buttonRow);

        add(card);

        loginButton.addActionListener(e -> performLogin());
        passwordField.addActionListener(e -> performLogin());
        signUpButton.addActionListener(e -> openSignUpDialog());
    }

    private void performLogin() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());

        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");

        new SwingWorker<UserDTO, Void>() {
            @Override
            protected UserDTO doInBackground() throws Exception {
                return userService.login(email, password);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                loginButton.setText("Login");
                try {
                    UserDTO user = get();
                    if (user == null) {
                        JOptionPane.showMessageDialog(LoginPanel.this,
                                "Invalid email or password.",
                                "Login Failed", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    Session.login(user);
                    passwordField.setText("");
                    onLoginSuccess.run();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(LoginPanel.this,
                            cause.getMessage(),
                            "Login Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void openSignUpDialog() {
        Theme.RoundedTextField nameField = new Theme.RoundedTextField(20);
        Theme.RoundedTextField regEmailField = new Theme.RoundedTextField(20);
        Theme.RoundedPasswordField regPassField = new Theme.RoundedPasswordField(20);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Full Name:"));
        form.add(nameField);
        form.add(new JLabel("Email:"));
        form.add(regEmailField);
        form.add(new JLabel("Password:"));
        form.add(regPassField);

        int result = JOptionPane.showConfirmDialog(this, form, "Participant Sign Up",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String email = regEmailField.getText().trim();
        String password = new String(regPassField.getPassword());

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return userService.registerUser(new UserDTO(0, name, email, "PARTICIPANT"), password);
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(LoginPanel.this,
                                "Account created! You can now log in.",
                                "Sign Up Successful", JOptionPane.INFORMATION_MESSAGE);
                        emailField.setText(email);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(LoginPanel.this,
                            cause.getMessage(),
                            "Sign Up Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
