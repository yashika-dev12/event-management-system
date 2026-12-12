package validation;

import dao.EventDAO;
import dao.UserDAO;
import dto.EventDTO;
import exception.EmsException;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import exception.ValidationException;
import model.Event;
import model.User;

import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Validation rules for Module 2 (Event Management).
 */
public class EventValidator {

    public static final int NAME_MAX = 150;
    public static final int DESCRIPTION_MIN = 5;
    public static final int DESCRIPTION_MAX = 1000;
    public static final int VENUE_MAX = 150;

    private final EventDAO eventDAO;
    private final UserDAO userDAO;

    public EventValidator(EventDAO eventDAO, UserDAO userDAO) {
        this.eventDAO = eventDAO;
        this.userDAO = userDAO;
    }

    // ------------------------------------------------------------ field checks

    public static String validateName(String name) throws ValidationException {
        String trimmed = Validator.requireNonBlank(name, "Event name");
        Validator.requireMaxLength(trimmed, NAME_MAX, "Event name");
        return trimmed;
    }

    public static String validateDescription(String description) throws ValidationException {
        String trimmed = Validator.requireNonBlank(description, "Event description");
        Validator.requireLengthBetween(trimmed, DESCRIPTION_MIN, DESCRIPTION_MAX, "Event description");
        return trimmed;
    }

    public static String validateVenue(String venue) throws ValidationException {
        String trimmed = Validator.requireNonBlank(venue, "Venue");
        Validator.requireMaxLength(trimmed, VENUE_MAX, "Venue");
        return trimmed;
    }

    public static int validateCapacity(int capacity) throws ValidationException {
        return Validator.requirePositive(capacity, "Event capacity must be greater than zero.");
    }

    /** A new event may not be scheduled in the past. */
    public static LocalDate validateNewEventDate(LocalDate date) throws ValidationException {
        Validator.requireNonNull(date, "Event date cannot be empty.");
        Validator.requireNotInPast(date, "Event date cannot be in the past.");
        return date;
    }

    public static String validateStatus(String status) throws ValidationException {
        return Validator.requireOneOf(status, Validator.EVENT_STATUSES,
                "Invalid event status. Allowed values: " + String.join(", ", Validator.EVENT_STATUSES) + ".");
    }

    public static int validateEventId(int eventId) throws ValidationException {
        return Validator.requireValidId(eventId, "event");
    }

    /**
     * Validates every field of the DTO and normalises text/status in place.
     *
     * @param isNewEvent true for creation (date must not be in the past)
     */
    public static void validateFields(EventDTO event, boolean isNewEvent) throws ValidationException {
        Validator.requireNonNull(event, "Event details cannot be empty.");
        event.setEventName(validateName(event.getEventName()));
        event.setDescription(validateDescription(event.getDescription()));
        event.setVenue(validateVenue(event.getVenue()));
        validateCapacity(event.getCapacity());
        if (isNewEvent) {
            validateNewEventDate(event.getEventDate());
        } else {
            Validator.requireNonNull(event.getEventDate(), "Event date cannot be empty.");
        }
        Validator.requireValidId(event.getCategoryId(), "category");
        Validator.requireValidId(event.getOrganizerId(), "organiser");
        event.setStatus(validateStatus(event.getStatus()));
    }

    // ------------------------------------------------------------ database checks

    public void requireCategoryExists(int categoryId) throws EmsException {
        Validator.requireValidId(categoryId, "category");
        try {
            if (!eventDAO.categoryExists(categoryId)) {
                throw new ResourceNotFoundException("Category ID does not exist.");
            }
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Checking category " + categoryId);
        }
    }

    /** The organiser must exist and have the ORGANISER role. */
    public void requireValidOrganiser(int organiserId) throws EmsException {
        Validator.requirePositive(organiserId, "Organiser ID does not exist or is not an organiser.");
        try {
            User user = userDAO.viewUser(organiserId);
            if (user == null || user.getRole() == null || !"ORGANISER".equalsIgnoreCase(user.getRole().trim())) {
                throw new ResourceNotFoundException("Organiser ID does not exist or is not an organiser.");
            }
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Checking organiser " + organiserId);
        }
    }

    /** Returns the stored event or throws ResourceNotFoundException. */
    public Event requireEventExists(int eventId) throws EmsException {
        validateEventId(eventId);
        try {
            Event event = eventDAO.getEventById(eventId);
            if (event == null) {
                throw new ResourceNotFoundException("Event ID does not exist.");
            }
            return event;
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Looking up event " + eventId);
        }
    }
}
