package validation;

import exception.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import util.DateUtil;

/**
 * Reusable, stateless input checks shared by all module validators.
 * Every method throws {@link ValidationException} with a user-friendly message.
 */
public final class Validator {

    public static final List<String> ROLES =
            Collections.unmodifiableList(Arrays.asList("ADMIN", "ORGANISER", "PARTICIPANT"));
    public static final List<String> EVENT_STATUSES =
            Collections.unmodifiableList(Arrays.asList("UPCOMING", "ONGOING", "COMPLETED", "CANCELLED"));
    public static final List<String> REGISTRATION_STATUSES =
            Collections.unmodifiableList(Arrays.asList("REGISTERED", "CANCELLED"));
    public static final List<String> ATTENDANCE_STATUSES =
            Collections.unmodifiableList(Arrays.asList("PRESENT", "ABSENT"));

    private static final String LABEL = "[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?";
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@" + LABEL + "(\\." + LABEL + ")*\\.[A-Za-z]{2,}$");

    private Validator() {
    }

    // ---------------------------------------------------------------- null / empty

    public static boolean isNullOrBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Message format: "&lt;Field&gt; cannot be empty." */
    public static String requireNonBlank(String value, String fieldName) throws ValidationException {
        if (isNullOrBlank(value)) {
            throw new ValidationException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    public static <T> T requireNonNull(T value, String message) throws ValidationException {
        if (value == null) {
            throw new ValidationException(message);
        }
        return value;
    }

    // ---------------------------------------------------------------- length

    public static void requireMaxLength(String value, int max, String fieldName) throws ValidationException {
        if (value != null && value.trim().length() > max) {
            throw new ValidationException(fieldName + " cannot be longer than " + max + " characters.");
        }
    }

    public static void requireLengthBetween(String value, int min, int max, String fieldName)
            throws ValidationException {
        int length = value == null ? 0 : value.trim().length();
        if (length < min || length > max) {
            throw new ValidationException(fieldName + " must be between " + min + " and " + max + " characters.");
        }
    }

    // ---------------------------------------------------------------- email

    public static boolean isValidEmail(String email) {
        if (isNullOrBlank(email)) {
            return false;
        }
        String e = email.trim();
        return !e.contains("..") && EMAIL_PATTERN.matcher(e).matches();
    }

    public static String requireValidEmail(String email) throws ValidationException {
        if (!isValidEmail(email)) {
            throw new ValidationException("Invalid email address. Please enter a valid email.");
        }
        return email.trim();
    }

    // ---------------------------------------------------------------- numbers / ids

    /** @param message the exact message to show when value is not positive */
    public static int requirePositive(int value, String message) throws ValidationException {
        if (value <= 0) {
            throw new ValidationException(message);
        }
        return value;
    }

    /** Message format: "Invalid &lt;label&gt; ID." (e.g. "Invalid user ID.") */
    public static int requireValidId(int id, String label) throws ValidationException {
        return requirePositive(id, "Invalid " + label + " ID.");
    }

    /** Parses text to a positive int; handles NumberFormatException. */
    public static int parsePositiveInt(String raw, String message) throws ValidationException {
        if (raw == null) {
            throw new ValidationException(message);
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new ValidationException(message);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException(message, e);
        }
    }

    /** Parses a numeric ID typed by the user. */
    public static int parseId(String raw, String label) throws ValidationException {
        return parsePositiveInt(raw, "Invalid " + label + " ID.");
    }

    // ---------------------------------------------------------------- dates

    /** Parses a DD-MM-YYYY date, rejecting impossible dates such as 31-02-2026. */
    public static LocalDate parseDate(String raw) throws ValidationException {
        if (isNullOrBlank(raw)) {
            throw new ValidationException("Event date cannot be empty.");
        }
        try {
            return LocalDate.parse(raw.trim(), DateUtil.STRICT_INPUT_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Invalid date. Please enter a valid date in DD-MM-YYYY format (e.g., 25-12-2026).", e);
        }
    }

    public static void requireNotInPast(LocalDate date, String message) throws ValidationException {
        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException(message);
        }
    }

    // ---------------------------------------------------------------- allowed values

    /**
     * Checks a value against an allowed list (case-insensitive).
     *
     * @return the normalised (trimmed, upper-case) value
     */
    public static String requireOneOf(String value, List<String> allowed, String message)
            throws ValidationException {
        if (isNullOrBlank(value)) {
            throw new ValidationException(message);
        }
        String normalised = value.trim().toUpperCase();
        if (!allowed.contains(normalised)) {
            throw new ValidationException(message);
        }
        return normalised;
    }

    public static String requireValidRole(String role) throws ValidationException {
        return requireOneOf(role, ROLES, "Invalid role. Allowed roles: " + String.join(", ", ROLES) + ".");
    }
}
