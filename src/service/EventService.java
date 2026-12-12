package service;

import dao.EventDAO;
import dto.EventDTO;
import model.Event;
import util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Service class handling business logic, data validation, and coordinating
 * operations between the Console layer (via EventDTO) and the DAO layer (via Event model).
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
     * @param eventDTO The EventDTO containing event details
     * @return true if created successfully
     * @throws IllegalArgumentException If business validation fails
     * @throws SQLException             If a database operation fails
     */
    public boolean createEvent(EventDTO eventDTO) throws SQLException {
        if (eventDTO == null) {
            throw new IllegalArgumentException("Event details cannot be null.");
        }

        // Validate business rules for a new event
        validateEvent(eventDTO, true);

        return eventDAO.createEvent(toModel(eventDTO));
    }

    /**
     * Retrieves all events in the system.
     *
     * @return List of all events as EventDTOs
     * @throws SQLException If database retrieval fails
     */
    public List<EventDTO> viewAllEvents() throws SQLException {
        List<Event> events = eventDAO.getAllEvents();
        List<EventDTO> dtoList = new ArrayList<>();
        if (events != null) {
            for (Event event : events) {
                dtoList.add(toDTO(event));
            }
        }
        return dtoList;
    }

    /**
     * Finds an event by its unique ID.
     *
     * @param eventId The ID of the event to retrieve
     * @return The EventDTO if found, or null otherwise
     * @throws IllegalArgumentException If eventId is invalid
     * @throws SQLException             If database retrieval fails
     */
    public EventDTO getEventById(int eventId) throws SQLException {
        ValidationUtil.requirePositive(eventId, "Event ID");
        return toDTO(eventDAO.getEventById(eventId));
    }

    /**
     * Validates and updates an existing event's details.
     *
     * @param eventDTO The EventDTO object with updated values
     * @return true if updated successfully
     * @throws IllegalArgumentException If business validation fails
     * @throws SQLException             If a database operation fails
     */
    public boolean updateEvent(EventDTO eventDTO) throws SQLException {
        if (eventDTO == null) {
            throw new IllegalArgumentException("Event details cannot be null.");
        }
        ValidationUtil.requirePositive(eventDTO.getEventId(), "Event ID");

        // Validate event fields (for update, past date might be allowed if status is COMPLETED)
        validateEvent(eventDTO, false);

        return eventDAO.updateEvent(toModel(eventDTO));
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
        ValidationUtil.requirePositive(eventId, "Event ID");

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
     * Validates an EventDTO object against all system business rules.
     *
     * @param event      The event DTO to validate
     * @param isNewEvent true if validating for initial creation, false if updating
     * @throws IllegalArgumentException If any validation rule is violated
     */
    public void validateEvent(EventDTO event, boolean isNewEvent) {
        ValidationUtil.requireNonBlank(event.getEventName(), "Event name");
        ValidationUtil.requireNonBlank(event.getDescription(), "Description");

        if (event.getEventDate() == null) {
            throw new IllegalArgumentException("Event date cannot be null.");
        }

        // For new events, the date should not be in the past
        if (isNewEvent && event.getEventDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Event date cannot be in the past for a newly created event.");
        }

        ValidationUtil.requireNonBlank(event.getVenue(), "Venue");
        ValidationUtil.requirePositive(event.getCapacity(), "Capacity");
        ValidationUtil.requirePositive(event.getOrganizerId(), "Organizer ID");
        ValidationUtil.requirePositive(event.getCategoryId(), "Category ID");
        ValidationUtil.requireNonBlank(event.getStatus(), "Event status");

        String normalizedStatus = event.getStatus().trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid status '" + event.getStatus() +
                    "'. Allowed values are: " + String.join(", ", VALID_STATUSES));
        }
        event.setStatus(normalizedStatus);
    }

    private Event toModel(EventDTO dto) {
        return new Event(
                dto.getEventId(),
                dto.getOrganizerId(),
                dto.getCategoryId(),
                dto.getEventName(),
                dto.getDescription(),
                dto.getEventDate(),
                dto.getVenue(),
                dto.getCapacity(),
                dto.getStatus()
        );
    }

    private EventDTO toDTO(Event event) {
        if (event == null) {
            return null;
        }
        return new EventDTO(
                event.getEventId(),
                event.getOrganizerId(),
                event.getCategoryId(),
                event.getEventName(),
                event.getDescription(),
                event.getEventDate(),
                event.getVenue(),
                event.getCapacity(),
                event.getStatus()
        );
    }
}
