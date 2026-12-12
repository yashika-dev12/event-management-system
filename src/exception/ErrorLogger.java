package exception;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Writes technical error details (stack traces, SQL state and error codes) to
 * logs/ems-errors.log so developers can debug problems while users only see
 * friendly messages.
 */
public final class ErrorLogger {

    private static final Path LOG_FILE = Paths.get("logs", "ems-errors.log");

    private ErrorLogger() {
    }

    public static synchronized void log(String context, Throwable error) {
        try {
            Path parent = LOG_FILE.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(LOG_FILE, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND))) {
                out.println(LocalDateTime.now() + " [" + context + "]");
                for (Throwable t = error; t != null; t = t.getCause()) {
                    if (t instanceof SQLException) {
                        SQLException sql = (SQLException) t;
                        out.println("SQLState=" + sql.getSQLState() + " ErrorCode=" + sql.getErrorCode());
                    }
                }
                if (error != null) {
                    error.printStackTrace(out);
                }
                out.println();
            }
        } catch (IOException | RuntimeException e) {
            // Logging must never break the application, but we do tell the developer.
            System.err.println("[WARN] Could not write to error log: " + e.getClass().getSimpleName());
        }
    }
}
