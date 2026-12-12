package validation;

import dao.UserDAO;
import exception.DuplicateEmailException;
import exception.EmsException;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import exception.ValidationException;
import model.User;

import java.sql.SQLException;

/**
 * Validation rules for Module 1 (User Management).
 * Field checks are static; checks that need the database use the injected UserDAO.
 */
public class UserValidator {

    public static final int NAME_MAX = 100;
    public static final int EMAIL_MAX = 100;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 100;

    private final UserDAO userDAO;

    public UserValidator(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    // ------------------------------------------------------------ field checks

    public static String validateName(String name) throws ValidationException {
        String trimmed = Validator.requireNonBlank(name, "Name");
        boolean hasLetter = false;
        for (char c : trimmed.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
                break;
            }
        }
        if (!hasLetter) {
            throw new ValidationException("Name cannot contain only numbers. Please enter a valid name.");
        }
        Validator.requireMaxLength(trimmed, NAME_MAX, "Name");
        return trimmed;
    }

    public static String validateEmailFormat(String email) throws ValidationException {
        Validator.requireNonBlank(email, "Email");
        Validator.requireMaxLength(email, EMAIL_MAX, "Email");
        return Validator.requireValidEmail(email);
    }

    /** Minimum security: 8+ characters with at least one letter and one digit. */
    public static void validatePassword(String password) throws ValidationException {
        Validator.requireNonBlank(password, "Password");
        boolean letter = false;
        boolean digit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                letter = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            }
        }
        if (password.length() < PASSWORD_MIN || !letter || !digit) {
            throw new ValidationException("Password must be at least " + PASSWORD_MIN
                    + " characters long and contain at least one letter and one number.");
        }
        if (password.length() > PASSWORD_MAX) {
            throw new ValidationException("Password cannot be longer than " + PASSWORD_MAX + " characters.");
        }
    }

    public static String validateRole(String role) throws ValidationException {
        return Validator.requireValidRole(role);
    }

    public static int validateUserId(int userId) throws ValidationException {
        return Validator.requireValidId(userId, "user");
    }

    // ------------------------------------------------------------ database checks

    /** Throws DuplicateEmailException if another user already owns this email. */
    public void requireUniqueEmail(String email, int excludeUserId) throws EmsException {
        try {
            if (userDAO.emailExists(email, excludeUserId)) {
                throw new DuplicateEmailException("This email is already registered.");
            }
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Checking email uniqueness");
        }
    }

    /** Returns the user, or throws ResourceNotFoundException. */
    public User requireUserExists(int userId) throws EmsException {
        validateUserId(userId);
        try {
            User user = userDAO.viewUser(userId);
            if (user == null) {
                throw new ResourceNotFoundException("User ID does not exist.");
            }
            return user;
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Looking up user " + userId);
        }
    }
}
