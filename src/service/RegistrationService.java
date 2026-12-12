package service;

import dao.RegistrationDAO;
import dto.AttendanceDTO;
import dto.RegistrationDTO;
import model.Attendance;
import model.Registration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Business rules for registration and attendance (Module 3)
public class RegistrationService {

    private static final String STATUS_REGISTERED = "REGISTERED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String ATTENDANCE_PRESENT = "PRESENT";
    private static final String ATTENDANCE_ABSENT = "ABSENT";

    private final RegistrationDAO dao;

    public RegistrationService() {
        this.dao = new RegistrationDAO();
    }

    public RegistrationService(RegistrationDAO dao) {
        this.dao = dao;
    }

    // Registers a user for an event (no duplicate registrations)
    public String registerForEvent(int userId, int eventId) throws SQLException {
        Registration existing = dao.getRegistration(userId, eventId);

        if (existing != null) {
            if (STATUS_REGISTERED.equals(existing.getStatus())) {
                return "User " + userId + " is already registered for event " + eventId + ".";
            }
            // It was cancelled before, so register again
            dao.updateStatus(existing.getRegistrationId(), STATUS_REGISTERED);
            return "Registered again! Registration ID: " + existing.getRegistrationId();
        }

        Registration r = new Registration(userId, eventId, LocalDate.now(), STATUS_REGISTERED);
        int newId = dao.addRegistration(r);
        return "Registered successfully! Registration ID: " + newId;
    }

    public List<RegistrationDTO> getAllRegistrations() throws SQLException {
        return toRegistrationDTOList(dao.getAllRegistrations());
    }

    public List<RegistrationDTO> getRegistrationsByEvent(int eventId) throws SQLException {
        return toRegistrationDTOList(dao.getRegistrationsByEvent(eventId));
    }

    // Cancels a registration
    public String cancelRegistration(int registrationId) throws SQLException {
        Registration r = dao.getRegistrationById(registrationId);

        if (r == null) {
            return "No registration found with ID " + registrationId + ".";
        }
        if (STATUS_CANCELLED.equals(r.getStatus())) {
            return "This registration is already cancelled.";
        }
        dao.updateStatus(registrationId, STATUS_CANCELLED);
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
        if (STATUS_CANCELLED.equals(r.getStatus())) {
            return "Cannot mark attendance: this registration is cancelled.";
        }

        String status = present ? ATTENDANCE_PRESENT : ATTENDANCE_ABSENT;
        dao.markAttendance(new Attendance(registrationId, status));
        return "Attendance marked as " + status + " for registration " + registrationId + ".";
    }

    public List<AttendanceDTO> getAttendanceByEvent(int eventId) throws SQLException {
        List<Attendance> attendanceList = dao.getAttendanceByEvent(eventId);
        List<AttendanceDTO> dtoList = new ArrayList<>();
        if (attendanceList != null) {
            for (Attendance a : attendanceList) {
                dtoList.add(new AttendanceDTO(a.getRegistrationId(), a.getStatus()));
            }
        }
        return dtoList;
    }

    private List<RegistrationDTO> toRegistrationDTOList(List<Registration> registrations) {
        List<RegistrationDTO> dtoList = new ArrayList<>();
        if (registrations != null) {
            for (Registration r : registrations) {
                dtoList.add(new RegistrationDTO(
                        r.getRegistrationId(),
                        r.getUserId(),
                        r.getEventId(),
                        r.getRegistrationDate(),
                        r.getStatus()
                ));
            }
        }
        return dtoList;
    }
}
