package test;

import dao.RegistrationDAO;
import dao.UserDAO;
import database.DBConnection;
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
import model.Registration;
import model.User;
import service.EventService;
import service.RegistrationService;
import service.UserService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * REAL MySQL integration test. Uses only uniquely tagged temporary records,
 * tracks their IDs, and removes exactly those IDs at the end.
 * Never drops/truncates/alters anything and never touches pre-existing rows.
 *
 * Run from the project root (so db.properties is found):
 *   java -cp "out;lib/mysql-connector-j-26.10.0.jar" test.RealDbIntegrationTest
 */
public class RealDbIntegrationTest {

    interface Action {
        void run() throws Exception;
    }

    private static final String[] TABLES = {"users", "Categories", "Events", "Registrations", "Attendance"};
    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();

    private static String tag;
    private static final List<Integer> userIds = new ArrayList<>();
    private static final List<Integer> eventIds = new ArrayList<>();

    // ------------------------------------------------------------------ JDBC helpers (fresh connection each time)

    private static long scalar(String sql, Object... params) throws SQLException {
        try (Connection c = DBConnection.getInstance().openConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : -1;
            }
        }
    }

    private static String text(String sql, Object... params) throws SQLException {
        try (Connection c = DBConnection.getInstance().openConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static Map<String, Long> counts() throws SQLException {
        Map<String, Long> m = new LinkedHashMap<>();
        for (String t : TABLES) {
            m.put(t, scalar("SELECT COUNT(*) FROM " + t));
        }
        return m;
    }

    private static int userId(String email) throws SQLException {
        return (int) scalar("SELECT user_id FROM users WHERE email = ?", email);
    }

    private static int eventId(String name) throws SQLException {
        return (int) scalar("SELECT event_id FROM Events WHERE event_name = ?", name);
    }

    private static int regId(int userId, int eventId) throws SQLException {
        return (int) scalar("SELECT registration_id FROM Registrations WHERE user_id = ? AND event_id = ?",
                userId, eventId);
    }

    // ------------------------------------------------------------------ harness

    private static void pass(String name, String detail) {
        passed++;
        System.out.println("[PASS] " + name + "  ->  " + detail);
    }

    private static void fail(String name, String detail) {
        failed++;
        failures.add(name + ": " + detail);
        System.out.println("[FAIL] " + name + "  ->  " + detail);
    }

    private static void expect(String name, Class<? extends Exception> type, String message, Action a) {
        try {
            a.run();
            fail(name, "no exception; expected " + type.getSimpleName());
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

    private static void ok(String name, Action a) {
        try {
            a.run();
            pass(name, "verified in MySQL");
        } catch (Exception | AssertionError e) {
            fail(name, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static void must(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static EventDTO newEvent(int organiser, int category, String name, int capacity) {
        return new EventDTO(organiser, category, name, "Temporary integration test event",
                LocalDate.now().plusDays(30), "IT Test Hall", capacity, "UPCOMING");
    }

    private static int addUser(UserService s, String label, String role) throws Exception {
        String email = tag + "_" + label + "@example.test";
        s.registerUser(new UserDTO(0, "IT Tester " + label, email, role), "Passw0rdIT1");
        int id = userId(email);
        must(id > 0, "user row not found for " + label);
        userIds.add(id);
        return id;
    }

    private static int addEvent(EventService s, int organiser, int category, String label, int capacity)
            throws Exception {
        String name = "IT-TEST " + tag + " " + label;
        s.createEvent(newEvent(organiser, category, name, capacity));
        int id = eventId(name);
        must(id > 0, "event row not found for " + label);
        eventIds.add(id);
        return id;
    }

    // ------------------------------------------------------------------ main

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("connfail")) {
            connectionFailureChild();
            return;
        }

        tag = "ittest" + System.currentTimeMillis();
        System.out.println("Test tag: " + tag);

        Map<String, Long> before = counts();
        System.out.println("Row counts BEFORE: " + before);

        try {
            runTests();
        } catch (Throwable t) {
            fail("Test run aborted", t.getClass().getSimpleName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        } finally {
            cleanup();
        }

        Map<String, Long> after = counts();
        System.out.println("Row counts AFTER : " + after);
        boolean same = before.equals(after);
        System.out.println(same ? "Row counts identical before/after: cleanup verified."
                : "WARNING: row counts differ; see leftover IDs above.");
        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed");
        for (String f : failures) {
            System.out.println("  FAILED: " + f);
        }
        if (failed > 0 || !same) {
            System.exit(1);
        }
    }

    private static void runTests() throws Exception {
        UserDAO userDAO = new UserDAO();
        RegistrationDAO regDAO = new RegistrationDAO();
        UserService users = new UserService();
        EventService events = new EventService();
        RegistrationService regs = new RegistrationService();

        // ---- sanity: use an EXISTING category
        long categoryId = scalar("SELECT MIN(category_id) FROM Categories");
        if (categoryId <= 0) {
            fail("Setup", "No category exists in the database; category-dependent tests cannot run "
                    + "(I will not insert categories).");
            return;
        }
        int cat = (int) categoryId;
        System.out.println("Using existing category_id=" + cat);

        System.out.println("\n=== 1. UserDAO operations ===");
        String daoEmail = tag + "_dao@example.test";
        ok("1a. UserDAO.registerUser inserts a row", () -> {
            must(userDAO.registerUser(new User(0, "IT Dao User", daoEmail, "Passw0rdIT1", "PARTICIPANT")),
                    "insert returned false");
            int id = userId(daoEmail);
            must(id > 0, "row not found");
            userIds.add(id);
        });
        int daoId = userIds.get(0);
        ok("1b. UserDAO.viewUser returns the row", () -> {
            User u = userDAO.viewUser(daoId);
            must(u != null && daoEmail.equals(u.getEmail()) && "PARTICIPANT".equals(u.getRole()), "wrong data");
        });
        ok("1c. UserDAO.viewUser(non-existent) returns null", () ->
                must(userDAO.viewUser(2147483000) == null, "expected null"));
        ok("1d. UserDAO.loginUser correct / wrong password", () -> {
            must(userDAO.loginUser(daoEmail, "Passw0rdIT1") != null, "valid login failed");
            must(userDAO.loginUser(daoEmail, "wrong") == null, "wrong password accepted");
        });
        ok("1e. UserDAO.emailExists (with and without exclusion)", () -> {
            must(userDAO.emailExists(daoEmail, 0), "should exist");
            must(!userDAO.emailExists(daoEmail, daoId), "excluded own id should be false");
            must(!userDAO.emailExists(tag + "_nobody@example.test", 0), "should not exist");
        });
        ok("1f. UserDAO.updateUser persists", () -> {
            must(userDAO.updateUser(daoId, "IT Dao Renamed", daoEmail), "update returned false");
            must("IT Dao Renamed".equals(text("SELECT name FROM users WHERE user_id = ?", daoId)), "not saved");
        });

        System.out.println("\n=== 2-4. User registration, duplicate email, invalid data ===");
        int organiser = addUser(users, "org", "ORGANISER");
        int p1 = addUser(users, "p1", "PARTICIPANT");
        int p2 = addUser(users, "p2", "PARTICIPANT");
        int p3 = addUser(users, "p3", "PARTICIPANT");
        int admin = addUser(users, "admin", "ADMIN");
        ok("2. Valid user registration stored with correct role", () ->
                must("ORGANISER".equals(text("SELECT role FROM users WHERE user_id = ?", organiser)), "role"));
        String orgEmail = tag + "_org@example.test";
        expect("3a. Duplicate email (service)", DuplicateEmailException.class, "This email is already registered.",
                () -> users.registerUser(new UserDTO(0, "Dup", orgEmail.toUpperCase(), "PARTICIPANT"), "Passw0rdIT1"));
        ok("3b. Only one row exists for the email", () ->
                must(scalar("SELECT COUNT(*) FROM users WHERE email = ?", orgEmail) == 1, "duplicate row stored"));
        ok("3c. Raw duplicate insert is rejected by MySQL UNIQUE (error 1062) and translated", () -> {
            try {
                userDAO.registerUser(new User(0, "Dup2", orgEmail, "Passw0rdIT1", "PARTICIPANT"));
                throw new AssertionError("duplicate insert succeeded");
            } catch (SQLException e) {
                must(SqlExceptionTranslator.isDuplicateKey(e), "error code " + e.getErrorCode());
                must(!SqlExceptionTranslator.translate(e, "it").getMessage().toLowerCase().contains("entry"),
                        "raw SQL text leaked");
            }
        });
        long usersBeforeInvalid = scalar("SELECT COUNT(*) FROM users");
        String bad = tag + "_bad@example.test";
        expect("4a. Empty name", ValidationException.class, "Name cannot be empty.",
                () -> users.registerUser(new UserDTO(0, "", bad, "PARTICIPANT"), "Passw0rdIT1"));
        expect("4b. Invalid email", ValidationException.class, "Invalid email address. Please enter a valid email.",
                () -> users.registerUser(new UserDTO(0, "Bad", "no-at-sign", "PARTICIPANT"), "Passw0rdIT1"));
        expect("4c. Empty password", ValidationException.class, "Password cannot be empty.",
                () -> users.registerUser(new UserDTO(0, "Bad", bad, "PARTICIPANT"), ""));
        expect("4d. Invalid role", ValidationException.class, null,
                () -> users.registerUser(new UserDTO(0, "Bad", bad, "STUDENT"), "Passw0rdIT1"));
        ok("4e. No rows were inserted by invalid user attempts", () ->
                must(scalar("SELECT COUNT(*) FROM users") == usersBeforeInvalid, "row count changed"));
        expect("4f. Non-existent user ID (service view)", ResourceNotFoundException.class, "User ID does not exist.",
                () -> users.viewUser(2147483000));

        System.out.println("\n=== 5-8. Events, category and organiser validation ===");
        int e2 = addEvent(events, organiser, cat, "cap2", 2);
        ok("5. Valid event creation stored correctly", () -> {
            must(scalar("SELECT capacity FROM Events WHERE event_id = ?", e2) == 2, "capacity");
            must(scalar("SELECT organizer_id FROM Events WHERE event_id = ?", e2) == organiser, "organiser");
        });
        long eventsBeforeInvalid = scalar("SELECT COUNT(*) FROM Events");
        String badName = "IT-TEST " + tag + " invalid";
        expect("6a. Empty event name", ValidationException.class, "Event name cannot be empty.",
                () -> events.createEvent(newEvent(organiser, cat, " ", 5)));
        expect("6b. Past date", ValidationException.class, "Event date cannot be in the past.", () -> {
            EventDTO d = newEvent(organiser, cat, badName, 5);
            d.setEventDate(LocalDate.now().minusDays(1));
            events.createEvent(d);
        });
        expect("6c. Zero capacity", ValidationException.class, "Event capacity must be greater than zero.",
                () -> events.createEvent(newEvent(organiser, cat, badName, 0)));
        expect("6d. Negative capacity", ValidationException.class, "Event capacity must be greater than zero.",
                () -> events.createEvent(newEvent(organiser, cat, badName, -4)));
        expect("7. Non-existent category", ResourceNotFoundException.class, "Category ID does not exist.",
                () -> events.createEvent(newEvent(organiser, 2147483000, badName, 5)));
        expect("8a. Organiser is a PARTICIPANT", ResourceNotFoundException.class,
                "Organiser ID does not exist or is not an organiser.",
                () -> events.createEvent(newEvent(p1, cat, badName, 5)));
        expect("8b. Organiser is an ADMIN", ResourceNotFoundException.class,
                "Organiser ID does not exist or is not an organiser.",
                () -> events.createEvent(newEvent(admin, cat, badName, 5)));
        expect("8c. Organiser ID does not exist", ResourceNotFoundException.class,
                "Organiser ID does not exist or is not an organiser.",
                () -> events.createEvent(newEvent(2147483000, cat, badName, 5)));
        ok("6/7/8. No rows inserted by invalid event attempts", () ->
                must(scalar("SELECT COUNT(*) FROM Events") == eventsBeforeInvalid, "row count changed"));
        ok("8d. Event update to an invalid organiser is rejected", () -> {
            EventDTO d = events.getEventById(e2);
            d.setOrganizerId(p1);
            try {
                events.updateEvent(d);
                throw new AssertionError("update accepted");
            } catch (ResourceNotFoundException expected) {
                must(scalar("SELECT organizer_id FROM Events WHERE event_id = ?", e2) == organiser, "changed");
            }
        });

        System.out.println("\n=== 9-10. Registration and duplicate prevention ===");
        ok("9. Valid participant registration (committed, visible on a new connection)", () -> {
            String msg = regs.registerForEvent(p1, e2);
            must(msg.startsWith("Registered successfully"), msg);
            must("REGISTERED".equals(text("SELECT status FROM Registrations WHERE user_id=? AND event_id=?", p1, e2)),
                    "row missing");
        });
        expect("10a. Duplicate registration", DuplicateRegistrationException.class,
                "You are already registered for this event.", () -> regs.registerForEvent(p1, e2));
        ok("10b. Still exactly one registration row", () ->
                must(scalar("SELECT COUNT(*) FROM Registrations WHERE user_id=? AND event_id=?", p1, e2) == 1, "count"));
        expect("9b. Registration for non-existent event", ResourceNotFoundException.class, "Event ID does not exist.",
                () -> regs.registerForEvent(p1, 2147483000));
        expect("9c. Registration for non-existent user", ResourceNotFoundException.class, "User ID does not exist.",
                () -> regs.registerForEvent(2147483000, e2));

        System.out.println("\n=== 10b. Closed events ===");
        int closed = addEvent(events, organiser, cat, "closed", 5);
        EventDTO closedEvent = events.getEventById(closed);
        closedEvent.setStatus("CANCELLED");
        events.updateEvent(closedEvent);
        expect("10b. Cancelled event rejects registration", ValidationException.class,
                "This event has been cancelled.", () -> regs.registerForEvent(p1, closed));
        closedEvent.setStatus("COMPLETED");
        events.updateEvent(closedEvent);
        expect("10c. Completed event rejects registration", ValidationException.class,
                "Registration is closed because this event is over.", () -> regs.registerForEvent(p1, closed));

        System.out.println("\n=== 11. Capacity enforcement ===");
        int e1 = addEvent(events, organiser, cat, "cap1", 1);
        ok("11a. First registration takes the only seat", () -> regs.registerForEvent(p1, e1));
        expect("11b. Event full", EventCapacityException.class, "Event capacity has been reached.",
                () -> regs.registerForEvent(p2, e1));
        ok("11c. Rejected user has no row; active count == capacity", () -> {
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE user_id=? AND event_id=?", p2, e1) == 0, "row");
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=? AND status='REGISTERED'", e1) == 1, "n");
        });
        ok("11d. Capacity of a capacity-2 event: 2nd ok, 3rd rejected", () -> {
            regs.registerForEvent(p2, e2);
            try {
                regs.registerForEvent(p3, e2);
                throw new AssertionError("3rd registration accepted");
            } catch (EventCapacityException expected) {
                must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=? AND status='REGISTERED'", e2) == 2,
                        "count");
            }
        });
        int e3 = addEvent(events, organiser, cat, "race", 1);
        ok("11e. Concurrency: 3 users race for 1 seat -> exactly 1 succeeds", () -> {
            int[] racers = {p1, p2, p3};
            ExecutorService pool = Executors.newFixedThreadPool(3);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<String>> fs = new ArrayList<>();
            for (int u : racers) {
                fs.add(pool.submit(() -> {
                    go.await();
                    try {
                        new RegistrationService().registerForEvent(u, e3);
                        return "OK";
                    } catch (EventCapacityException ex) {
                        return "FULL";
                    } catch (EmsException ex) {
                        return "ERR:" + ex.getMessage();
                    }
                }));
            }
            go.countDown();
            int okCount = 0;
            int fullCount = 0;
            List<String> other = new ArrayList<>();
            for (Future<String> f : fs) {
                String r = f.get();
                if (r.equals("OK")) {
                    okCount++;
                } else if (r.equals("FULL")) {
                    fullCount++;
                } else {
                    other.add(r);
                }
            }
            pool.shutdown();
            must(okCount == 1 && fullCount == 2 && other.isEmpty(),
                    "ok=" + okCount + " full=" + fullCount + " other=" + other);
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=? AND status='REGISTERED'", e3) == 1,
                    "DB shows more than 1 active registration");
        });

        System.out.println("\n=== 12-13. Cancellation and re-registration ===");
        int r1e1 = regId(p1, e1);
        ok("12a. Cancel registration", () -> {
            regs.cancelRegistration(r1e1);
            must("CANCELLED".equals(text("SELECT status FROM Registrations WHERE registration_id=?", r1e1)), "status");
        });
        expect("12b. Cancel again", ValidationException.class, "This registration has already been cancelled.",
                () -> regs.cancelRegistration(r1e1));
        expect("12c. Cancel non-existent registration", ResourceNotFoundException.class, null,
                () -> regs.cancelRegistration(2147483000));
        ok("12d. Cancelled seat is freed: p2 can now take it", () -> regs.registerForEvent(p2, e1));
        expect("13a. Re-register while event is full again", EventCapacityException.class, null,
                () -> regs.registerForEvent(p1, e1));
        int r2e1 = regId(p2, e1);
        ok("13b. Re-register after cancel succeeds when seat is free (same row reactivated)", () -> {
            regs.cancelRegistration(r2e1);
            String msg = regs.registerForEvent(p1, e1);
            must(msg.startsWith("Registered again!"), msg);
            must(regId(p1, e1) == r1e1, "a new row was created instead of reactivating");
            must("REGISTERED".equals(text("SELECT status FROM Registrations WHERE registration_id=?", r1e1)),
                    "status");
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE user_id=? AND event_id=?", p1, e1) == 1, "dup");
        });
        ok("12e. checkStatus reports REGISTERED / CANCELLED / NOT REGISTERED", () -> {
            must("REGISTERED".equals(regs.checkStatus(p1, e1)), "p1");
            must("CANCELLED".equals(regs.checkStatus(p2, e1)), "p2");
            must("NOT REGISTERED".equals(regs.checkStatus(p3, e1)), "p3");
        });

        System.out.println("\n=== 14-16. Attendance ===");
        int r1e2 = regId(p1, e2);
        ok("14a. Mark PRESENT", () -> {
            regs.markAttendance(r1e2, "PRESENT");
            must("PRESENT".equals(text("SELECT status FROM Attendance WHERE registration_id=?", r1e2)), "status");
        });
        ok("14b. Change to ABSENT updates the same row (no duplicate)", () -> {
            regs.markAttendance(r1e2, "absent");
            must("ABSENT".equals(text("SELECT status FROM Attendance WHERE registration_id=?", r1e2)), "status");
            must(scalar("SELECT COUNT(*) FROM Attendance WHERE registration_id=?", r1e2) == 1, "dup rows");
        });
        expect("14c. Same status twice", ValidationException.class,
                "Attendance is already marked as ABSENT for this registration.",
                () -> regs.markAttendance(r1e2, "ABSENT"));
        ok("14d. getAttendanceByEvent returns the record", () ->
                must(regs.getAttendanceByEvent(e2).size() == 1, "size"));
        expect("15. Attendance for a cancelled registration", ValidationException.class,
                "This registration has been cancelled.", () -> regs.markAttendance(r2e1, "PRESENT"));
        ok("15b. No attendance row created for the cancelled registration", () ->
                must(scalar("SELECT COUNT(*) FROM Attendance WHERE registration_id=?", r2e1) == 0, "row exists"));
        expect("16a. Invalid attendance status 'LATE'", ValidationException.class,
                "Invalid attendance status. Allowed values: PRESENT, ABSENT.", () -> regs.markAttendance(r1e2, "LATE"));
        expect("16b. Attendance for non-existent registration", ResourceNotFoundException.class, null,
                () -> regs.markAttendance(2147483000, "PRESENT"));

        System.out.println("\n=== 17. Database exception handling ===");
        ok("17a. FK violation (unknown user) -> MySQL 1452 -> friendly ResourceNotFoundException", () -> {
            try {
                regDAO.addRegistration(new Registration(2147483000, e2, LocalDate.now(), "REGISTERED"));
                throw new AssertionError("insert succeeded");
            } catch (SQLException e) {
                must(e.getErrorCode() == 1452, "MySQL error code " + e.getErrorCode());
                EmsException t = SqlExceptionTranslator.translate(e, "it");
                must(t instanceof ResourceNotFoundException, t.getClass().getSimpleName());
                must(t.getCause() == e, "original exception not preserved");
            }
        });
        ok("17b. CHECK constraint (attendance 'LATE' bypassing the service) -> rejected by MySQL", () -> {
            try {
                regDAO.markAttendance(new Attendance(r1e2, "LATE"));
                throw new AssertionError("invalid status stored: CHECK constraint not enforced");
            } catch (SQLException e) {
                must(e.getErrorCode() == 3819, "MySQL error code " + e.getErrorCode());
                must(SqlExceptionTranslator.translate(e, "it") instanceof ValidationException, "type");
            }
        });
        ok("17c. Deleting an event that has registrations is blocked (FK 1451) and the event survives", () -> {
            try {
                events.deleteEvent(e2);
                throw new AssertionError("delete succeeded");
            } catch (DatabaseException expected) {
                must(expected.getMessage().startsWith("Cannot delete event"), expected.getMessage());
                must(scalar("SELECT COUNT(*) FROM Events WHERE event_id=?", e2) == 1, "event was deleted");
            }
        });
        ok("17d. Capacity cannot be reduced below current registrations", () -> {
            EventDTO d = events.getEventById(e2);
            d.setCapacity(1);
            try {
                events.updateEvent(d);
                throw new AssertionError("accepted");
            } catch (EventCapacityException expected) {
                must(scalar("SELECT capacity FROM Events WHERE event_id=?", e2) == 2, "capacity changed");
            }
        });
        ok("17e. Event delete of a fresh event with no registrations works", () -> {
            int tmp = addEvent(events, organiser, cat, "deleteme", 3);
            must(events.deleteEvent(tmp), "false");
            must(scalar("SELECT COUNT(*) FROM Events WHERE event_id=?", tmp) == 0, "still there");
            eventIds.remove(Integer.valueOf(tmp));
        });
        runConnectionFailureChild("17f. Unreachable database server (wrong port) in the real app code path",
                "DB_URL", "jdbc:mysql://localhost:3399/event_management");
        runConnectionFailureChild("17g. Rejected credentials in the real app code path",
                "DB_PASSWORD", "wrong-password-for-test");

        System.out.println("\n=== 18. Transaction commit and rollback ===");
        ok("18a. COMMIT: registration made by the service is visible from a separate connection", () ->
                must(regId(p2, e2) > 0, "not visible"));
        int e4 = addEvent(events, organiser, cat, "tx", 5);
        ok("18b. DAO transaction: uncommitted insert is invisible to others, ROLLBACK removes it", () -> {
            try (Connection c = DBConnection.getInstance().openConnection()) {
                c.setAutoCommit(false);
                int id = regDAO.addRegistration(c, new Registration(p3, e4, LocalDate.now(), "REGISTERED"));
                must(id > 0, "no id");
                must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=?", e4) == 0,
                        "uncommitted row visible to another connection");
                c.rollback();
            }
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=?", e4) == 0, "row survived rollback");
        });
        ok("18c. DAO transaction: COMMIT makes the row durable", () -> {
            try (Connection c = DBConnection.getInstance().openConnection()) {
                c.setAutoCommit(false);
                regDAO.addRegistration(c, new Registration(p3, e4, LocalDate.now(), "REGISTERED"));
                c.commit();
            }
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=? AND user_id=?", e4, p3) == 1, "missing");
        });
        ok("18d. SERVICE rollback: failure after the insert undoes it and releases the row lock", () -> {
            RegistrationDAO failing = new RegistrationDAO() {
                @Override
                public int addRegistration(Connection con, Registration r) throws SQLException {
                    super.addRegistration(con, r);
                    throw new SQLException("simulated failure after insert", "HY000", 9999);
                }
            };
            RegistrationService svc = new RegistrationService(failing);
            try {
                svc.registerForEvent(p1, e4);
                throw new AssertionError("no exception");
            } catch (DatabaseException expected) {
                must(expected.getMessage().equals(SqlExceptionTranslator.GENERIC_MESSAGE), expected.getMessage());
            }
            must(scalar("SELECT COUNT(*) FROM Registrations WHERE event_id=? AND user_id=?", e4, p1) == 0,
                    "row persisted after service rollback");
            // lock must be released: a normal registration must work immediately
            regs.registerForEvent(p1, e4);
            must(regId(p1, e4) > 0, "follow-up registration failed");
        });
        ok("18e. SERVICE rollback of a reactivation (cancelled -> registered) restores CANCELLED", () -> {
            int r = regId(p2, e1);
            must("CANCELLED".equals(text("SELECT status FROM Registrations WHERE registration_id=?", r)), "precond");
            RegistrationDAO failing = new RegistrationDAO() {
                @Override
                public boolean updateStatus(Connection con, int id, String status) throws SQLException {
                    super.updateStatus(con, id, status);
                    throw new SQLException("simulated failure after update", "HY000", 9999);
                }
            };
            // e1 has capacity 1 and p1 holds the seat, so cancel p1 first to free it
            regs.cancelRegistration(r1e1);
            try {
                new RegistrationService(failing).registerForEvent(p2, e1);
                throw new AssertionError("no exception");
            } catch (DatabaseException expected) {
                // expected
            }
            must("CANCELLED".equals(text("SELECT status FROM Registrations WHERE registration_id=?", r)),
                    "status changed despite rollback");
        });
    }

    // ------------------------------------------------------------------ connection-failure child process

    private static void connectionFailureChild() {
        try {
            new UserService().login("nobody@example.test", "Passw0rdIT1");
            System.out.println("NO_EXCEPTION");
            System.exit(2);
        } catch (DatabaseException e) {
            System.out.println("MSG=" + e.getMessage());
            System.exit(0);
        } catch (Exception e) {
            System.out.println("OTHER=" + e.getClass().getSimpleName() + ":" + e.getMessage());
            System.exit(3);
        }
    }

    private static void runConnectionFailureChild(String name, String envKey, String envValue) {
        try {
            String javaExe = System.getProperty("java.home") + java.io.File.separator + "bin" + java.io.File.separator
                    + "java";
            ProcessBuilder pb = new ProcessBuilder(javaExe, "-cp", System.getProperty("java.class.path"),
                    "test.RealDbIntegrationTest", "connfail");
            pb.environment().put(envKey, envValue);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            StringBuilder out = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    out.append(line).append('\n');
                }
            }
            int code = p.waitFor();
            String o = out.toString().trim();
            if (code == 0 && o.contains("MSG=" + SqlExceptionTranslator.CONNECTION_MESSAGE)
                    && !o.toLowerCase().contains("jdbc:") && !o.contains(envValue)) {
                pass(name, "DatabaseException: \"" + SqlExceptionTranslator.CONNECTION_MESSAGE + "\"");
            } else {
                fail(name, "exit=" + code + " output=" + o.replace(envValue, "***"));
            }
        } catch (Exception e) {
            fail(name, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ cleanup (exact IDs only)

    private static void cleanup() {
        System.out.println("\n=== CLEANUP (exact test IDs only) ===");
        System.out.println("Test user IDs : " + userIds);
        System.out.println("Test event IDs: " + eventIds);
        try (Connection c = DBConnection.getInstance().openConnection()) {
            c.setAutoCommit(false);
            List<Integer> regIds = new ArrayList<>();
            // Registrations of test events or test users (safe: only test code created them)
            for (int ev : eventIds) {
                collectRegs(c, "event_id", ev, regIds);
            }
            for (int u : userIds) {
                collectRegs(c, "user_id", u, regIds);
            }
            // Safety: every registration to delete must belong to a test user AND a test event
            for (int rid : regIds) {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT user_id, event_id FROM Registrations WHERE registration_id = ?")) {
                    ps.setInt(1, rid);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && !(userIds.contains(rs.getInt(1)) && eventIds.contains(rs.getInt(2)))) {
                            c.rollback();
                            System.out.println("ABORTING CLEANUP: registration " + rid
                                    + " is not purely test data. Test records left in place.");
                            return;
                        }
                    }
                }
            }
            System.out.println("Test registration IDs: " + regIds);
            int a = 0;
            int r = 0;
            int e = 0;
            int u = 0;
            for (int rid : regIds) {
                a += execId(c, "DELETE FROM Attendance WHERE registration_id = ?", rid);
            }
            for (int rid : regIds) {
                r += execId(c, "DELETE FROM Registrations WHERE registration_id = ?", rid);
            }
            for (int id : eventIds) {
                e += execId(c, "DELETE FROM Events WHERE event_id = ? AND event_name LIKE 'IT-TEST " + tag + "%'", id);
            }
            for (int id : userIds) {
                u += execId(c, "DELETE FROM users WHERE user_id = ? AND email LIKE '" + tag + "\\_%'", id);
            }
            c.commit();
            System.out.println("Deleted: attendance=" + a + " registrations=" + r + " events=" + e + " users=" + u);
        } catch (SQLException ex) {
            System.out.println("CLEANUP ERROR (" + SqlExceptionTranslator.translate(ex, "test cleanup").getMessage()
                    + "). Test records may remain; IDs listed above.");
        }
    }

    private static void collectRegs(Connection c, String col, int id, List<Integer> out) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT registration_id FROM Registrations WHERE " + col
                + " = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (!out.contains(rs.getInt(1))) {
                        out.add(rs.getInt(1));
                    }
                }
            }
        }
    }

    private static int execId(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
