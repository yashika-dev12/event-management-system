package service;

import dao.UserDAO;
import dto.UserDTO;
import exception.DuplicateEmailException;
import exception.EmsException;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import exception.ValidationException;
import model.User;
import security.PasswordHasher;
import validation.UserValidator;
import validation.Validator;

import java.sql.SQLException;

/**
 * Service layer for Module 1: User Management.
 * Uses UserDTO to communicate with the Console layer without exposing passwords.
 * All failures are reported as {@link EmsException}s with user-friendly messages.
 */
public class UserService {

    private final UserDAO userDAO;
    private final UserValidator validator;

    public UserService() {
        this(new UserDAO());
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
        this.validator = new UserValidator(userDAO);
    }

    /**
     * Validates and registers a new user.
     *
     * @return true when the user was saved
     * @throws ValidationException     if any field is invalid
     * @throws DuplicateEmailException if the email is already registered
     */
    public boolean registerUser(UserDTO userDTO, String password) throws EmsException {
        if (userDTO == null) {
            throw new ValidationException("User details cannot be empty.");
        }
        String name = UserValidator.validateName(userDTO.getName());
        String email = UserValidator.validateEmailFormat(userDTO.getEmail());
        UserValidator.validatePassword(password);
        String role = UserValidator.validateRole(userDTO.getRole());

        validator.requireUniqueEmail(email, 0);

        String hashedPassword = PasswordHasher.hash(password);

        try {
            return userDAO.registerUser(new User(userDTO.getUserId(), name, email, hashedPassword, role));
        } catch (SQLException e) {
            // Race condition: another session may have inserted the same email after our check.
            if (SqlExceptionTranslator.isDuplicateKey(e)) {
                exception.ErrorLogger.log("Duplicate email on insert", e);
                throw new DuplicateEmailException("This email is already registered.", e);
            }
            throw SqlExceptionTranslator.translate(e, "Registering user");
        }
    }

    /**
     * @return the matching user, or null if the email/password combination is wrong
     */
    public UserDTO login(String email, String password) throws EmsException {
        Validator.requireNonBlank(email, "Email");
        Validator.requireNonBlank(password, "Password");
        try {
            return toDTO(userDAO.loginUser(email.trim(), password));
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Login");
        }
    }

    /**
     * @throws ValidationException       if the ID is not a positive number
     * @throws ResourceNotFoundException if no such user exists
     */
    public UserDTO viewUser(int userId) throws EmsException {
        return toDTO(validator.requireUserExists(userId));
    }

    public boolean updateUser(UserDTO userDTO) throws EmsException {
        if (userDTO == null) {
            throw new ValidationException("User details cannot be empty.");
        }
        UserValidator.validateUserId(userDTO.getUserId());
        String name = UserValidator.validateName(userDTO.getName());
        String email = UserValidator.validateEmailFormat(userDTO.getEmail());

        validator.requireUserExists(userDTO.getUserId());
        validator.requireUniqueEmail(email, userDTO.getUserId());

        try {
            return userDAO.updateUser(userDTO.getUserId(), name, email);
        } catch (SQLException e) {
            if (SqlExceptionTranslator.isDuplicateKey(e)) {
                exception.ErrorLogger.log("Duplicate email on update", e);
                throw new DuplicateEmailException("This email is already registered.", e);
            }
            throw SqlExceptionTranslator.translate(e, "Updating user " + userDTO.getUserId());
        }
    }

    // Convenience overload preserving backward compatibility
    public boolean updateUser(int userId, String name, String email) throws EmsException {
        return updateUser(new UserDTO(userId, name, email, null));
    }

    private UserDTO toDTO(User user) {
        if (user == null) {
            return null;
        }
        return new UserDTO(user.getUserId(), user.getName(), user.getEmail(), user.getRole());
    }
}
