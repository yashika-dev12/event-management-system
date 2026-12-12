package exception;

/** Thrown when a participant is already registered for an event. */
public class DuplicateRegistrationException extends ValidationException {

    private static final long serialVersionUID = 1L;

    public DuplicateRegistrationException(String message) {
        super(message);
    }

    public DuplicateRegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}

