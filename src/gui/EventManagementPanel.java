package gui;

import dto.EventDTO;
import security.AccessControl;
import security.Session;
import service.EventService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Event Management screen: view, search by ID, filter, create, update, and delete events.
 */
public class EventManagementPanel extends JPanel {

    private final EventService eventService;

    private final Theme.RoundedTextField searchIdField = new Theme.RoundedTextField(8);
    private final Theme.RoundedTextField filterField = new Theme.RoundedTextField(16);
    private final JComboBox<String> sortBox = new JComboBox<>(new String[]{"Date (Default)", "Name", "Capacity"});

    private final DefaultTableModel eventModel = new DefaultTableModel(
            new String[]{"ID", "Name", "Date", "Venue", "Capacity", "Status", "Category", "Organiser ID"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable eventTable = new JTable(eventModel);

    private List<EventDTO> cachedEvents = new ArrayList<>();
    private Map<Integer, String> categoriesMap = new LinkedHashMap<>();

    private final Theme.RoundedButton viewBtn = Theme.secondaryButton("View Details");
    private final Theme.RoundedButton createBtn = Theme.accentButton("Create Event");
    private final Theme.RoundedButton updateBtn = Theme.primaryButton("Update Selected");
    private final Theme.RoundedButton deleteBtn = Theme.secondaryButton("Delete Selected");

    public EventManagementPanel(EventService eventService) {
        this.eventService = eventService;
        setBackground(Theme.MAIN_BACKGROUND);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(26, 28, 26, 28));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Event Management");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT_DARK);

        JLabel sub = new JLabel("View, search by ID, create, update, and delete events");
        sub.setFont(Theme.regular(13));
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(viewBtn);
        actions.add(createBtn);
        actions.add(updateBtn);
        actions.add(deleteBtn);

        viewBtn.addActionListener(e -> handleViewSelected());
        createBtn.addActionListener(e -> openEventDialog(null));
        updateBtn.addActionListener(e -> handleUpdateSelected());
        deleteBtn.addActionListener(e -> handleDeleteSelected());

        header.add(left, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildTableCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.CARD_BG, true);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBar.setOpaque(false);

        searchBar.add(new JLabel("Event ID:"));
        searchBar.add(searchIdField);
        Theme.RoundedButton searchIdBtn = Theme.primaryButton("Search by ID");
        searchIdBtn.addActionListener(e -> handleSearchById());
        searchBar.add(searchIdBtn);

        searchBar.add(Box.createHorizontalStrut(10));
        searchBar.add(new JLabel("Filter:"));
        searchBar.add(filterField);
        Theme.RoundedButton filterBtn = Theme.secondaryButton("Filter");
        filterBtn.addActionListener(e -> applyFilter());
        searchBar.add(filterBtn);

        searchBar.add(Box.createHorizontalStrut(10));
        searchBar.add(new JLabel("Sort:"));
        searchBar.add(sortBox);
        sortBox.addActionListener(e -> applyFilter());

        Theme.RoundedButton refreshBtn = Theme.secondaryButton("Show All");
        refreshBtn.addActionListener(e -> {
            searchIdField.setText("");
            filterField.setText("");
            refresh();
        });
        searchBar.add(refreshBtn);

        searchIdField.addActionListener(e -> handleSearchById());
        filterField.addActionListener(e -> applyFilter());

        Theme.styleTable(eventTable);
        JScrollPane scroll = new JScrollPane(eventTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        card.add(searchBar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        boolean canCreate = AccessControl.canCreateEvents();
        createBtn.setEnabled(canCreate);
        updateBtn.setEnabled(canCreate);
        deleteBtn.setEnabled(canCreate);

        new SwingWorker<EventLoadResult, Void>() {
            @Override
            protected EventLoadResult doInBackground() throws Exception {
                Map<Integer, String> cats = eventService.getAllCategories();
                List<EventDTO> events = eventService.viewAllEvents();
                return new EventLoadResult(cats, events);
            }

            @Override
            protected void done() {
                try {
                    EventLoadResult res = get();
                    categoriesMap = res.categories != null ? res.categories : new LinkedHashMap<>();
                    cachedEvents = res.events != null ? res.events : new ArrayList<>();
                    applyFilter();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(EventManagementPanel.this,
                            cause.getMessage(), "Error Loading Events", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void handleSearchById() {
        String raw = searchIdField.getText().trim();
        if (raw.isEmpty()) {
            applyFilter();
            return;
        }
        int eventId;
        try {
            eventId = Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric Event ID.",
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<EventDTO, Void>() {
            @Override
            protected EventDTO doInBackground() throws Exception {
                return eventService.getEventById(eventId);
            }

            @Override
            protected void done() {
                try {
                    EventDTO ev = get();
                    eventModel.setRowCount(0);
                    if (ev != null) {
                        addEventRow(ev);
                        eventTable.setRowSelectionInterval(0, 0);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(EventManagementPanel.this,
                            cause.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyFilter() {
        String query = filterField.getText().trim().toLowerCase();
        String sortChoice = String.valueOf(sortBox.getSelectedItem());
        java.util.Comparator<EventDTO> comparator = switch (sortChoice) {
            case "Name" -> util.EventComparators.BY_NAME;
            case "Capacity" -> util.EventComparators.BY_CAPACITY;
            default -> util.EventComparators.BY_DATE;
        };

        eventModel.setRowCount(0);
        for (EventDTO ev : util.EventComparators.sorted(cachedEvents, comparator)) {
            boolean matches = query.isEmpty()
                    || (ev.getEventName() != null && ev.getEventName().toLowerCase().contains(query))
                    || (ev.getVenue() != null && ev.getVenue().toLowerCase().contains(query))
                    || (ev.getStatus() != null && ev.getStatus().toLowerCase().contains(query));
            if (matches) {
                addEventRow(ev);
            }
        }
    }

    private void addEventRow(EventDTO ev) {
        String catName = categoriesMap.getOrDefault(ev.getCategoryId(), "Category #" + ev.getCategoryId());
        eventModel.addRow(new Object[]{
                ev.getEventId(), ev.getEventName(), ev.getEventDate(),
                ev.getVenue(), ev.getCapacity(), ev.getStatus(),
                catName, ev.getOrganizerId()
        });
    }

    private EventDTO getSelectedEvent() {
        int row = eventTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an event from the table.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int eventId = (int) eventModel.getValueAt(row, 0);
        for (EventDTO ev : cachedEvents) {
            if (ev.getEventId() == eventId) {
                return ev;
            }
        }
        return null;
    }

    private void handleViewSelected() {
        EventDTO selected = getSelectedEvent();
        if (selected == null) {
            return;
        }
        String catName = categoriesMap.getOrDefault(selected.getCategoryId(), String.valueOf(selected.getCategoryId()));
        String details = String.format(
                "Event ID: %d%nName: %s%nDescription: %s%nDate: %s%nVenue: %s%nCapacity: %d%nStatus: %s%nCategory: %s%nOrganiser ID: %d",
                selected.getEventId(),
                selected.getEventName(),
                selected.getDescription(),
                selected.getEventDate(),
                selected.getVenue(),
                selected.getCapacity(),
                selected.getStatus(),
                catName,
                selected.getOrganizerId()
        );
        JOptionPane.showMessageDialog(this, details, "Event Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleUpdateSelected() {
        EventDTO selected = getSelectedEvent();
        if (selected == null) {
            return;
        }
        if (!AccessControl.canManageEvent(selected.getOrganizerId())) {
            JOptionPane.showMessageDialog(this,
                    "Access denied: you can only update your own events.",
                    "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        openEventDialog(selected);
    }

    private void handleDeleteSelected() {
        EventDTO selected = getSelectedEvent();
        if (selected == null) {
            return;
        }
        if (!AccessControl.canManageEvent(selected.getOrganizerId())) {
            JOptionPane.showMessageDialog(this,
                    "Access denied: you can only delete your own events.",
                    "Access Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete event \"" + selected.getEventName() + "\"?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return eventService.deleteEvent(selected.getEventId());
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(EventManagementPanel.this,
                                "Event deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        refresh();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(EventManagementPanel.this,
                            cause.getMessage(), "Delete Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void openEventDialog(EventDTO existing) {
        boolean isNew = existing == null;
        Theme.RoundedTextField nameField = new Theme.RoundedTextField(20);
        Theme.RoundedTextField descField = new Theme.RoundedTextField(20);
        Theme.RoundedTextField dateField = new Theme.RoundedTextField(20);
        Theme.RoundedTextField venueField = new Theme.RoundedTextField(20);
        Theme.RoundedTextField capacityField = new Theme.RoundedTextField(10);
        Theme.RoundedTextField organiserField = new Theme.RoundedTextField(10);

        JComboBox<CategoryItem> categoryBox = new JComboBox<>();
        for (Map.Entry<Integer, String> entry : categoriesMap.entrySet()) {
            categoryBox.addItem(new CategoryItem(entry.getKey(), entry.getValue()));
        }
        if (categoryBox.getItemCount() == 0) {
            categoryBox.addItem(new CategoryItem(1, "Default (1)"));
        }

        JComboBox<String> statusBox = new JComboBox<>(EventService.VALID_STATUSES.toArray(new String[0]));

        if (isNew) {
            dateField.setText(LocalDate.now().plusDays(7).toString());
            organiserField.setText(String.valueOf(Session.getUserId()));
            organiserField.setEnabled(AccessControl.isAdmin());
        } else {
            nameField.setText(existing.getEventName());
            descField.setText(existing.getDescription());
            dateField.setText(existing.getEventDate().toString());
            venueField.setText(existing.getVenue());
            capacityField.setText(String.valueOf(existing.getCapacity()));
            organiserField.setText(String.valueOf(existing.getOrganizerId()));
            organiserField.setEnabled(AccessControl.isAdmin());
            statusBox.setSelectedItem(existing.getStatus());
            for (int i = 0; i < categoryBox.getItemCount(); i++) {
                if (categoryBox.getItemAt(i).id == existing.getCategoryId()) {
                    categoryBox.setSelectedIndex(i);
                    break;
                }
            }
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Event Name:"));
        form.add(nameField);
        form.add(new JLabel("Description:"));
        form.add(descField);
        form.add(new JLabel("Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel("Venue:"));
        form.add(venueField);
        form.add(new JLabel("Capacity:"));
        form.add(capacityField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);
        form.add(new JLabel("Organiser ID:"));
        form.add(organiserField);
        form.add(new JLabel("Status:"));
        form.add(statusBox);

        int res = JOptionPane.showConfirmDialog(this, form,
                isNew ? "Create Event" : "Update Event",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            int capacity = Integer.parseInt(capacityField.getText().trim());
            int organiserId = Integer.parseInt(organiserField.getText().trim());
            CategoryItem selectedCat = (CategoryItem) categoryBox.getSelectedItem();
            int categoryId = selectedCat != null ? selectedCat.id : 1;
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            String status = String.valueOf(statusBox.getSelectedItem());

            EventDTO dto = new EventDTO(
                    isNew ? 0 : existing.getEventId(),
                    organiserId,
                    categoryId,
                    nameField.getText().trim(),
                    descField.getText().trim(),
                    date,
                    venueField.getText().trim(),
                    capacity,
                    status
            );

            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return isNew ? eventService.createEvent(dto) : eventService.updateEvent(dto);
                }

                @Override
                protected void done() {
                    try {
                        if (get()) {
                            JOptionPane.showMessageDialog(EventManagementPanel.this,
                                    isNew ? "Event created successfully." : "Event updated successfully.",
                                    "Success", JOptionPane.INFORMATION_MESSAGE);
                            refresh();
                        }
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        JOptionPane.showMessageDialog(EventManagementPanel.this,
                                cause.getMessage(), "Event Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Invalid input format. Check numbers and date (YYYY-MM-DD).",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private record EventLoadResult(Map<Integer, String> categories, List<EventDTO> events) {
    }

    private static class CategoryItem {
        final int id;
        final String name;

        CategoryItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name + " (ID: " + id + ")";
        }
    }
}
