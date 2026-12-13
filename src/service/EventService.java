package service;

import dao.EventDAO;
import dao.RegistrationDAO;
import dao.UserDAO;
import dto.EventDTO;
import exception.DatabaseException;
import exception.EmsException;
import exception.EventCapacityException;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import exception.ValidationException;
import model.Event;
import validation.EventValidator;
import validation.Validator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Service class handling business logic, data validation, and coordinating
 * operations between the Console layer (via EventDTO) and the DAO layer (via Event model).
 * Belongs to Module 2 (Event Management).
 * All failures are reported as {@link EmsException}s with user-friendly messages.
 */
public class EventService {

    private final EventDAO eventDAO;
    private final RegistrationDAO registrationDAO;
    private final EventValidator validator;

    // Allowed event statuses across the system
    public static final List<String> VALID_STATUSES = Validator.EVENT_STATUSES;

    /**
     * Default constructor initializing with standard DAO instances.
     */
    public EventService() {
        this(new EventDAO(), new UserDAO(), new RegistrationDAO());
    }

    /**
     * Allows a custom EventDAO (useful for testing); other DAOs use the default implementation.
     */
    public EventService(EventDAO eventDAO) {
        this(eventDAO, new UserDAO(), new RegistrationDAO());
    }

    public EventService(EventDAO eventDAO, UserDAO userDAO, RegistrationDAO registrationDAO) {
        this.eventDAO = eventDAO;
        this.registrationDAO = registrationDAO;
        this.validator = new EventValidator(eventDAO, userDAO);
    }

    /**
     * Validates and creates a new event.
     *
     * @throws ValidationException       if a field is invalid (name, date, capacity, ...)
     * @throws ResourceNotFoundException if the category or organiser is invalid
     */
    public boolean createEvent(EventDTO eventDTO) throws EmsException {
        EventValidator.validateFields(eventDTO, true);
        validator.requireCategoryExists(eventDTO.getCategoryId());
        validator.requireValidOrganiser(eventDTO.getOrganizerId());

        try {
            return eventDAO.createEvent(toModel(eventDTO));
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Creating event");
        }
    }

    /**
     * Retrieves all events in the system.
     */
    public List<EventDTO> viewAllEvents() throws EmsException {
        try {
            List<Event> events = eventDAO.getAllEvents();
            List<EventDTO> dtoList = new ArrayList<>();
            if (events != null) {
                for (Event event : events) {
                    dtoList.add(toDTO(event));
                }
            }
            return dtoList;
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing events");
        }
    }

    /**
     * Retrieves all events sorted using the given comparator (or natural date order if null).
     */
    public List<EventDTO> viewAllEventsSorted(Comparator<EventDTO> comparator) throws EmsException {
        return util.EventComparators.sorted(viewAllEvents(), comparator);
    }

    /**
     * Finds an event by its unique ID.
     *
     * @throws ValidationException       if the ID is invalid
     * @throws ResourceNotFoundException if the event does not exist
     */
    public EventDTO getEventById(int eventId) throws EmsException {
        return toDTO(validator.requireEventExists(eventId));
    }

    /**
     * Validates and updates an existing event's details.
     */
    public boolean updateEvent(EventDTO eventDTO) throws EmsException {
        if (eventDTO == null) {
            throw new ValidationException("Event details cannot be empty.");
        }
        Event existing = validator.requireEventExists(eventDTO.getEventId());

        // Past dates remain allowed for existing events, but not when moving an active event into the past.
        EventValidator.validateFields(eventDTO, false);
        boolean dateChanged = !eventDTO.getEventDate().equals(existing.getEventDate());
        boolean inactive = "COMPLETED".equals(eventDTO.getStatus()) || "CANCELLED".equals(eventDTO.getStatus());
        if (dateChanged && !inactive && eventDTO.getEventDate().isBefore(LocalDate.now())) {
            throw new ValidationException("Event date cannot be in the past.");
        }

        if (eventDTO.getCategoryId() != existing.getCategoryId()) {
            validator.requireCategoryExists(eventDTO.getCategoryId());
        }
        if (eventDTO.getOrganizerId() != existing.getOrganizerId()) {
            validator.requireValidOrganiser(eventDTO.getOrganizerId());
        }

        try {
            if (eventDTO.getCapacity() < existing.getCapacity()) {
                int active = registrationDAO.countActiveRegistrations(eventDTO.getEventId());
                if (eventDTO.getCapacity() < active) {
                    throw new EventCapacityException("Event capacity cannot be lower than the number of current "
                            + "registrations (" + active + ").");
                }
            }
            if (!eventDAO.updateEvent(toModel(eventDTO))) {
                throw new ResourceNotFoundException("Event ID does not exist.");
            }
            return true;
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Updating event " + eventDTO.getEventId());
        }
    }

    /**
     * Deletes an event by its ID. If registrations reference the event, deletion is blocked
     * by the database foreign key and reported with a clear message.
     *
     * @return true if deleted
     * @throws ResourceNotFoundException if the event does not exist
     */
    public boolean deleteEvent(int eventId) throws EmsException {
        EventValidator.validateEventId(eventId);

        try {
            if (!eventDAO.deleteEvent(eventId)) {
                throw new ResourceNotFoundException("Event ID does not exist.");
            }
            return true;
        } catch (SQLException e) {
            if (SqlExceptionTranslator.isForeignKeyChildExists(e)) {
                exception.ErrorLogger.log("Blocked delete of event " + eventId, e);
                throw new DatabaseException("Cannot delete event (ID: " + eventId + ") because participant "
                        + "registrations exist for this event. Cancel or remove the registrations first.", e);
            }
            throw SqlExceptionTranslator.translate(e, "Deleting event " + eventId);
        }
    }

    /**
     * Retrieves all available event categories.
     */
    public Map<Integer, String> getAllCategories() throws EmsException {
        try {
            return eventDAO.getAllCategories();
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing categories");
        }
    }

    /** Throws if the category does not exist (used by the console to re-prompt immediately). */
    public void checkCategory(int categoryId) throws EmsException {
        validator.requireCategoryExists(categoryId);
    }

    /** Throws unless the user exists and has the ORGANISER role. */
    public void checkOrganiser(int organiserId) throws EmsException {
        validator.requireValidOrganiser(organiserId);
    }

    /**
     * Validates an EventDTO against the field-level business rules (no database access).
     */
    public void validateEvent(EventDTO event, boolean isNewEvent) throws ValidationException {
        EventValidator.validateFields(event, isNewEvent);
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
