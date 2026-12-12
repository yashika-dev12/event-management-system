package exception;

import java.sql.SQLException;

/**
 * Central place for turning any Throwable into a message that is safe to show
 * to the user. Unexpected errors are logged with their full stack trace.
 */
public final class ErrorHandler {

    public static final String UNEXPECTED_MESSAGE = "An unexpected error occurred. Please try again.";

    private ErrorHandler() {
    }

    public static String userMessage(Throwable t) {
        if (t instanceof EmsException) {
            return t.getMessage();
        }
        if (t instanceof SQLException) {
            return SqlExceptionTranslator.translate((SQLException) t, "Unhandled SQLException").getMessage();
        }
        if (t instanceof IllegalArgumentException && t.getMessage() != null) {
            return t.getMessage(); // legacy ValidationUtil checks
        }
        ErrorLogger.log("Unexpected error", t);
        return UNEXPECTED_MESSAGE;
    }

    /** Prints the user-facing message in the application's standard format. */
    public static void print(Throwable t) {
        System.out.println(">> Error: " + userMessage(t));
    }
}
