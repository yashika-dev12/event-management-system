package validation;

import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Attendance;
import model.Registration;

/**
 * Validation rules for Module 4 (Attendance). Pure checks, no database access.
 */
public final class AttendanceValidator {

    public static final String PRESENT = "PRESENT";
    public static final String ABSENT = "ABSENT";

    private AttendanceValidator() {
    }

    /** Only PRESENT or ABSENT are accepted (case-insensitive). Returns the normalised value. */
    public static String validateStatus(String status) throws ValidationException {
        return Validator.requireOneOf(status, Validator.ATTENDANCE_STATUSES,
                "Invalid attendance status. Allowed values: PRESENT, ABSENT.");
    }

    /** Console shorthand: P / A are accepted in addition to the full words. */
    public static String validateStatusWithShorthand(String input) throws ValidationException {
        if (input != null) {
            String t = input.trim();
            if (t.equalsIgnoreCase("P")) {
                return PRESENT;
            }
            if (t.equalsIgnoreCase("A")) {
                return ABSENT;
            }
        }
        return validateStatus(input);
    }

    /** The registration must exist and must not be cancelled. */
    public static void validateRegistrationCanReceiveAttendance(Registration registration)
            throws ResourceNotFoundException, ValidationException {
        if (registration == null) {
            throw new ResourceNotFoundException("Registration not found. Please enter a valid registration ID.");
        }
        if (RegistrationValidator.CANCELLED.equals(registration.getStatus())) {
            throw new ValidationException("This registration has been cancelled.");
        }
    }

    /** Re-marking with the identical status is rejected; changing the status is an allowed update. */
    public static void validateNotDuplicate(Attendance existing, String newStatus) throws ValidationException {
        if (existing != null && newStatus.equals(existing.getStatus())) {
            throw new ValidationException("Attendance is already marked as " + newStatus + " for this registration.");
        }
    }
}
