package security;

import dto.UserDTO;

// Remembers who is logged in while the program is running
public class Session {

    private static UserDTO currentUser;

    public static void login(UserDTO user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static int getUserId() {
        return currentUser == null ? 0 : currentUser.getUserId();
    }

    public static String getRole() {
        return currentUser == null ? "" : currentUser.getRole();
    }
}
