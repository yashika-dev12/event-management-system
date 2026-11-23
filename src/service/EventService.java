package service;

import dao.EventDAO;
import model.Event;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Service class handling business logic, data validation, and coordinating
 * operations between the Console layer and the Data Access (DAO) layer.
 * Belongs to Module 2 (Event Management).
 */
public class EventService {

    private final EventDAO eventDAO;

    // Allowed event statuses across the system
    public static final List<String> VALID_STATUSES = Arrays.asList(
            "UPCOMING", "ONGOING", "COMPLETED", "CANCELLED"
    );

    /**
     * Default constructor initializing with a standard EventDAO instance.
     */
    public EventService() {
        this.eventDAO = new EventDAO();
    }

    /**
     * Parameterized constructor allowing dependency injection (useful for testing).
     *
     * @param eventDAO The EventDAO instance to use
     */
    public EventService(EventDAO eventDAO) {
        this.eventDAO = eventDAO;
    }

    /**
     * Validates and creates a new event.
     *
     * @param event The Event to be created
     * @return true if created successfully
     * @throws IllegalArgumentException If business validation fails
     * @throws SQLException             If a database operation fails
     */
    public boolean createEvent(Event event) throws SQLException {
        if (event == null) {
            throw new IllegalArgumentException("Event details cannot be null.");
        }

        // Validate business rules for a new event
        validateEvent(event, true);

        return eventDAO.createEvent(event);
    }

    /**
     * Retrieves all events in the system.
     *
     * @return List of all events
     * @throws SQLException If database retrieval fails
     */
    public List<Event> viewAllEvents() throws SQLException {
        return eventDAO.getAllEvents();
    }

    /**
     * Finds an event by its unique ID.
     *
     * @param eventId The ID of the event to retrieve
     * @return The Event object if found, or null otherwise
     * @throws IllegalArgumentException If eventId is invalid
     * @throws SQLException             If database retrieval fails
     */
    public Event getEventById(int eventId) throws SQLException {
        if (eventId <= 0) {
            throw new IllegalArgumentException("Event ID must be a positive number greater than 0.");
        }
        return eventDAO.getEventById(eventId);
    }

    /**
     * Validates and updates an existing event's details.
     *
     * @param event The Event object with updated values
     * @return true if updated successfully
     * @throws IllegalArgumentException If business validation fails
     * @throws SQLException             If a database operation fails
     */
    public boolean updateEvent(Event event) throws SQLException {
        if (event == null) {
            throw new IllegalArgumentException("Event details cannot be null.");
        }
        if (event.getEventId() <= 0) {
            throw new IllegalArgumentException("Event ID must be a positive number greater than 0.");
        }

        // Validate event fields (for update, past date might be allowed if status is COMPLETED)
        validateEvent(event, false);

        return eventDAO.updateEvent(event);
    }

    /**
     * Deletes an event by its ID.
     * Handles foreign-key constraint violations gracefully if active registrations reference this event.
     *
     * @param eventId The ID of the event to delete
     * @return true if deleted successfully, false if event not found
     * @throws IllegalArgumentException If eventId is invalid
     * @throws SQLException             If database deletion fails or is blocked by foreign key constraints
     */
    public boolean deleteEvent(int eventId) throws SQLException {
        if (eventId <= 0) {
            throw new IllegalArgumentException("Event ID must be a positive number greater than 0.");
        }

        try {
            return eventDAO.deleteEvent(eventId);
        } catch (SQLException e) {
            // MySQL error code 1451: ER_ROW_IS_REFERENCED_2 (Foreign key constraint fails)
            if (e.getErrorCode() == 1451 || (e.getMessage() != null && e.getMessage().toLowerCase().contains("foreign key"))) {
                throw new SQLException(
                        "Cannot delete event (ID: " + eventId + ") because participant registrations " +
                        "exist for this event. As per team rules, registrations must be managed or cancelled " +
                        "by Module 3 (Registration) before deleting this event.", e
                );
            }
            throw e;
        }
    }

    /**
     * Retrieves all available event categories.
     *
     * @return Map of category_id to category_name
     * @throws SQLException If database retrieval fails
     */
    public Map<Integer, String> getAllCategories() throws SQLException {
        return eventDAO.getAllCategories();
    }

    /**
     * Validates an Event object against all system business rules.
     *
     * @param event      The event to validate
     * @param isNewEvent true if validating for initial creation, false if updating
     * @throws IllegalArgumentException If any validation rule is violated
     */
    public void validateEvent(Event event, boolean isNewEvent) {
        if (event.getEventName() == null || event.getEventName().trim().isEmpty()) {
            throw new IllegalArgumentException("Event name cannot be empty.");
        }

        if (event.getDescription() == null || event.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }

        if (event.getEventDate() == null) {
            throw new IllegalArgumentException("Event date cannot be null.");
        }

        // For new events, the date should not be in the past
        if (isNewEvent && event.getEventDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Event date cannot be in the past for a newly created event.");
        }

        if (event.getVenue() == null || event.getVenue().trim().isEmpty()) {
            throw new IllegalArgumentException("Venue cannot be empty.");
        }

        if (event.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be a positive number greater than 0.");
        }

        if (event.getOrganizerId() <= 0) {
            throw new IllegalArgumentException("Organizer ID must be a positive number greater than 0.");
        }

        if (event.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Category ID must be a positive number greater than 0.");
        }

        if (event.getStatus() == null || event.getStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("Event status cannot be empty.");
        }

        String normalizedStatus = event.getStatus().trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid status '" + event.getStatus() +
                    "'. Allowed values are: " + String.join(", ", VALID_STATUSES));
        }
        event.setStatus(normalizedStatus);
    }
}
