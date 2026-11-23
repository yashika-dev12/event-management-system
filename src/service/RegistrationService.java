package service;

import dao.RegistrationDAO;
import model.Attendance;
import model.Registration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

// Business rules for registration and attendance (Module 3)
public class RegistrationService {

    private RegistrationDAO dao = new RegistrationDAO();

    // Registers a user for an event (no duplicate registrations)
    public String registerForEvent(int userId, int eventId) throws SQLException {
        Registration existing = dao.getRegistration(userId, eventId);

        if (existing != null) {
            if (existing.getStatus().equals("REGISTERED")) {
                return "User " + userId + " is already registered for event " + eventId + ".";
            }
            // It was cancelled before, so register again
            dao.updateStatus(existing.getRegistrationId(), "REGISTERED");
            return "Registered again! Registration ID: " + existing.getRegistrationId();
        }

        Registration r = new Registration(userId, eventId, LocalDate.now(), "REGISTERED");
        int newId = dao.addRegistration(r);
        return "Registered successfully! Registration ID: " + newId;
    }

    public List<Registration> getAllRegistrations() throws SQLException {
        return dao.getAllRegistrations();
    }

    public List<Registration> getRegistrationsByEvent(int eventId) throws SQLException {
        return dao.getRegistrationsByEvent(eventId);
    }

    // Cancels a registration
    public String cancelRegistration(int registrationId) throws SQLException {
        Registration r = dao.getRegistrationById(registrationId);

        if (r == null) {
            return "No registration found with ID " + registrationId + ".";
        }
        if (r.getStatus().equals("CANCELLED")) {
            return "This registration is already cancelled.";
        }
        dao.updateStatus(registrationId, "CANCELLED");
        return "Registration " + registrationId + " cancelled.";
    }

    // Returns REGISTERED, CANCELLED or NOT REGISTERED
    public String checkStatus(int userId, int eventId) throws SQLException {
        Registration r = dao.getRegistration(userId, eventId);
        if (r == null) {
            return "NOT REGISTERED";
        }
        return r.getStatus();
    }

    // Marks a registered participant as PRESENT or ABSENT
    public String markAttendance(int registrationId, boolean present) throws SQLException {
        Registration r = dao.getRegistrationById(registrationId);

        if (r == null) {
            return "No registration found with ID " + registrationId + ".";
        }
        if (r.getStatus().equals("CANCELLED")) {
            return "Cannot mark attendance: this registration is cancelled.";
        }

        String status = present ? "PRESENT" : "ABSENT";
        dao.markAttendance(new Attendance(registrationId, status));
        return "Attendance marked as " + status + " for registration " + registrationId + ".";
    }

    public List<Attendance> getAttendanceByEvent(int eventId) throws SQLException {
        return dao.getAttendanceByEvent(eventId);
    }
}
