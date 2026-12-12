package dao;

import database.DBConnection;
import model.Event;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object (DAO) for Event entity.
 * Belongs to Module 2 (Event Management).
 *
 * Handles all JDBC communication with the MySQL database for the Events and Categories tables.
 * Uses PreparedStatement for secure execution and try-with-resources for automatic resource cleanup.
 */
public class EventDAO {

    /**
     * Inserts a new event record into the Events table.
     *
     * @param event The Event object containing event details
     * @return true if insertion was successful, false otherwise
     * @throws SQLException If a database access error or constraint violation occurs
     */
    public boolean createEvent(Event event) throws SQLException {
        String sql = "INSERT INTO Events (organizer_id, category_id, event_name, description, " +
                     "event_date, venue, capacity, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, event.getOrganizerId());
            stmt.setInt(2, event.getCategoryId());
            stmt.setString(3, event.getEventName());
            stmt.setString(4, event.getDescription());
            stmt.setDate(5, Date.valueOf(event.getEventDate()));
            stmt.setString(6, event.getVenue());
            stmt.setInt(7, event.getCapacity());
            stmt.setString(8, event.getStatus());

            int rowsInserted = stmt.executeUpdate();
            return rowsInserted > 0;
        }
    }

    /**
     * Retrieves all events from the Events table.
     *
     * @return List of Event objects; empty list if no events are found
     * @throws SQLException If a database access error occurs
     */
    public List<Event> getAllEvents() throws SQLException {
        List<Event> eventList = new ArrayList<>();
        String sql = "SELECT event_id, organizer_id, category_id, event_name, description, " +
                     "event_date, venue, capacity, status FROM Events ORDER BY event_date ASC, event_id ASC";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Event event = extractEventFromResultSet(rs);
                eventList.add(event);
            }
        }
        return eventList;
    }

    /**
     * Retrieves a single event by its unique primary key ID.
     *
     * @param eventId The unique ID of the event
     * @return The Event object if found, or null if no record matches
     * @throws SQLException If a database access error occurs
     */
    public Event getEventById(int eventId) throws SQLException {
        String sql = "SELECT event_id, organizer_id, category_id, event_name, description, " +
                     "event_date, venue, capacity, status FROM Events WHERE event_id = ?";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, eventId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return extractEventFromResultSet(rs);
                }
            }
        }
        return null;
    }

    /**
     * Updates an existing event's details in the Events table.
     *
     * @param event The Event object with updated values
     * @return true if the record was successfully updated, false otherwise
     * @throws SQLException If a database access error or constraint violation occurs
     */
    public boolean updateEvent(Event event) throws SQLException {
        String sql = "UPDATE Events SET organizer_id = ?, category_id = ?, event_name = ?, " +
                     "description = ?, event_date = ?, venue = ?, capacity = ?, status = ? " +
                     "WHERE event_id = ?";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, event.getOrganizerId());
            stmt.setInt(2, event.getCategoryId());
            stmt.setString(3, event.getEventName());
            stmt.setString(4, event.getDescription());
            stmt.setDate(5, Date.valueOf(event.getEventDate()));
            stmt.setString(6, event.getVenue());
            stmt.setInt(7, event.getCapacity());
            stmt.setString(8, event.getStatus());
            stmt.setInt(9, event.getEventId());

            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;
        }
    }

    /**
     * Deletes an event record by its ID.
     *
     * @param eventId The unique ID of the event to delete
     * @return true if the event was deleted, false if no record matched
     * @throws SQLException If a database access error or foreign key violation occurs
     */
    public boolean deleteEvent(int eventId) throws SQLException {
        String sql = "DELETE FROM Events WHERE event_id = ?";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, eventId);
            int rowsDeleted = stmt.executeUpdate();
            return rowsDeleted > 0;
        }
    }

    /**
     * Retrieves all available categories from the Categories table.
     *
     * @return Map where Key is category_id and Value is category_name
     * @throws SQLException If a database access error occurs
     */
    public Map<Integer, String> getAllCategories() throws SQLException {
        Map<Integer, String> categories = new LinkedHashMap<>();
        String sql = "SELECT category_id, category_name FROM Categories ORDER BY category_id ASC";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("category_id");
                String name = rs.getString("category_name");
                categories.put(id, name);
            }
        }
        return categories;
    }

    /**
     * Checks whether a category with the given ID exists.
     *
     * @throws SQLException If a database access error occurs
     */
    public boolean categoryExists(int categoryId) throws SQLException {
        String sql = "SELECT 1 FROM Categories WHERE category_id = ?";

        try (Connection conn = DBConnection.getInstance().openConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Helper method to map a ResultSet row to an Event domain object.
     *
     * @param rs The active ResultSet positioned at the current row
     * @return Populated Event object
     * @throws SQLException If reading column data fails
     */
    private Event extractEventFromResultSet(ResultSet rs) throws SQLException {
        Event event = new Event();
        event.setEventId(rs.getInt("event_id"));
        event.setOrganizerId(rs.getInt("organizer_id"));
        event.setCategoryId(rs.getInt("category_id"));
        event.setEventName(rs.getString("event_name"));
        event.setDescription(rs.getString("description"));
        Date sqlDate = rs.getDate("event_date");
        if (sqlDate != null) {
            event.setEventDate(sqlDate.toLocalDate());
        }
        event.setVenue(rs.getString("venue"));
        event.setCapacity(rs.getInt("capacity"));
        event.setStatus(rs.getString("status"));
        return event;
    }
}
