import console.ConsoleInput;
import console.EventConsole;
import console.RegistrationConsole;
import database.DatabaseSetup;
import dto.UserDTO;
import service.UserService;
import exception.DuplicateEmailException;
import exception.EmsException;
import exception.ErrorHandler;
import validation.UserValidator;

import java.util.NoSuchElementException;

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
        try {
            run();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Exiting the application.");
        }
    }

    private static void run() {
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
                    safely(Main::showUserMenu);
                    break;
                case 2:
                    safely(eventConsole::showEventMenu);
                    break;
                case 3:
                    safely(registrationConsole::showRegistrationMenu);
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

        try {
            // Each field is checked as it is typed; the user may correct it immediately.
            String name = ConsoleInput.readValidated("Enter Full Name: ", UserValidator::validateName);
            String email = ConsoleInput.readValidated("Enter Email Address: ", UserValidator::validateEmailFormat);
            String password = ConsoleInput.readValidated("Enter Password (min 8 chars, letters and numbers): ",
                    UserValidator::validatePassword);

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

            while (true) {
                try {
                    userService.registerUser(new UserDTO(0, name, email, role), password);
                    System.out.println(">> SUCCESS: User registered successfully with role '" + role + "'!");
                    return;
                } catch (DuplicateEmailException e) {
                    System.out.println(">> Error: " + e.getMessage());
                    if (!ConsoleInput.readConfirmation("Do you want to try a different email?")) {
                        return;
                    }
                    email = ConsoleInput.readValidated("Enter Email Address: ", UserValidator::validateEmailFormat);
                }
            }
        } catch (EmsException e) {
            ErrorHandler.print(e);
        }
    }

    private static void handleLoginUser() {
        System.out.println("\n------------------------------------");
        System.out.println("             USER LOGIN             ");
        System.out.println("------------------------------------");

        String email = ConsoleInput.readNonEmptyString("Enter Email Address: ");
        String password = ConsoleInput.readNonEmptyString("Enter Password: ");

        try {
            UserDTO user = userService.login(email, password);

            if (user != null) {
                System.out.println(">> SUCCESS: Login successful! Welcome, " + user.getName() + ".");
                System.out.println("   User ID : " + user.getUserId());
                System.out.println("   Email   : " + user.getEmail());
                System.out.println("   Role    : " + user.getRole());
            } else {
                System.out.println(">> FAILED: Invalid email or password. Please try again.");
            }
        } catch (EmsException e) {
            ErrorHandler.print(e);
        }
    }

    private static void handleViewUser() {
        System.out.println("\n------------------------------------");
        System.out.println("         VIEW USER PROFILE          ");
        System.out.println("------------------------------------");

        int userId = ConsoleInput.readId("Enter User ID: ", "user");
        try {
            UserDTO user = userService.viewUser(userId);
            System.out.println("------------------------------------");
            System.out.println("  User ID  : " + user.getUserId());
            System.out.println("  Name     : " + user.getName());
            System.out.println("  Email    : " + user.getEmail());
            System.out.println("  Role     : " + user.getRole());
            System.out.println("------------------------------------");
        } catch (EmsException e) {
            ErrorHandler.print(e);
        }
    }

    private static void handleUpdateUser() {
        System.out.println("\n------------------------------------");
        System.out.println("        UPDATE USER PROFILE         ");
        System.out.println("------------------------------------");

        int userId = ConsoleInput.readId("Enter User ID to Update: ", "user");

        try {
            UserDTO existing = userService.viewUser(userId);

            System.out.println("Current Name : " + existing.getName());
            System.out.println("Current Email: " + existing.getEmail());

            String newName = ConsoleInput.readValidated("Enter New Full Name: ", UserValidator::validateName);
            String newEmail = ConsoleInput.readValidated("Enter New Email Address: ",
                    UserValidator::validateEmailFormat);

            while (true) {
                try {
                    userService.updateUser(new UserDTO(userId, newName, newEmail, existing.getRole()));
                    System.out.println(">> SUCCESS: User profile updated successfully!");
                    return;
                } catch (DuplicateEmailException e) {
                    System.out.println(">> Error: " + e.getMessage());
                    if (!ConsoleInput.readConfirmation("Do you want to try a different email?")) {
                        return;
                    }
                    newEmail = ConsoleInput.readValidated("Enter New Email Address: ",
                            UserValidator::validateEmailFormat);
                }
            }
        } catch (EmsException e) {
            ErrorHandler.print(e);
        }
    }

    /**
     * Safety net: an unexpected runtime error in one menu option is reported and logged,
     * and the application returns to the main menu instead of terminating.
     */
    private static void safely(Runnable action) {
        try {
            action.run();
        } catch (NoSuchElementException e) {
            throw e; // input stream closed: let main() end the session
        } catch (RuntimeException e) {
            ErrorHandler.print(e);
        }
    }
}
