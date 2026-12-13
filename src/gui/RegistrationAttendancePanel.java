package gui;

import dto.AttendanceDTO;
import dto.EventDTO;
import dto.RegistrationDTO;
import security.AccessControl;
import security.Session;
import service.EventService;
import service.RegistrationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Registration and Attendance screen: register participants, cancel registrations, and mark attendance.
 */
public class RegistrationAttendancePanel extends JPanel {

    private final RegistrationService registrationService;
    private final EventService eventService;

    private final DefaultTableModel regModel = new DefaultTableModel(
            new String[]{"Reg ID", "User ID", "Event ID", "Reg Date", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable regTable = new JTable(regModel);

    private final DefaultTableModel attModel = new DefaultTableModel(
            new String[]{"Registration ID", "Attendance Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable attTable = new JTable(attModel);

    private final Theme.RoundedTextField regUserIdField = new Theme.RoundedTextField(8);
    private final Theme.RoundedTextField regEventIdField = new Theme.RoundedTextField(8);
    private final Theme.RoundedTextField attEventIdField = new Theme.RoundedTextField(8);

    public RegistrationAttendancePanel(RegistrationService registrationService, EventService eventService) {
        this.registrationService = registrationService;
        this.eventService = eventService;

        setBackground(Theme.MAIN_BACKGROUND);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(26, 28, 26, 28));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildSplitContent(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Registration & Attendance");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT_DARK);

        JLabel sub = new JLabel("Manage participant registrations and event attendance");
        sub.setFont(Theme.regular(13));
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(sub);

        Theme.RoundedButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());

        header.add(left, BorderLayout.WEST);
        header.add(refreshBtn, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSplitContent() {
        JPanel grid = new JPanel(new GridLayout(2, 1, 0, 18));
        grid.setOpaque(false);
        grid.add(buildRegistrationsCard());
        grid.add(buildAttendanceCard());
        return grid;
    }

    private JPanel buildRegistrationsCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        JLabel lbl = new JLabel("Registrations");
        lbl.setFont(Theme.bold(16));
        lbl.setForeground(Theme.PRIMARY_DARK_PURPLE);
        top.add(lbl);

        top.add(Box.createHorizontalStrut(12));
        top.add(new JLabel("User ID:"));
        top.add(regUserIdField);
        top.add(new JLabel("Event ID:"));
        top.add(regEventIdField);

        Theme.RoundedButton registerBtn = Theme.accentButton("Register");
        registerBtn.addActionListener(e -> handleRegister());
        top.add(registerBtn);

        Theme.RoundedButton cancelBtn = Theme.secondaryButton("Cancel Selected");
        cancelBtn.addActionListener(e -> handleCancelSelected());
        top.add(cancelBtn);

        Theme.RoundedButton filterEventBtn = Theme.primaryButton("Filter by Event");
        filterEventBtn.addActionListener(e -> handleFilterByEvent());
        top.add(filterEventBtn);

        Theme.RoundedButton statusBtn = Theme.secondaryButton("Check Status");
        statusBtn.addActionListener(e -> handleCheckStatus());
        top.add(statusBtn);

        Theme.styleTable(regTable);
        JScrollPane scroll = new JScrollPane(regTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildAttendanceCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        JLabel lbl = new JLabel("Attendance");
        lbl.setFont(Theme.bold(16));
        lbl.setForeground(Theme.PRIMARY_DARK_PURPLE);
        top.add(lbl);

        top.add(Box.createHorizontalStrut(12));
        top.add(new JLabel("Event ID:"));
        top.add(attEventIdField);

        Theme.RoundedButton loadAttBtn = Theme.primaryButton("Load Attendance");
        loadAttBtn.addActionListener(e -> handleLoadAttendance());
        top.add(loadAttBtn);

        Theme.RoundedButton markPresentBtn = Theme.accentButton("Mark Present");
        markPresentBtn.addActionListener(e -> handleMarkAttendance("PRESENT"));
        top.add(markPresentBtn);

        Theme.RoundedButton markAbsentBtn = Theme.secondaryButton("Mark Absent");
        markAbsentBtn.addActionListener(e -> handleMarkAttendance("ABSENT"));
        top.add(markAbsentBtn);

        Theme.styleTable(attTable);
        JScrollPane scroll = new JScrollPane(attTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        regUserIdField.setText(String.valueOf(Session.getUserId()));
        regUserIdField.setEnabled(AccessControl.isAdmin());

        new SwingWorker<List<RegistrationDTO>, Void>() {
            @Override
            protected List<RegistrationDTO> doInBackground() throws Exception {
                if (AccessControl.isAdmin() || AccessControl.isOrganiser()) {
                    return registrationService.getAllRegistrations();
                }
                return registrationService.getRegistrationsByUser(Session.getUserId());
            }

            @Override
            protected void done() {
                try {
                    List<RegistrationDTO> list = get();
                    regModel.setRowCount(0);
                    for (RegistrationDTO r : list) {
                        regModel.addRow(new Object[]{
                                r.getRegistrationId(), r.getUserId(), r.getEventId(),
                                r.getRegistrationDate(), r.getStatus()
                        });
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Error Loading Registrations", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleRegister() {
        int userId;
        int eventId;
        try {
            userId = Integer.parseInt(regUserIdField.getText().trim());
            eventId = Integer.parseInt(regEventIdField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric User ID and Event ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!AccessControl.canRegisterOrCancel(userId)) {
            JOptionPane.showMessageDialog(this,
                    "Access denied: you do not have permission to register this user.",
                    "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return registrationService.registerForEvent(userId, eventId);
            }

            @Override
            protected void done() {
                try {
                    String msg = get();
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            msg, "Registration Successful", JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleCancelSelected() {
        int row = regTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a registration to cancel.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int regId = (int) regModel.getValueAt(row, 0);
        int ownerId = (int) regModel.getValueAt(row, 1);

        if (!AccessControl.canRegisterOrCancel(ownerId)) {
            JOptionPane.showMessageDialog(this,
                    "Access denied: you can only cancel your own registrations.",
                    "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Cancel registration #" + regId + "?",
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return registrationService.cancelRegistration(regId);
            }

            @Override
            protected void done() {
                try {
                    String msg = get();
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            msg, "Cancelled", JOptionPane.INFORMATION_MESSAGE);
                    refresh();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Cancel Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleFilterByEvent() {
        int eventId;
        try {
            eventId = Integer.parseInt(regEventIdField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric Event ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<List<RegistrationDTO>, Void>() {
            @Override
            protected List<RegistrationDTO> doInBackground() throws Exception {
                return registrationService.getRegistrationsByEvent(eventId);
            }

            @Override
            protected void done() {
                try {
                    List<RegistrationDTO> list = get();
                    regModel.setRowCount(0);
                    for (RegistrationDTO r : list) {
                        regModel.addRow(new Object[]{
                                r.getRegistrationId(), r.getUserId(), r.getEventId(),
                                r.getRegistrationDate(), r.getStatus()
                        });
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Filter Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleCheckStatus() {
        int userId;
        int eventId;
        try {
            userId = Integer.parseInt(regUserIdField.getText().trim());
            eventId = Integer.parseInt(regEventIdField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric User ID and Event ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return registrationService.checkStatus(userId, eventId);
            }

            @Override
            protected void done() {
                try {
                    String status = get();
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            "Registration Status for User #" + userId + " on Event #" + eventId + ": " + status,
                            "Registration Status", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Status Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleLoadAttendance() {
        int eventId;
        try {
            eventId = Integer.parseInt(attEventIdField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric Event ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<List<AttendanceDTO>, Void>() {
            @Override
            protected List<AttendanceDTO> doInBackground() throws Exception {
                return registrationService.getAttendanceByEvent(eventId);
            }

            @Override
            protected void done() {
                try {
                    List<AttendanceDTO> list = get();
                    attModel.setRowCount(0);
                    for (AttendanceDTO a : list) {
                        attModel.addRow(new Object[]{a.getRegistrationId(), a.getStatus()});
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Attendance Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleMarkAttendance(String status) {
        int row = regTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a registration in the Registrations table first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int regId = (int) regModel.getValueAt(row, 0);
        int eventId = (int) regModel.getValueAt(row, 2);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                EventDTO event = eventService.getEventById(eventId);
                if (!AccessControl.canManageEvent(event.getOrganizerId())) {
                    throw new SecurityException("Access denied: only admins or the event organiser can mark attendance.");
                }
                return registrationService.markAttendance(regId, status);
            }

            @Override
            protected void done() {
                try {
                    String msg = get();
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            msg, "Attendance Marked", JOptionPane.INFORMATION_MESSAGE);
                    attEventIdField.setText(String.valueOf(eventId));
                    handleLoadAttendance();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(RegistrationAttendancePanel.this,
                            cause.getMessage(), "Attendance Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
