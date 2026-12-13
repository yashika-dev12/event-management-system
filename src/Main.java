import console.ConsoleInput;
import console.EventConsole;
import console.RegistrationConsole;
import database.DatabaseSetup;
import dto.UserDTO;
import security.AccessControl;
import security.Session;
import service.UserService;
import exception.DuplicateEmailException;
import exception.EmsException;
import exception.ErrorHandler;
import validation.UserValidator;

import java.util.ArrayList;
import java.util.List;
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

        // 2. Nobody can use the system without logging in
        boolean running = true;
        while (running) {
            if (Session.isLoggedIn()) {
                showMainMenu();
            } else {
                running = showStartMenu();
            }
        }
    }

    /** Login / sign-up screen. Returns false when the user chooses to exit. */
    private static boolean showStartMenu() {
        System.out.println();
        System.out.println("====================================");
        System.out.println("               WELCOME              ");
        System.out.println("====================================");

        switch (ConsoleInput.readOption(List.of("Login", "Sign Up", "Exit"))) {
            case "Login":
                handleLoginUser();
                return true;
            case "Sign Up":
                handleRegisterUser();
                return true;
            default:
                System.out.println("\nThank you for using the Event Management System. Goodbye!");
                return false;
        }
    }

    private static void showMainMenu() {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("        MAIN MENU  (logged in as " + Session.getRole() + ")");
        System.out.println("==================================================");

        List<String> options = List.of("User Management", "Event Management",
                "Registration & Attendance", "Logout");

        switch (ConsoleInput.readOption(options)) {
            case "User Management":
                safely(Main::showUserMenu);
                break;
            case "Event Management":
                safely(eventConsole::showEventMenu);
                break;
            case "Registration & Attendance":
                safely(registrationConsole::showRegistrationMenu);
                break;
            default:
                Session.logout();
                System.out.println(">> You have been logged out.");
        }
    }

    // =========================================================================
    // MODULE 1: USER MANAGEMENT CONSOLE SUBMENU
    // =========================================================================

    private static void showUserMenu() {
        while (true) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("          USER MANAGEMENT           ");
            System.out.println("====================================");

            List<String> options = new ArrayList<>();
            if (AccessControl.isAdmin()) {
                options.add("Register New User");
            }
            options.add("View User Profile");
            options.add("Update User Profile");
            options.add("Return to Main Menu");

            switch (ConsoleInput.readOption(options)) {
                case "Register New User":
                    handleRegisterUser();
                    break;
                case "View User Profile":
                    handleViewUser();
                    break;
                case "Update User Profile":
                    handleUpdateUser();
                    break;
                default:
                    return;
            }
        }
    }

    // Admin can pick any user; everyone else gets their own profile
    private static int chooseProfileId(String prompt) {
        if (AccessControl.isAdmin()) {
            return ConsoleInput.readId(prompt, "user");
        }
        return Session.getUserId();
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

            // Only an admin is offered the ADMIN role
            List<String> roles = new ArrayList<>(List.of("PARTICIPANT", "ORGANISER"));
            if (AccessControl.isAdmin()) {
                roles.add("ADMIN");
            }
            System.out.println("Select User Role:");
            String role = ConsoleInput.readOption(roles);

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
                Session.login(user);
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

        int userId = chooseProfileId("Enter User ID: ");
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

        int userId = chooseProfileId("Enter User ID to Update: ");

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
