import console.ConsoleInput;
import console.EventConsole;
import console.RegistrationConsole;
import database.DatabaseSetup;
import dto.UserDTO;
import service.UserService;
import util.ValidationUtil;

/**
 * Main.java
 *
 * Main application entry point for the Event Management System (EMS).
 *
 * Responsibilities:
 * 1. Verifies database connectivity and required tables at startup via DatabaseSetup.
 * 2. If verification fails, gracefully stops the application with guidance.
 * 3. Provides the top-level Console Menu uniting all three modules:
 *    - Module 1: User Management (Harshika)
 *    - Module 2: Event Management (Member 2)
 *    - Module 3: Registration & Attendance (Khushi)
 */
public class Main {

    private static final UserService userService = new UserService();
    private static final EventConsole eventConsole = new EventConsole();
    private static final RegistrationConsole registrationConsole = new RegistrationConsole();

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("       EVENT MANAGEMENT SYSTEM (EMS) - CONSOLE    ");
        System.out.println("==================================================");

        // 1. Startup verification: Check database connectivity and all 5 tables
        boolean isDbReady = DatabaseSetup.verifyDatabase();
        if (!isDbReady) {
            System.out.println();
            System.out.println("[FATAL] Application startup aborted: Database verification failed.");
            System.out.println("Please resolve the database issue and restart the application.");
            return;
        }

        System.out.println("\n>> Database verified successfully. Launching application...");

        // 2. Main menu loop
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("==================================================");
            System.out.println("                    MAIN MENU                     ");
            System.out.println("==================================================");
            System.out.println("1. User Management");
            System.out.println("2. Event Management");
            System.out.println("3. Registration & Attendance");
            System.out.println("4. Exit");
            System.out.println("==================================================");

            int choice = ConsoleInput.readMenuChoice("Enter your choice (1-4): ", 1, 4);

            switch (choice) {
                case 1:
                    showUserMenu();
                    break;
                case 2:
                    eventConsole.showEventMenu();
                    break;
                case 3:
                    registrationConsole.showRegistrationMenu();
                    break;
                case 4:
                    System.out.println();
                    System.out.println("Thank you for using the Event Management System. Goodbye!");
                    running = false;
                    break;
            }
        }
    }

    // =========================================================================
    // MODULE 1: USER MANAGEMENT CONSOLE SUBMENU
    // =========================================================================

    private static void showUserMenu() {
        boolean returnToMain = false;
        while (!returnToMain) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("          USER MANAGEMENT           ");
            System.out.println("====================================");
            System.out.println("1. Register New User");
            System.out.println("2. User Login");
            System.out.println("3. View User Profile");
            System.out.println("4. Update User Profile");
            System.out.println("5. Return to Main Menu");
            System.out.println("====================================");

            int choice = ConsoleInput.readMenuChoice("Enter your choice (1-5): ", 1, 5);

            switch (choice) {
                case 1:
                    handleRegisterUser();
                    break;
                case 2:
                    handleLoginUser();
                    break;
                case 3:
                    handleViewUser();
                    break;
                case 4:
                    handleUpdateUser();
                    break;
                case 5:
                    returnToMain = true;
                    break;
            }
        }
    }

    private static void handleRegisterUser() {
        System.out.println("\n------------------------------------");
        System.out.println("         REGISTER NEW USER          ");
        System.out.println("------------------------------------");

        String name = ConsoleInput.readNonEmptyString("Enter Full Name: ");
        String email = ConsoleInput.readNonEmptyString("Enter Email Address: ");
        if (!ValidationUtil.isValidEmail(email)) {
            System.out.println(">> Error: Invalid email format. Email must contain '@'.");
            return;
        }

        String password = ConsoleInput.readNonEmptyString("Enter Password: ");

        System.out.println("Select User Role:");
        System.out.println("1. PARTICIPANT");
        System.out.println("2. ORGANISER");
        System.out.println("3. ADMIN");
        int roleChoice = ConsoleInput.readMenuChoice("Select Role (1-3): ", 1, 3);
        String role;
        switch (roleChoice) {
            case 1:
                role = "PARTICIPANT";
                break;
            case 2:
                role = "ORGANISER";
                break;
            default:
                role = "ADMIN";
                break;
        }

        UserDTO newUser = new UserDTO(0, name, email, role);
        boolean success = userService.registerUser(newUser, password);

        if (success) {
            System.out.println(">> SUCCESS: User registered successfully with role '" + role + "'!");
        } else {
            System.out.println(">> FAILED: Could not register user. Please ensure the email is unique and inputs are valid.");
        }
    }

    private static void handleLoginUser() {
        System.out.println("\n------------------------------------");
        System.out.println("             USER LOGIN             ");
        System.out.println("------------------------------------");

        String email = ConsoleInput.readNonEmptyString("Enter Email Address: ");
        String password = ConsoleInput.readNonEmptyString("Enter Password: ");

        UserDTO user = userService.login(email, password);

        if (user != null) {
            System.out.println(">> SUCCESS: Login successful! Welcome, " + user.getName() + ".");
            System.out.println("   User ID : " + user.getUserId());
            System.out.println("   Email   : " + user.getEmail());
            System.out.println("   Role    : " + user.getRole());
        } else {
            System.out.println(">> FAILED: Invalid email or password. Please try again.");
        }
    }

    private static void handleViewUser() {
        System.out.println("\n------------------------------------");
        System.out.println("         VIEW USER PROFILE          ");
        System.out.println("------------------------------------");

        int userId = ConsoleInput.readPositiveInt("Enter User ID: ");
        UserDTO user = userService.viewUser(userId);

        if (user != null) {
            System.out.println("------------------------------------");
            System.out.println("  User ID  : " + user.getUserId());
            System.out.println("  Name     : " + user.getName());
            System.out.println("  Email    : " + user.getEmail());
            System.out.println("  Role     : " + user.getRole());
            System.out.println("------------------------------------");
        } else {
            System.out.println(">> No user found with ID: " + userId);
        }
    }

    private static void handleUpdateUser() {
        System.out.println("\n------------------------------------");
        System.out.println("        UPDATE USER PROFILE         ");
        System.out.println("------------------------------------");

        int userId = ConsoleInput.readPositiveInt("Enter User ID to Update: ");
        UserDTO existing = userService.viewUser(userId);

        if (existing == null) {
            System.out.println(">> No user found with ID: " + userId);
            return;
        }

        System.out.println("Current Name : " + existing.getName());
        System.out.println("Current Email: " + existing.getEmail());

        String newName = ConsoleInput.readNonEmptyString("Enter New Full Name: ");
        String newEmail = ConsoleInput.readNonEmptyString("Enter New Email Address: ");
        if (!ValidationUtil.isValidEmail(newEmail)) {
            System.out.println(">> Error: Invalid email format. Email must contain '@'.");
            return;
        }

        UserDTO updatedUser = new UserDTO(userId, newName, newEmail, existing.getRole());
        boolean updated = userService.updateUser(updatedUser);
        if (updated) {
            System.out.println(">> SUCCESS: User profile updated successfully!");
        } else {
            System.out.println(">> FAILED: Could not update profile. Ensure inputs are valid.");
        }
    }
}
