package gui;

import dto.UserDTO;
import security.Session;
import service.EventService;
import service.RegistrationService;
import service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main application shell with dark purple sidebar and light CardLayout content area.
 */
public class MainShellPanel extends JPanel {

    public static final String CARD_DASHBOARD = "DASHBOARD";
    public static final String CARD_USERS = "USERS";
    public static final String CARD_EVENTS = "EVENTS";
    public static final String CARD_REGISTRATIONS = "REGISTRATIONS";

    private final UserService userService;
    private final Runnable onLogout;

    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);

    private final JLabel userInfoLabel = new JLabel("User");
    private final JLabel roleLabel = new JLabel("ROLE");

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final UserManagementPanel userPanel;
    private final EventManagementPanel eventPanel;
    private final RegistrationAttendancePanel registrationPanel;

    public MainShellPanel(UserService userService, EventService eventService,
                          RegistrationService registrationService, Runnable onLogout) {
        this.userService = userService;
        this.onLogout = onLogout;

        setLayout(new BorderLayout());
        setBackground(Theme.MAIN_BACKGROUND);

        dashboardPanel = new DashboardPanel(userService, eventService, registrationService, this::navigateTo);
        userPanel = new UserManagementPanel(userService);
        eventPanel = new EventManagementPanel(eventService);
        registrationPanel = new RegistrationAttendancePanel(registrationService, eventService);

        contentPanel.setBackground(Theme.MAIN_BACKGROUND);
        contentPanel.add(dashboardPanel, CARD_DASHBOARD);
        contentPanel.add(userPanel, CARD_USERS);
        contentPanel.add(eventPanel, CARD_EVENTS);
        contentPanel.add(registrationPanel, CARD_REGISTRATIONS);

        add(buildSidebar(), BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(Theme.PRIMARY_DARK_PURPLE);
        sidebar.setLayout(new BorderLayout());
        sidebar.setBorder(new EmptyBorder(24, 18, 24, 18));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("EMS Portal");
        brand.setFont(Theme.bold(20));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        userInfoLabel.setFont(Theme.bold(14));
        userInfoLabel.setForeground(Theme.LAVENDER);
        userInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        roleLabel.setFont(Theme.regular(12));
        roleLabel.setForeground(new Color(0xC6, 0xCB, 0xE2));
        roleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(brand);
        top.add(Box.createVerticalStrut(16));
        top.add(userInfoLabel);
        top.add(Box.createVerticalStrut(2));
        top.add(roleLabel);
        top.add(Box.createVerticalStrut(28));

        addNavButton(top, "Dashboard", CARD_DASHBOARD);
        addNavButton(top, "User Management", CARD_USERS);
        addNavButton(top, "Event Management", CARD_EVENTS);
        addNavButton(top, "Registration & Attendance", CARD_REGISTRATIONS);

        Theme.RoundedButton logoutBtn = Theme.accentButton("Logout");
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logoutBtn.addActionListener(e -> onLogout.run());

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(logoutBtn, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel parent, String text, String cardName) {
        JButton btn = new JButton(text);
        btn.setFont(Theme.bold(13));
        btn.setForeground(Color.WHITE);
        btn.setBackground(Theme.PRIMARY_DARK_PURPLE);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(11, 14, 11, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);

        btn.addActionListener(e -> navigateTo(cardName));
        navButtons.put(cardName, btn);
        parent.add(btn);
        parent.add(Box.createVerticalStrut(8));
    }

    public void navigateTo(String cardName) {
        contentLayout.show(contentPanel, cardName);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardName);
            entry.getValue().setBackground(active ? Theme.MUTED_PURPLE : Theme.PRIMARY_DARK_PURPLE);
        }
        if (CARD_DASHBOARD.equals(cardName)) {
            dashboardPanel.refresh();
        } else if (CARD_USERS.equals(cardName)) {
            userPanel.refresh();
        } else if (CARD_EVENTS.equals(cardName)) {
            eventPanel.refresh();
        } else if (CARD_REGISTRATIONS.equals(cardName)) {
            registrationPanel.refresh();
        }
    }

    public void onSessionStarted() {
        roleLabel.setText("Role: " + Session.getRole());
        userInfoLabel.setText("User #" + Session.getUserId());

        new SwingWorker<UserDTO, Void>() {
            @Override
            protected UserDTO doInBackground() throws Exception {
                return userService.viewUser(Session.getUserId());
            }

            @Override
            protected void done() {
                try {
                    UserDTO user = get();
                    if (user != null) {
                        userInfoLabel.setText(user.getName());
                    }
                } catch (Exception ignored) {
                    // Keep fallback label
                }
            }
        }.execute();

        navigateTo(CARD_DASHBOARD);
    }
}
