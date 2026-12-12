package util;

/**
 * Shared input and business validation helpers used across Console and Service layers.
 * Consolidates repeated blank-string, email, and positive-number checks.
 */
public final class ValidationUtil {

    private ValidationUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Checks whether a string is null or contains only whitespace.
     */
    public static boolean isNullOrBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * Checks email format (delegates to the shared validation.Validator).
     */
    public static boolean isValidEmail(String email) {
        return validation.Validator.isValidEmail(email);
    }

    /**
     * Ensures a string field is non-null and non-empty.
     *
     * @throws IllegalArgumentException if the value is null or blank
     */
    public static void requireNonBlank(String value, String fieldName) {
        if (isNullOrBlank(value)) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
    }

    /**
     * Ensures an integer field is strictly positive (> 0).
     *
     * @throws IllegalArgumentException if the value is <= 0
     */
    public static void requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be a positive number greater than 0.");
        }
    }
}
