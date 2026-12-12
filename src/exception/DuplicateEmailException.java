package exception;

/** Thrown when an email address is already registered to another user. */
public class DuplicateEmailException extends ValidationException {

    private static final long serialVersionUID = 1L;

    public DuplicateEmailException(String message) {
        super(message);
    }

    public DuplicateEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}

