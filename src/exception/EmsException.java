package exception;

/**
 * Base class for all application-specific (checked) exceptions.
 * The message is always safe to show to the end user; technical details
 * are kept in the cause and written to the error log.
 */
public class EmsException extends Exception {

    private static final long serialVersionUID = 1L;

    public EmsException(String message) {
        super(message);
    }

    public EmsException(String message, Throwable cause) {
        super(message, cause);
    }
}
