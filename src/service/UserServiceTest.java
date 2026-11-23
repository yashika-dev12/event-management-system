package service;

import model.User;

public class UserServiceTest {

    public static void main(String[] args) {

        UserService service = new UserService();

        User user = new User(1, "Harshika",
                "harshika@gmail.com", "12345", "PARTICIPANT");

        // Register
        System.out.println("Registration: " +
                service.registerUser(user));

        // Login
        User loggedIn = service.login(
                "harshika@gmail.com", "12345");

        System.out.println("Login: " + (loggedIn != null));

        // View user
        User viewed = service.viewUser(1);

        if (viewed != null) {
            System.out.println("Name: " + viewed.getName());
        }

        // Update user
        System.out.println("Update: " +
                service.updateUser(1, "Harshika Dhir",
                        "harshika@gmail.com"));
    }
}