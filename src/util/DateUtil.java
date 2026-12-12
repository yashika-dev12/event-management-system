package util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * Shared date formatting and parsing helpers for consistent DD-MM-YYYY handling.
 */
public final class DateUtil {

    public static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    public static final DateTimeFormatter STRICT_INPUT_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private DateUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Formats a LocalDate in dd-MM-yyyy format, returning "N/A" if null.
     */
    public static String formatDate(LocalDate date) {
        return (date != null) ? date.format(DISPLAY_FORMATTER) : "N/A";
    }
}
