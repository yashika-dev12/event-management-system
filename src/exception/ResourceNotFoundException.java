package exception;

/** Thrown when a referenced record (user, event, registration, category) does not exist. */
public class ResourceNotFoundException extends EmsException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
