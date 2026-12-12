package service;

import dto.UserDTO;

public class UserServiceTest {

    public static void main(String[] args) {

        UserService service = new UserService();

        UserDTO user = new UserDTO(1, "Harshika",
                "harshika@gmail.com", "PARTICIPANT");

        // Register
        System.out.println("Registration: " +
                service.registerUser(user, "12345"));

        // Login
        UserDTO loggedIn = service.login(
                "harshika@gmail.com", "12345");

        System.out.println("Login: " + (loggedIn != null));

        // View user
        UserDTO viewed = service.viewUser(1);

        if (viewed != null) {
            System.out.println("Name: " + viewed.getName());
        }

        // Update user
        System.out.println("Update: " +
                service.updateUser(1, "Harshika Dhir",
                        "harshika@gmail.com"));
    }
}