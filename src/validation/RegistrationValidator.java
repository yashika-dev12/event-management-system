package validation;

import exception.DuplicateRegistrationException;
import exception.EventCapacityException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Registration;

import java.time.LocalDate;

/**
 * Validation rules for Module 3 (Registration). All checks here are pure
 * (no database access) so they can be applied inside a JDBC transaction.
 */
public final class RegistrationValidator {

    public static final String REGISTERED = "REGISTERED";
    public static final String CANCELLED = "CANCELLED";

    private RegistrationValidator() {
    }

    public static int validateRegistrationId(int registrationId) throws ValidationException {
        return Validator.requireValidId(registrationId, "registration");
    }

    public static String validateStatus(String status) throws ValidationException {
        return Validator.requireOneOf(status, Validator.REGISTRATION_STATUSES,
                "Invalid registration status. Allowed values: "
                        + String.join(", ", Validator.REGISTRATION_STATUSES) + ".");
    }

    /** Registration is closed for cancelled, completed and past events. Today's events stay open. */
    public static void validateEventIsOpen(String eventStatus, LocalDate eventDate) throws ValidationException {
        if ("CANCELLED".equals(eventStatus)) {
            throw new ValidationException("This event has been cancelled.");
        }
        if ("COMPLETED".equals(eventStatus) || eventDate.isBefore(LocalDate.now())) {
            throw new ValidationException("Registration is closed because this event is over.");
        }
    }

    /**
     * Decides whether a user may (re-)register.
     *
     * @param existing    the user's current registration for the event, or null
     * @param activeCount number of REGISTERED (non-cancelled) registrations for the event
     * @param capacity    maximum capacity of the event
     */
    public static void validateCanRegister(Registration existing, int activeCount, int capacity)
            throws DuplicateRegistrationException, EventCapacityException {
        if (existing != null && REGISTERED.equals(existing.getStatus())) {
            throw new DuplicateRegistrationException("You are already registered for this event.");
        }
        if (activeCount >= capacity) {
            throw new EventCapacityException("Event capacity has been reached.");
        }
    }

    /** A registration may only be cancelled once. */
    public static void validateCanCancel(Registration registration)
            throws ResourceNotFoundException, ValidationException {
        if (registration == null) {
            throw new ResourceNotFoundException("Registration not found. Please enter a valid registration ID.");
        }
        if (CANCELLED.equals(registration.getStatus())) {
            throw new ValidationException("This registration has already been cancelled.");
        }
    }
}
