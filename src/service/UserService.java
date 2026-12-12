package service;

import dao.UserDAO;
import dto.UserDTO;
import model.User;
import util.ValidationUtil;

import java.util.Arrays;
import java.util.List;

/**
 * Service layer for Module 1: User Management.
 * Uses UserDTO to communicate with the Console layer without exposing passwords.
 */
public class UserService {

    private static final List<String> VALID_ROLES = Arrays.asList("ADMIN", "ORGANISER", "PARTICIPANT");

    private final UserDAO userDAO = new UserDAO();

    public boolean registerUser(UserDTO userDTO, String password) {
        if (userDTO == null ||
                ValidationUtil.isNullOrBlank(userDTO.getName()) ||
                !ValidationUtil.isValidEmail(userDTO.getEmail()) ||
                ValidationUtil.isNullOrBlank(password) ||
                !isValidRole(userDTO.getRole())) {
            return false;
        }

        User user = new User(
                userDTO.getUserId(),
                userDTO.getName().trim(),
                userDTO.getEmail().trim(),
                password,
                userDTO.getRole().trim().toUpperCase()
        );
        return userDAO.registerUser(user);
    }

    public UserDTO login(String email, String password) {
        if (email == null || password == null) {
            return null;
        }
        return toDTO(userDAO.loginUser(email, password));
    }

    // View user details
    public UserDTO viewUser(int userId) {
        return toDTO(userDAO.viewUser(userId));
    }

    // Update user details via DTO
    public boolean updateUser(UserDTO userDTO) {
        if (userDTO == null ||
                userDTO.getUserId() <= 0 ||
                ValidationUtil.isNullOrBlank(userDTO.getName()) ||
                !ValidationUtil.isValidEmail(userDTO.getEmail())) {
            return false;
        }

        return userDAO.updateUser(userDTO.getUserId(), userDTO.getName().trim(), userDTO.getEmail().trim());
    }

    // Convenience overload preserving backward compatibility
    public boolean updateUser(int userId, String name, String email) {
        return updateUser(new UserDTO(userId, name, email, null));
    }

    private boolean isValidRole(String role) {
        return !ValidationUtil.isNullOrBlank(role) && VALID_ROLES.contains(role.trim().toUpperCase());
    }

    private UserDTO toDTO(User user) {
        if (user == null) {
            return null;
        }
        return new UserDTO(user.getUserId(), user.getName(), user.getEmail(), user.getRole());
    }
}
