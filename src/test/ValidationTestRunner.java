package test;

import dao.EventDAO;
import dao.RegistrationDAO;
import dao.UserDAO;
import dto.EventDTO;
import dto.UserDTO;
import exception.DatabaseException;
import exception.DuplicateEmailException;
import exception.DuplicateRegistrationException;
import exception.EmsException;
import exception.EventCapacityException;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import exception.ValidationException;
import model.Attendance;
import model.Event;
import model.Registration;
import model.User;
import service.EventService;
import service.RegistrationService;
import service.UserService;
import validation.RegistrationValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Self-contained test runner for validation and exception handling.
 *
 * Services are exercised through in-memory DAO replacements, so this runs WITHOUT MySQL.
 * It therefore proves the validation / business rules and exception types/messages,
 * but NOT the real SQL (including the registration transaction); the latter needs a live database.
 * Test 17 (connection failure) uses the real JDBC code path against an unreachable database.
 *
 * Run:  java -cp "out;lib/mysql-connector-j-26.10.0.jar" test.ValidationTestRunner
 */
public class ValidationTestRunner {

    interface Action {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;

    // ----------------------------------------------------------------- in-memory DAOs

    static class FakeUserDAO extends UserDAO {
        final Map<Integer, User> users = new LinkedHashMap<>();
        int nextId = 1;

        int add(String name, String email, String password, String role) {
            int id = nextId++;
            users.put(id, new User(id, name, email, password, role));
            return id;
        }

        @Override
        public boolean registerUser(User u) {
            add(u.getName(), u.getEmail(), u.getPassword(), u.getRole());
            return true;
        }

        @Override
        public User loginUser(String email, String password) {
            for (User u : users.values()) {
                if (u.getEmail().equalsIgnoreCase(email) && u.getPassword().equals(password)) {
                    return u;
                }
            }
            return null;
        }

        @Override
        public User viewUser(int id) {
            return users.get(id);
        }

        @Override
        public boolean emailExists(String email, int excludeUserId) {
            for (User u : users.values()) {
                if (u.getEmail().equalsIgnoreCase(email) && u.getUserId() != excludeUserId) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean updateUser(int id, String name, String email) {
            User u = users.get(id);
            if (u == null) {
                return false;
            }
            u.setName(name);
            u.setEmail(email);
            return true;
        }
    }

    static class FakeEventDAO extends EventDAO {
        final Map<Integer, Event> events = new LinkedHashMap<>();
        final Map<Integer, String> categories = new LinkedHashMap<>();
        int nextId = 1;

        @Override
        public boolean createEvent(Event e) {
            e.setEventId(nextId++);
            events.put(e.getEventId(), e);
            return true;
        }

        @Override
        public Event getEventById(int id) {
            return events.get(id);
        }

        @Override
        public boolean updateEvent(Event e) {
            return events.replace(e.getEventId(), e) != null;
        }

        @Override
        public boolean deleteEvent(int id) {
            return events.remove(id) != null;
        }

        @Override
        public boolean categoryExists(int id) {
            return categories.containsKey(id);
        }

        @Override
        public Map<Integer, String> getAllCategories() {
            return categories;
        }
    }

    static class FakeRegistrationDAO extends RegistrationDAO {
        final Map<Integer, Registration> regs = new LinkedHashMap<>();
        final Map<Integer, Attendance> attendance = new LinkedHashMap<>();
        int nextId = 1;

        int add(int userId, int eventId, String status) {
            Registration r = new Registration(userId, eventId, LocalDate.now(), status);
            r.setRegistrationId(nextId++);
            regs.put(r.getRegistrationId(), r);
            return r.getRegistrationId();
        }

        @Override
        public Registration getRegistrationById(int id) {
            return regs.get(id);
        }

        @Override
        public Registration getRegistration(int userId, int eventId) {
            for (Registration r : regs.values()) {
                if (r.getUserId() == userId && r.getEventId() == eventId) {
                    return r;
                }
            }
            return null;
        }

        @Override
        public boolean updateStatus(int id, String status) {
            regs.get(id).setStatus(status);
            return true;
        }

        @Override
        public int countActiveRegistrations(int eventId) {
            int n = 0;
            for (Registration r : regs.values()) {
                if (r.getEventId() == eventId && "REGISTERED".equals(r.getStatus())) {
                    n++;
                }
            }
            return n;
        }

        @Override
        public Attendance getAttendanceByRegistration(int id) {
            return attendance.get(id);
        }

        @Override
        public boolean markAttendance(Attendance a) {
            attendance.put(a.getRegistrationId(), a);
            return true;
        }

        @Override
        public List<Registration> getRegistrationsByEvent(int eventId) {
            List<Registration> list = new ArrayList<>();
            for (Registration r : regs.values()) {
                if (r.getEventId() == eventId) {
                    list.add(r);
                }
            }
            return list;
        }
    }

    // ----------------------------------------------------------------- harness

    private static void expect(String name, Class<? extends Exception> type, String message, Action action) {
        try {
            action.run();
            fail(name, "no exception thrown; expected " + type.getSimpleName());
        } catch (Exception e) {
            if (!type.isInstance(e)) {
                fail(name, "expected " + type.getSimpleName() + " but got " + e.getClass().getSimpleName()
                        + ": " + e.getMessage());
            } else if (message != null && !message.equals(e.getMessage())) {
                fail(name, "wrong message: \"" + e.getMessage() + "\"");
            } else {
                pass(name, e.getClass().getSimpleName() + ": \"" + e.getMessage() + "\"");
            }
        }
    }

    private static void expectOk(String name, Action action) {
        try {
            action.run();
            pass(name, "completed without error");
        } catch (Exception e) {
            fail(name, "unexpected " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static void check(String name, boolean condition, String detail) {
        if (condition) {
            pass(name, detail);
        } else {
            fail(name, detail);
        }
    }

    private static void pass(String name, String detail) {
        passed++;
        System.out.println("[PASS] " + name + "  ->  " + detail);
    }

    private static void fail(String name, String detail) {
        failed++;
        System.out.println("[FAIL] " + name + "  ->  " + detail);
    }

    private static EventDTO newEvent(int organiser, int category, String name, LocalDate date, int capacity) {
        return new EventDTO(organiser, category, name, "A description for the event", date, "Main Hall",
                capacity, "UPCOMING");
    }

    // ----------------------------------------------------------------- tests

    public static void main(String[] args) {
        FakeUserDAO userDAO = new FakeUserDAO();
        FakeEventDAO eventDAO = new FakeEventDAO();
        FakeRegistrationDAO regDAO = new FakeRegistrationDAO();

        eventDAO.categories.put(1, "Workshop");
        int organiserId = userDAO.add("Olivia Organiser", "olivia@example.com", "Secret123", "ORGANISER");
        int participantId = userDAO.add("Paul Participant", "paul@example.com", "Secret123", "PARTICIPANT");
        int participant2 = userDAO.add("Pia Participant", "pia@example.com", "Secret123", "PARTICIPANT");

        UserService userService = new UserService(userDAO);
        EventService eventService = new EventService(eventDAO, userDAO, regDAO);
        RegistrationService regService = new RegistrationService(regDAO, userDAO, eventDAO);
        LocalDate future = LocalDate.now().plusDays(30);

        System.out.println("=== INVALID INPUT TESTS ===");
        expect("1.  Empty user name", ValidationException.class, "Name cannot be empty.", () ->
                userService.registerUser(new UserDTO(0, "   ", "a@b.com", "PARTICIPANT"), "Secret123"));
        expect("1b. Numeric-only user name", ValidationException.class, null, () ->
                userService.registerUser(new UserDTO(0, "12345", "a@b.com", "PARTICIPANT"), "Secret123"));
        expect("2.  Invalid email", ValidationException.class, "Invalid email address. Please enter a valid email.",
                () -> userService.registerUser(new UserDTO(0, "Alice", "not-an-email", "PARTICIPANT"), "Secret123"));
        expect("2b. Email without domain dot", ValidationException.class, null, () ->
                userService.registerUser(new UserDTO(0, "Alice", "alice@host", "PARTICIPANT"), "Secret123"));
        expect("3.  Duplicate email", DuplicateEmailException.class, "This email is already registered.", () ->
                userService.registerUser(new UserDTO(0, "Alice", "PAUL@example.com", "PARTICIPANT"), "Secret123"));
        expect("4.  Empty password", ValidationException.class, "Password cannot be empty.", () ->
                userService.registerUser(new UserDTO(0, "Alice", "alice@example.com", "PARTICIPANT"), ""));
        expect("4b. Weak password", ValidationException.class, null, () ->
                userService.registerUser(new UserDTO(0, "Alice", "alice@example.com", "PARTICIPANT"), "12345"));
        expect("5.  Invalid role", ValidationException.class,
                "Invalid role. Allowed roles: ADMIN, ORGANISER, PARTICIPANT.", () ->
                userService.registerUser(new UserDTO(0, "Alice", "alice@example.com", "STUDENT"), "Secret123"));
        expect("6.  Empty event name", ValidationException.class, "Event name cannot be empty.", () ->
                eventService.createEvent(newEvent(organiserId, 1, " ", future, 10)));
        expect("7.  Invalid event date (31-02-2027)", ValidationException.class,
                "Invalid date. Please enter a valid date in DD-MM-YYYY format (e.g., 25-12-2026).", () ->
                validation.Validator.parseDate("31-02-2027"));
        expect("7b. Invalid event date (text)", ValidationException.class, null, () ->
                validation.Validator.parseDate("tomorrow"));
        expect("7c. Missing event date", ValidationException.class, "Event date cannot be empty.", () ->
                eventService.createEvent(newEvent(organiserId, 1, "Fest", null, 10)));
        expect("8.  Past event date", ValidationException.class, "Event date cannot be in the past.", () ->
                eventService.createEvent(newEvent(organiserId, 1, "Fest", LocalDate.now().minusDays(1), 10)));
        expect("9.  Zero capacity", ValidationException.class, "Event capacity must be greater than zero.", () ->
                eventService.createEvent(newEvent(organiserId, 1, "Fest", future, 0)));
        expect("9b. Negative capacity", ValidationException.class, "Event capacity must be greater than zero.", () ->
                eventService.createEvent(newEvent(organiserId, 1, "Fest", future, -5)));
        expect("10. Non-existent organiser ID", ResourceNotFoundException.class,
                "Organiser ID does not exist or is not an organiser.", () ->
                eventService.createEvent(newEvent(999, 1, "Fest", future, 10)));
        expect("10b. Organiser ID belongs to a PARTICIPANT", ResourceNotFoundException.class,
                "Organiser ID does not exist or is not an organiser.", () ->
                eventService.createEvent(newEvent(participantId, 1, "Fest", future, 10)));
        expect("10c. Unknown category", ResourceNotFoundException.class, "Category ID does not exist.", () ->
                eventService.createEvent(newEvent(organiserId, 77, "Fest", future, 10)));
        expect("11. Non-existent user ID (view)", ResourceNotFoundException.class, "User ID does not exist.", () ->
                userService.viewUser(999));
        expect("11b. Invalid user ID (0)", ValidationException.class, "Invalid user ID.", () ->
                userService.viewUser(0));
        expect("11c. Non-numeric ID text", ValidationException.class, "Invalid user ID.", () ->
                validation.Validator.parseId("abc", "user"));
        expect("11d. Registration with non-existent user", ResourceNotFoundException.class,
                "User ID does not exist.", () -> regService.registerForEvent(999, 1));
        expectOk("11e. Registration open for today's event", () ->
                RegistrationValidator.validateEventIsOpen("ONGOING", LocalDate.now()));
        expect("11f. Cancelled event", ValidationException.class, "This event has been cancelled.", () ->
                RegistrationValidator.validateEventIsOpen("CANCELLED", LocalDate.now().plusDays(1)));
        expect("11g. Completed event", ValidationException.class,
                "Registration is closed because this event is over.", () ->
                RegistrationValidator.validateEventIsOpen("COMPLETED", LocalDate.now().plusDays(1)));
        expect("11h. Past event", ValidationException.class,
                "Registration is closed because this event is over.", () ->
                RegistrationValidator.validateEventIsOpen("UPCOMING", LocalDate.now().minusDays(1)));
        expect("12. Non-existent event ID (view)", ResourceNotFoundException.class, "Event ID does not exist.", () ->
                eventService.getEventById(999));
        expect("12b. Non-existent event ID (delete)", ResourceNotFoundException.class, "Event ID does not exist.",
                () -> eventService.deleteEvent(999));
        expect("12c. Invalid event ID (-1, update)", ValidationException.class, "Invalid event ID.", () -> {
            EventDTO dto = newEvent(organiserId, 1, "Fest", future, 10);
            dto.setEventId(-1);
            eventService.updateEvent(dto);
        });

        // Business rules (pure rule checks)
        Registration active = new Registration(participantId, 1, LocalDate.now(), "REGISTERED");
        Registration cancelled = new Registration(participantId, 1, LocalDate.now(), "CANCELLED");
        expect("13. Duplicate event registration (rule)", DuplicateRegistrationException.class,
                "You are already registered for this event.", () ->
                RegistrationValidator.validateCanRegister(active, 1, 10));
        expect("14. Event full (rule, 10/10)", EventCapacityException.class, "Event capacity has been reached.", () ->
                RegistrationValidator.validateCanRegister(null, 10, 10));
        expectOk("14b. Re-register after cancel while seats remain (rule)", () ->
                RegistrationValidator.validateCanRegister(cancelled, 5, 10));
        expect("14c. Re-register after cancel but event full (rule)", EventCapacityException.class, null, () ->
                RegistrationValidator.validateCanRegister(cancelled, 10, 10));

        // Setup for attendance tests
        expectOk("19. Valid event creation (setup)", () -> eventService.createEvent(
                newEvent(organiserId, 1, "Java Workshop", future, 2)));
        int eventId = eventDAO.events.keySet().iterator().next();
        int cancelledReg = regDAO.add(participant2, eventId, "CANCELLED");
        int activeReg = regDAO.add(participantId, eventId, "REGISTERED");

        expect("15. Attendance for cancelled registration", ValidationException.class,
                "This registration has been cancelled.", () -> regService.markAttendance(cancelledReg, "PRESENT"));
        expect("16. Invalid attendance status", ValidationException.class,
                "Invalid attendance status. Allowed values: PRESENT, ABSENT.", () ->
                regService.markAttendance(activeReg, "LATE"));
        expect("16b. Attendance for non-existent registration", ResourceNotFoundException.class, null, () ->
                regService.markAttendance(999, "PRESENT"));
        expect("16c. Invalid registration ID", ValidationException.class, "Invalid registration ID.", () ->
                regService.markAttendance(0, "PRESENT"));
        expect("16d. Invalid registration status value", ValidationException.class, null, () ->
                RegistrationValidator.validateStatus("PENDING"));
        expect("12d. Reduce capacity below current registrations", EventCapacityException.class, null, () -> {
            regDAO.add(participant2 + 100, eventId, "REGISTERED"); // second active seat
            EventDTO dto = eventService.getEventById(eventId);
            dto.setCapacity(1);
            eventService.updateEvent(dto);
        });

        System.out.println();
        System.out.println("=== VALID OPERATION TESTS ===");
        expectOk("18. Valid user registration", () -> {
            boolean ok = userService.registerUser(
                    new UserDTO(0, "Alice Smith", "alice@example.com", "PARTICIPANT"), "Secret123");
            if (!ok || !userDAO.emailExists("alice@example.com", 0)) {
                throw new IllegalStateException("user not stored");
            }
        });
        expectOk("19b. Valid event is stored", () -> {
            if (eventDAO.getEventById(eventId) == null) {
                throw new IllegalStateException("event not stored");
            }
        });
        expectOk("21. Valid attendance marking (PRESENT)", () -> {
            String msg = regService.markAttendance(activeReg, "present");
            if (!"PRESENT".equals(regDAO.attendance.get(activeReg).getStatus())) {
                throw new IllegalStateException("attendance not stored: " + msg);
            }
        });
        expectOk("21b. Attendance change PRESENT -> ABSENT is allowed", () ->
                regService.markAttendance(activeReg, "ABSENT"));
        expect("21c. Same attendance status twice is rejected", ValidationException.class,
                "Attendance is already marked as ABSENT for this registration.", () ->
                regService.markAttendance(activeReg, "ABSENT"));
        expectOk("20. Valid participant registration (rule check only; DB transaction not run)", () ->
                RegistrationValidator.validateCanRegister(null, 0, 2));
        expectOk("User update keeps own email", () ->
                userService.updateUser(participantId, "Paul P", "paul@example.com"));
        expect("User update cannot take another user's email", DuplicateEmailException.class, null, () ->
                userService.updateUser(participantId, "Paul P", "olivia@example.com"));

        System.out.println();
        System.out.println("=== DATABASE FAILURE TESTS ===");
        // Real JDBC path: no MySQL server is reachable / configured for this run
        expect("17. Database connection failure (real JDBC call)", DatabaseException.class,
                SqlExceptionTranslator.CONNECTION_MESSAGE, () -> new UserService().login("a@b.com", "Secret123"));
        expect("17b. Connection failure in registration transaction (real JDBC call)", DatabaseException.class,
                SqlExceptionTranslator.CONNECTION_MESSAGE, () -> {
                    // user lookup goes to the real UserDAO -> connection failure
                    new RegistrationService().registerForEvent(1, 1);
                });
        check("17c. Duplicate-key SQL error (1062) is translated, not shown raw", translatedIsFriendly(
                new SQLException("Duplicate entry 'x' for key 'users.email'", "23000", 1062)), "friendly message");
        check("17d. Foreign key SQL error (1452) is translated", translatedIsFriendly(
                new SQLException("Cannot add or update a child row: a foreign key constraint fails", "23000", 1452)),
                "friendly message");

        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static boolean translatedIsFriendly(SQLException e) {
        EmsException t = SqlExceptionTranslator.translate(e, "test");
        String m = t.getMessage().toLowerCase();
        return !m.contains("sql") && !m.contains("constraint") && !m.contains("duplicate entry") && t.getCause() == e;
    }
}
