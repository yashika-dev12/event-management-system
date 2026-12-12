package console;

import dto.AttendanceDTO;
import dto.RegistrationDTO;
import exception.EmsException;
import exception.ErrorHandler;
import service.RegistrationService;
import validation.AttendanceValidator;

import java.util.List;

// Console menu for Module 3 & 4: Registration & Attendance
// Main.java calls: new RegistrationConsole().showRegistrationMenu();
public class RegistrationConsole {

    private final RegistrationService service;

    public RegistrationConsole() {
        this.service = new RegistrationService();
    }

    public RegistrationConsole(RegistrationService service) {
        this.service = service;
    }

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

            int choice = ConsoleInput.readMenuChoice("Enter your choice (1-8): ", 1, 8);

            try {
                switch (choice) {
                    case 1:
                        register();
                        break;
                    case 2:
                        printRegistrations(service.getAllRegistrations());
                        break;
                    case 3:
                        printRegistrations(service.getRegistrationsByEvent(
                                ConsoleInput.readId("Enter Event ID: ", "event")));
                        break;
                    case 4:
                        System.out.println(service.cancelRegistration(
                                ConsoleInput.readId("Enter Registration ID: ", "registration")));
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
            } catch (EmsException | RuntimeException e) {
                ErrorHandler.print(e);
            }
        }
    }

    private void register() throws EmsException {
        int userId = ConsoleInput.readId("Enter User ID: ", "user");
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        System.out.println(service.registerForEvent(userId, eventId));
    }

    private void checkStatus() throws EmsException {
        int userId = ConsoleInput.readId("Enter User ID: ", "user");
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        System.out.println("Status: " + service.checkStatus(userId, eventId));
    }

    private void markAttendance() throws EmsException {
        int registrationId = ConsoleInput.readId("Enter Registration ID: ", "registration");
        String answer = ConsoleInput.readValidated("Present or Absent? (P/A): ",
                AttendanceValidator::validateStatusWithShorthand);
        String status = AttendanceValidator.validateStatusWithShorthand(answer);
        System.out.println(service.markAttendance(registrationId, status));
    }

    private void viewAttendance() throws EmsException {
        List<AttendanceDTO> list = service.getAttendanceByEvent(ConsoleInput.readId("Enter Event ID: ", "event"));
        if (list.isEmpty()) {
            System.out.println("No attendance marked for this event yet.");
        }
        for (AttendanceDTO a : list) {
            System.out.println(a);
        }
    }

    private void printRegistrations(List<RegistrationDTO> list) {
        if (list.isEmpty()) {
            System.out.println("No registrations found.");
        }
        for (RegistrationDTO r : list) {
            System.out.println(r);
        }
    }

    // Lets you run this module on its own for testing
    public static void main(String[] args) {
        new RegistrationConsole().showRegistrationMenu();
    }
}
