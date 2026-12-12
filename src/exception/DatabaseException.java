package exception;

/** Thrown for database failures (connection problems, unexpected SQL errors). Carries the original SQLException as its cause. */
public class DatabaseException extends EmsException {

    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
