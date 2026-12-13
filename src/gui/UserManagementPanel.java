package gui;

import dto.UserDTO;
import security.AccessControl;
import security.Session;
import service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * User Management screen: view user profile, register users, and update profiles with RBAC.
 */
public class UserManagementPanel extends JPanel {

    private final UserService userService;

    private final Theme.RoundedTextField lookupIdField = new Theme.RoundedTextField(10);
    private final DefaultTableModel userTableModel = new DefaultTableModel(
            new String[]{"User ID", "Name", "Email", "Role"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable userTable = new JTable(userTableModel);

    private final Theme.RoundedTextField regNameField = new Theme.RoundedTextField(18);
    private final Theme.RoundedTextField regEmailField = new Theme.RoundedTextField(18);
    private final Theme.RoundedPasswordField regPasswordField = new Theme.RoundedPasswordField(18);
    private final JComboBox<String> regRoleBox = new JComboBox<>(new String[]{"PARTICIPANT", "ORGANISER", "ADMIN"});

    private final Theme.RoundedTextField updIdField = new Theme.RoundedTextField(10);
    private final Theme.RoundedTextField updNameField = new Theme.RoundedTextField(18);
    private final Theme.RoundedTextField updEmailField = new Theme.RoundedTextField(18);

    public UserManagementPanel(UserService userService) {
        this.userService = userService;
        setBackground(Theme.MAIN_BACKGROUND);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(26, 28, 26, 28));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("User Management");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT_DARK);

        JLabel sub = new JLabel("View profiles, register accounts, and update user details");
        sub.setFont(Theme.regular(13));
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(sub);

        header.add(left, BorderLayout.WEST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        Theme.RoundedPanel tableCard = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel lookupBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        lookupBar.setOpaque(false);
        lookupBar.add(new JLabel("User ID:"));
        lookupBar.add(lookupIdField);
        Theme.RoundedButton viewBtn = Theme.primaryButton("View User");
        viewBtn.addActionListener(e -> handleViewUser());
        lookupBar.add(viewBtn);

        Theme.RoundedButton myProfileBtn = Theme.secondaryButton("My Profile");
        myProfileBtn.addActionListener(e -> loadUserIntoTable(Session.getUserId()));
        lookupBar.add(myProfileBtn);

        Theme.styleTable(userTable);
        userTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && userTable.getSelectedRow() >= 0) {
                int row = userTable.getSelectedRow();
                updIdField.setText(String.valueOf(userTableModel.getValueAt(row, 0)));
                updNameField.setText(String.valueOf(userTableModel.getValueAt(row, 1)));
                updEmailField.setText(String.valueOf(userTableModel.getValueAt(row, 2)));
            }
        });

        JScrollPane scroll = new JScrollPane(userTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(0, 170));

        tableCard.add(lookupBar, BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);

        JPanel formsRow = new JPanel(new GridLayout(1, 2, 18, 0));
        formsRow.setOpaque(false);
        formsRow.add(buildRegisterCard());
        formsRow.add(buildUpdateCard());

        body.add(tableCard, BorderLayout.NORTH);
        body.add(formsRow, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildRegisterCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Register New User");
        title.setFont(Theme.bold(16));
        title.setForeground(Theme.PRIMARY_DARK_PURPLE);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;
        card.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1;
        card.add(regNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        card.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1;
        card.add(regEmailField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        card.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        card.add(regPasswordField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        card.add(new JLabel("Role:"), gbc);
        gbc.gridx = 1;
        card.add(regRoleBox, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        Theme.RoundedButton registerBtn = Theme.accentButton("Register User");
        registerBtn.addActionListener(e -> handleRegisterUser());
        card.add(registerBtn, gbc);

        return card;
    }

    private JPanel buildUpdateCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Update Profile");
        title.setFont(Theme.bold(16));
        title.setForeground(Theme.PRIMARY_DARK_PURPLE);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;
        card.add(new JLabel("User ID:"), gbc);
        gbc.gridx = 1;
        card.add(updIdField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        card.add(new JLabel("New Name:"), gbc);
        gbc.gridx = 1;
        card.add(updNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        card.add(new JLabel("New Email:"), gbc);
        gbc.gridx = 1;
        card.add(updEmailField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        Theme.RoundedButton updateBtn = Theme.primaryButton("Update Profile");
        updateBtn.addActionListener(e -> handleUpdateUser());
        card.add(updateBtn, gbc);

        return card;
    }

    public void refresh() {
        regRoleBox.setEnabled(AccessControl.isAdmin());
        if (!AccessControl.isAdmin()) {
            regRoleBox.setSelectedItem("PARTICIPANT");
        }
        loadUserIntoTable(Session.getUserId());
    }

    private void handleViewUser() {
        try {
            int userId = Integer.parseInt(lookupIdField.getText().trim());
            if (!AccessControl.canAccessProfile(userId)) {
                JOptionPane.showMessageDialog(this,
                        "Access denied: you can only view your own profile.",
                        "Access Denied", JOptionPane.WARNING_MESSAGE);
                return;
            }
            loadUserIntoTable(userId);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric User ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void loadUserIntoTable(int userId) {
        new SwingWorker<UserDTO, Void>() {
            @Override
            protected UserDTO doInBackground() throws Exception {
                return userService.viewUser(userId);
            }

            @Override
            protected void done() {
                try {
                    UserDTO user = get();
                    userTableModel.setRowCount(0);
                    if (user != null) {
                        userTableModel.addRow(new Object[]{
                                user.getUserId(), user.getName(), user.getEmail(), user.getRole()
                        });
                        updIdField.setText(String.valueOf(user.getUserId()));
                        updNameField.setText(user.getName());
                        updEmailField.setText(user.getEmail());
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            cause.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleRegisterUser() {
        String name = regNameField.getText().trim();
        String email = regEmailField.getText().trim();
        String password = new String(regPasswordField.getPassword());
        String role = AccessControl.isAdmin() ? String.valueOf(regRoleBox.getSelectedItem()) : "PARTICIPANT";

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return userService.registerUser(new UserDTO(0, name, email, role), password);
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(UserManagementPanel.this,
                                "User registered successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        regNameField.setText("");
                        regEmailField.setText("");
                        regPasswordField.setText("");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            cause.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleUpdateUser() {
        int userId;
        try {
            userId = Integer.parseInt(updIdField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric User ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!AccessControl.canAccessProfile(userId)) {
            JOptionPane.showMessageDialog(this,
                    "Access denied: you can only update your own profile.",
                    "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = updNameField.getText().trim();
        String email = updEmailField.getText().trim();

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return userService.updateUser(new UserDTO(userId, name, email, null));
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(UserManagementPanel.this,
                                "Profile updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        loadUserIntoTable(userId);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            cause.getMessage(), "Update Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
