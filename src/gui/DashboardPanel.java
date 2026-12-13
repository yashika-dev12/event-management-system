package gui;

import dto.AttendanceDTO;
import dto.EventDTO;
import dto.RegistrationDTO;
import dto.UserDTO;
import security.AccessControl;
import security.Session;
import service.EventService;
import service.RegistrationService;
import service.UserService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dashboard screen with welcome header, summary cards, quick actions, and upcoming events.
 */
public class DashboardPanel extends JPanel {

    private final UserService userService;
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final Consumer<String> navigator;

    private final JLabel welcomeLabel = new JLabel("Welcome!");
    private final JLabel usersCountLabel = new JLabel("—");
    private final JLabel eventsCountLabel = new JLabel("—");
    private final JLabel registrationsCountLabel = new JLabel("—");
    private final JLabel attendanceCountLabel = new JLabel("—");

    private final DefaultTableModel upcomingModel = new DefaultTableModel(
            new String[]{"ID", "Event Name", "Date", "Venue", "Capacity", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public DashboardPanel(UserService userService, EventService eventService,
                          RegistrationService registrationService, Consumer<String> navigator) {
        this.userService = userService;
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.navigator = navigator;

        setBackground(Theme.MAIN_BACKGROUND);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(26, 28, 26, 28));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        welcomeLabel.setFont(Theme.bold(24));
        welcomeLabel.setForeground(Theme.TEXT_DARK);

        JLabel sub = new JLabel("Overview of your Event Management System");
        sub.setFont(Theme.regular(13));
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(welcomeLabel);
        left.add(Box.createVerticalStrut(4));
        left.add(sub);

        Theme.RoundedButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());

        header.add(left, BorderLayout.WEST);
        header.add(refreshBtn, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(0, 20));
        center.setOpaque(false);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 16, 0));
        cardsRow.setOpaque(false);
        cardsRow.add(createSummaryCard("Current User", usersCountLabel, Theme.PRIMARY_DARK_PURPLE));
        cardsRow.add(createSummaryCard("Total Events", eventsCountLabel, Theme.MUTED_PURPLE));
        cardsRow.add(createSummaryCard("Registrations", registrationsCountLabel, Theme.CRIMSON_ACCENT));
        cardsRow.add(createSummaryCard("Attendance Records", attendanceCountLabel, Theme.LAVENDER));

        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.add(buildQuickActions(), BorderLayout.NORTH);
        middle.add(buildUpcomingEventsCard(), BorderLayout.CENTER);

        center.add(cardsRow, BorderLayout.NORTH);
        center.add(middle, BorderLayout.CENTER);
        return center;
    }

    private JPanel createSummaryCard(String title, JLabel valueLabel, Color accent) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.bold(13));
        titleLbl.setForeground(Theme.TEXT_MUTED);

        valueLabel.setFont(Theme.bold(26));
        valueLabel.setForeground(accent);

        card.add(titleLbl);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLabel);
        return card;
    }

    private JPanel buildQuickActions() {
        Theme.RoundedPanel panel = new Theme.RoundedPanel(14, Theme.CARD_BG, true);
        panel.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 12));
        panel.setBorder(new EmptyBorder(4, 8, 4, 8));

        JLabel lbl = new JLabel("Quick Actions:");
        lbl.setFont(Theme.bold(13));
        lbl.setForeground(Theme.TEXT_DARK);
        panel.add(lbl);

        Theme.RoundedButton eventsBtn = Theme.primaryButton("Manage Events");
        eventsBtn.addActionListener(e -> navigator.accept(MainShellPanel.CARD_EVENTS));
        panel.add(eventsBtn);

        Theme.RoundedButton regBtn = Theme.accentButton("Registrations & Attendance");
        regBtn.addActionListener(e -> navigator.accept(MainShellPanel.CARD_REGISTRATIONS));
        panel.add(regBtn);

        Theme.RoundedButton userBtn = Theme.secondaryButton("User Profile");
        userBtn.addActionListener(e -> navigator.accept(MainShellPanel.CARD_USERS));
        panel.add(userBtn);

        return panel;
    }

    private JPanel buildUpcomingEventsCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Upcoming Events");
        title.setFont(Theme.bold(16));
        title.setForeground(Theme.PRIMARY_DARK_PURPLE);

        JTable table = new JTable(upcomingModel);
        Theme.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        card.add(title, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        new SwingWorker<DashboardData, Void>() {
            @Override
            protected DashboardData doInBackground() throws Exception {
                UserDTO currentUser = userService.viewUser(Session.getUserId());
                List<EventDTO> events = eventService.viewAllEvents();
                List<RegistrationDTO> regs = (AccessControl.isAdmin() || AccessControl.isOrganiser())
                        ? registrationService.getAllRegistrations()
                        : registrationService.getRegistrationsByUser(Session.getUserId());

                int attendanceCount = 0;
                for (EventDTO ev : events) {
                    List<AttendanceDTO> att = registrationService.getAttendanceByEvent(ev.getEventId());
                    attendanceCount += att.size();
                }
                return new DashboardData(currentUser, events, regs.size(), attendanceCount);
            }

            @Override
            protected void done() {
                try {
                    DashboardData data = get();
                    String name = data.user != null ? data.user.getName() : "User";
                    welcomeLabel.setText("Welcome, " + name + "!");
                    usersCountLabel.setText(Session.getRole());
                    eventsCountLabel.setText(String.valueOf(data.events.size()));
                    registrationsCountLabel.setText(String.valueOf(data.registrationCount));
                    attendanceCountLabel.setText(String.valueOf(data.attendanceCount));

                    upcomingModel.setRowCount(0);
                    LocalDate today = LocalDate.now();
                    for (EventDTO ev : data.events) {
                        boolean isUpcoming = ev.getEventDate() != null && !ev.getEventDate().isBefore(today)
                                && !"CANCELLED".equalsIgnoreCase(ev.getStatus())
                                && !"COMPLETED".equalsIgnoreCase(ev.getStatus());
                        if (isUpcoming) {
                            upcomingModel.addRow(new Object[]{
                                    ev.getEventId(), ev.getEventName(), ev.getEventDate(),
                                    ev.getVenue(), ev.getCapacity(), ev.getStatus()
                            });
                        }
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(DashboardPanel.this,
                            cause.getMessage(), "Dashboard Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private record DashboardData(UserDTO user, List<EventDTO> events, int registrationCount, int attendanceCount) {
    }
}
