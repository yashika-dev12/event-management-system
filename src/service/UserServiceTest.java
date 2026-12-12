package service;

import dto.UserDTO;
import exception.EmsException;
import exception.ErrorHandler;

/**
 * Manual smoke test for UserService (requires a running MySQL database).
 */
public class UserServiceTest {

    public static void main(String[] args) {

        UserService service = new UserService();

        try {
            UserDTO user = new UserDTO(1, "Harshika",
                    "harshika@gmail.com", "PARTICIPANT");

            // Register
            System.out.println("Registration: " +
                    service.registerUser(user, "Hello12345"));

            // Login
            UserDTO loggedIn = service.login(
                    "harshika@gmail.com", "Hello12345");

            System.out.println("Login: " + (loggedIn != null));

            // View user
            if (loggedIn != null) {
                UserDTO viewed = service.viewUser(loggedIn.getUserId());
                System.out.println("Name: " + viewed.getName());

                // Update user
                System.out.println("Update: " +
                        service.updateUser(loggedIn.getUserId(), "Harshika Dhir",
                                "harshika@gmail.com"));
            }
        } catch (EmsException e) {
            ErrorHandler.print(e);
        }
    }
}
