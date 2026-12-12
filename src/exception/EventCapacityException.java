package exception;

/** Thrown when an event has reached (or would exceed) its maximum capacity. */
public class EventCapacityException extends ValidationException {

    private static final long serialVersionUID = 1L;

    public EventCapacityException(String message) {
        super(message);
    }

    public EventCapacityException(String message, Throwable cause) {
        super(message, cause);
    }
}

