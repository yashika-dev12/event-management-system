package console;

import dto.AttendanceDTO;
import dto.RegistrationDTO;
import exception.EmsException;
import exception.ErrorHandler;
import security.AccessControl;
import security.Session;
import service.EventService;
import service.RegistrationService;
import validation.AttendanceValidator;

import java.util.ArrayList;
import java.util.List;

// Console menu for Module 3 & 4: Registration & Attendance
// Main.java calls: new RegistrationConsole().showRegistrationMenu();
public class RegistrationConsole {

    private final RegistrationService service;
    private final EventService eventService = new EventService();

    public RegistrationConsole() {
        this.service = new RegistrationService();
    }

    public RegistrationConsole(RegistrationService service) {
        this.service = service;
    }

    public void showRegistrationMenu() {
        if (!Session.isLoggedIn()) {
            System.out.println(">> Please log in first (run Main).");
            return;
        }

        while (true) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("     REGISTRATION & ATTENDANCE      ");
            System.out.println("====================================");

            try {
                switch (ConsoleInput.readOption(menuForRole())) {
                    case "Register for an Event":
                        register();
                        break;
                    case "View All Registrations":
                        printRegistrations(service.getAllRegistrations());
                        break;
                    case "View My Registrations":
                        printRegistrations(service.getRegistrationsByUser(Session.getUserId()));
                        break;
                    case "View Registrations for an Event":
                        viewEventRegistrations();
                        break;
                    case "Cancel a Registration":
                        cancel();
                        break;
                    case "Check Registration Status":
                        checkStatus();
                        break;
                    case "Mark Attendance":
                        markAttendance();
                        break;
                    case "View Attendance for an Event":
                        viewAttendance();
                        break;
                    default:
                        return;
                }
            } catch (EmsException | RuntimeException e) {
                ErrorHandler.print(e);
            }
        }
    }

    // Each role gets its own list of options
    private List<String> menuForRole() {
        List<String> options = new ArrayList<>();
        if (AccessControl.isAdmin()) {
            options.add("Register for an Event");
            options.add("View All Registrations");
            options.add("View Registrations for an Event");
            options.add("Cancel a Registration");
            options.add("Check Registration Status");
            options.add("Mark Attendance");
            options.add("View Attendance for an Event");
        } else if (AccessControl.isOrganiser()) {
            options.add("View Registrations for an Event");
            options.add("Check Registration Status");
            options.add("Mark Attendance");
            options.add("View Attendance for an Event");
        } else if (AccessControl.isParticipant()) {
            options.add("Register for an Event");
            options.add("View My Registrations");
            options.add("Cancel a Registration");
            options.add("Check Registration Status");
        }
        options.add("Return to Main Menu");
        return options;
    }

    // Admin types a user ID; a participant is always themselves
    private int chooseUserId() {
        if (AccessControl.isParticipant()) {
            return Session.getUserId();
        }
        return ConsoleInput.readId("Enter User ID: ", "user");
    }

    // True if the logged-in user is the admin or the organiser of this event
    private boolean canManage(int eventId) throws EmsException {
        if (AccessControl.canManageEvent(eventService.getEventById(eventId).getOrganizerId())) {
            return true;
        }
        System.out.println(">> Access denied: this is not your event.");
        return false;
    }

    private void register() throws EmsException {
        int userId = chooseUserId();
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        System.out.println(service.registerForEvent(userId, eventId));
    }

    private void cancel() throws EmsException {
        int registrationId = ConsoleInput.readId("Enter Registration ID: ", "registration");
        RegistrationDTO registration = service.getRegistrationById(registrationId);
        if (!AccessControl.canRegisterOrCancel(registration.getUserId())) {
            System.out.println(">> Access denied: you can only cancel your own registrations.");
            return;
        }
        System.out.println(service.cancelRegistration(registrationId));
    }

    private void checkStatus() throws EmsException {
        int userId = chooseUserId();
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        // A participant is only ever checking their own status
        if (!AccessControl.isParticipant() && !canManage(eventId)) {
            return;
        }
        System.out.println("Status: " + service.checkStatus(userId, eventId));
    }

    private void viewEventRegistrations() throws EmsException {
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        if (canManage(eventId)) {
            printRegistrations(service.getRegistrationsByEvent(eventId));
        }
    }

    private void markAttendance() throws EmsException {
        int registrationId = ConsoleInput.readId("Enter Registration ID: ", "registration");
        if (!canManage(service.getRegistrationById(registrationId).getEventId())) {
            return;
        }
        String answer = ConsoleInput.readValidated("Present or Absent? (P/A): ",
                AttendanceValidator::validateStatusWithShorthand);
        String status = AttendanceValidator.validateStatusWithShorthand(answer);
        System.out.println(service.markAttendance(registrationId, status));
    }

    private void viewAttendance() throws EmsException {
        int eventId = ConsoleInput.readId("Enter Event ID: ", "event");
        if (!canManage(eventId)) {
            return;
        }
        List<AttendanceDTO> list = service.getAttendanceByEvent(eventId);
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
