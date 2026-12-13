package test;

import console.EventConsole;
import dto.UserDTO;
import security.Session;
import dao.EventDAO;
import model.Event;
import service.EventService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Temporary standalone test runner for Module 2 (Event Management).
 *
 * Allows testing all menu features, user prompts, and validations immediately
 * in the console without needing MySQL installed or running.
 * 
 * Uses an in-memory Mock DAO that simulates database operations.
 */
public class MockTestRunner {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   EVENT MANAGEMENT MODULE - STANDALONE MOCK TEST ");
        System.out.println("   (Running in-memory without requiring MySQL)    ");
        System.out.println("==================================================");

        // 1. Initialize Mock DAO with sample in-memory data
        EventDAO mockDAO = new MockEventDAO();

        // 2. Pass Mock DAO into EventService (Dependency Injection)
        EventService mockService = new EventService(mockDAO, new MockUserDAO(), new MockRegistrationDAO());

        // 3. Pass EventService into EventConsole
        EventConsole console = new EventConsole(mockService);

        // 4. Run the interactive console menu
        Session.login(new UserDTO(1, "Test Admin", "admin@example.com", "ADMIN"));
        console.showEventMenu();
    }

    /** In-memory users: IDs 1 and 2 are ORGANISERs, ID 3 is a PARTICIPANT. */
    static class MockUserDAO extends dao.UserDAO {
        @Override
        public model.User viewUser(int userId) {
            switch (userId) {
                case 1: return new model.User(1, "Organiser One", "org1@example.com", "x", "ORGANISER");
                case 2: return new model.User(2, "Organiser Two", "org2@example.com", "x", "ORGANISER");
                case 3: return new model.User(3, "Participant", "p@example.com", "x", "PARTICIPANT");
                default: return null;
            }
        }
    }

    /** No registrations are held in memory. */
    static class MockRegistrationDAO extends dao.RegistrationDAO {
        @Override
        public int countActiveRegistrations(int eventId) {
            return 0;
        }
    }

    /**
     * In-memory implementation of EventDAO for standalone testing.
     */
    static class MockEventDAO extends EventDAO {

        private final List<Event> mockEvents = new ArrayList<>();
        private final Map<Integer, String> mockCategories = new LinkedHashMap<>();
        private int nextEventId = 101;

        public MockEventDAO() {
            // Seed sample categories
            mockCategories.put(1, "Technical Workshop");
            mockCategories.put(2, "Cultural Fest");
            mockCategories.put(3, "Coding Hackathon");
            mockCategories.put(4, "Guest Lecture");

            // Seed sample events
            // Event 101: Has simulated registrations (will trigger FK block on deletion)
            mockEvents.add(new Event(
                    nextEventId++,
                    1, // organizerId
                    3, // categoryId
                    "HackChitkara 2026",
                    "Annual 24-Hour Inter-College Hackathon",
                    LocalDate.now().plusDays(20),
                    "Newton Block Auditorium",
                    200,
                    "UPCOMING"
            ));

            // Event 102: Regular unlinked event (can be updated or deleted freely)
            mockEvents.add(new Event(
                    nextEventId++,
                    2, // organizerId
                    1, // categoryId
                    "Cloud Computing Bootcamp",
                    "Hands-on workshop on AWS and Docker containers",
                    LocalDate.now().plusDays(40),
                    "Computer Lab 4",
                    60,
                    "UPCOMING"
            ));
        }

        @Override
        public boolean createEvent(Event event) throws SQLException {
            event.setEventId(nextEventId++);
            mockEvents.add(event);
            return true;
        }

        @Override
        public List<Event> getAllEvents() throws SQLException {
            return new ArrayList<>(mockEvents);
        }

        @Override
        public Event getEventById(int eventId) throws SQLException {
            for (Event e : mockEvents) {
                if (e.getEventId() == eventId) {
                    return e;
                }
            }
            return null;
        }

        @Override
        public boolean updateEvent(Event event) throws SQLException {
            for (int i = 0; i < mockEvents.size(); i++) {
                if (mockEvents.get(i).getEventId() == event.getEventId()) {
                    mockEvents.set(i, event);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteEvent(int eventId) throws SQLException {
            // Simulate FK constraint on Event 101 (has active registrations)
            if (eventId == 101) {
                throw new SQLException(
                        "Cannot delete or update a parent row: a foreign key constraint fails",
                        "23000",
                        1451 // MySQL error code ER_ROW_IS_REFERENCED_2
                );
            }

            return mockEvents.removeIf(e -> e.getEventId() == eventId);
        }

        @Override
        public boolean categoryExists(int categoryId) throws SQLException {
            return mockCategories.containsKey(categoryId);
        }

        @Override
        public Map<Integer, String> getAllCategories() throws SQLException {
            return new LinkedHashMap<>(mockCategories);
        }
    }
}
