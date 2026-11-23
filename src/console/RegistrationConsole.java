package console;

import model.Attendance;
import model.Registration;
import service.RegistrationService;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

// Console menu for Module 3: Registration & Attendance
// Main.java calls: new RegistrationConsole().showRegistrationMenu();
public class RegistrationConsole {

    private RegistrationService service = new RegistrationService();
    private Scanner sc = new Scanner(System.in);

    public void showRegistrationMenu() {
        while (true) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("     REGISTRATION & ATTENDANCE      ");
            System.out.println("====================================");
            System.out.println("1. Register for an Event");
            System.out.println("2. View All Registrations");
            System.out.println("3. View Registrations for an Event");
            System.out.println("4. Cancel a Registration");
            System.out.println("5. Check Registration Status");
            System.out.println("6. Mark Attendance");
            System.out.println("7. View Attendance for an Event");
            System.out.println("8. Return to Main Menu");
            System.out.println("====================================");

            int choice = readInt("Enter your choice: ");

            try {
                switch (choice) {
                    case 1:
                        register();
                        break;
                    case 2:
                        printRegistrations(service.getAllRegistrations());
                        break;
                    case 3:
                        printRegistrations(service.getRegistrationsByEvent(readInt("Enter Event ID: ")));
                        break;
                    case 4:
                        System.out.println(service.cancelRegistration(readInt("Enter Registration ID: ")));
                        break;
                    case 5:
                        checkStatus();
                        break;
                    case 6:
                        markAttendance();
                        break;
                    case 7:
                        viewAttendance();
                        break;
                    case 8:
                        return;
                    default:
                        System.out.println("Invalid choice. Enter a number from 1 to 8.");
                }
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void register() throws SQLException {
        int userId = readInt("Enter User ID: ");
        int eventId = readInt("Enter Event ID: ");
        System.out.println(service.registerForEvent(userId, eventId));
    }

    private void checkStatus() throws SQLException {
        int userId = readInt("Enter User ID: ");
        int eventId = readInt("Enter Event ID: ");
        System.out.println("Status: " + service.checkStatus(userId, eventId));
    }

    private void markAttendance() throws SQLException {
        int registrationId = readInt("Enter Registration ID: ");
        System.out.print("Present or Absent? (P/A): ");
        String answer = sc.nextLine().trim().toUpperCase();

        if (answer.equals("P")) {
            System.out.println(service.markAttendance(registrationId, true));
        } else if (answer.equals("A")) {
            System.out.println(service.markAttendance(registrationId, false));
        } else {
            System.out.println("Please type P or A.");
        }
    }

    private void viewAttendance() throws SQLException {
        List<Attendance> list = service.getAttendanceByEvent(readInt("Enter Event ID: "));
        if (list.isEmpty()) {
            System.out.println("No attendance marked for this event yet.");
        }
        for (Attendance a : list) {
            System.out.println(a);
        }
    }

    private void printRegistrations(List<Registration> list) {
        if (list.isEmpty()) {
            System.out.println("No registrations found.");
        }
        for (Registration r : list) {
            System.out.println(r);
        }
    }

    // Keeps asking until the user types a whole number
    private int readInt(String message) {
        while (true) {
            System.out.print(message);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    // Lets you run this module on its own for testing
    public static void main(String[] args) {
        new RegistrationConsole().showRegistrationMenu();
    }
}
