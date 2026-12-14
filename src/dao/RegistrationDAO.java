package dao;

import database.DBConnection;
import model.Attendance;
import model.Event;
import model.Registration;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// All JDBC queries for the Registrations and Attendance tables (Module 3)
public class RegistrationDAO {

    // Saves a new registration and returns its new ID (or -1 if it failed)
    public int addRegistration(Registration r) throws SQLException {
        String sql = "INSERT INTO Registrations (user_id, event_id, registration_date, status) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUserId());
            ps.setInt(2, r.getEventId());
            ps.setDate(3, Date.valueOf(r.getRegistrationDate()));
            ps.setString(4, r.getStatus());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    // Returns every registration
    public List<Registration> getAllRegistrations() throws SQLException {
        String sql = "SELECT * FROM Registrations ORDER BY registration_id";
        List<Registration> list = new ArrayList<>();
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(readRegistration(rs));
            }
        }
        return list;
    }

    // Returns all registrations of one user
    public List<Registration> getRegistrationsByUser(int userId) throws SQLException {
        String sql = "SELECT * FROM Registrations WHERE user_id = ? ORDER BY registration_id";
        List<Registration> list = new ArrayList<>();
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readRegistration(rs));
                }
            }
        }
        return list;
    }

    // Returns all registrations for one event
    public List<Registration> getRegistrationsByEvent(int eventId) throws SQLException {
        String sql = "SELECT * FROM Registrations WHERE event_id = ? ORDER BY registration_id";
        List<Registration> list = new ArrayList<>();
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readRegistration(rs));
                }
            }
        }
        return list;
    }

    // Finds a registration by its ID (null if not found)
    public Registration getRegistrationById(int registrationId) throws SQLException {
        String sql = "SELECT * FROM Registrations WHERE registration_id = ?";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, registrationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRegistration(rs);
                }
            }
        }
        return null;
    }

    // Finds the registration of a user for an event (null if not found)
    public Registration getRegistration(int userId, int eventId) throws SQLException {
        String sql = "SELECT * FROM Registrations WHERE user_id = ? AND event_id = ?";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRegistration(rs);
                }
            }
        }
        return null;
    }

    // Changes the status of a registration (REGISTERED / CANCELLED)
    public boolean updateStatus(int registrationId, String status) throws SQLException {
        String sql = "UPDATE Registrations SET status = ? WHERE registration_id = ?";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, registrationId);
            return ps.executeUpdate() > 0;
        }
    }

    // Saves attendance; if it was already marked, the old value is replaced
    public boolean markAttendance(Attendance a) throws SQLException {
        String sql = "INSERT INTO Attendance (registration_id, status) VALUES (?, ?) "
                   + "AS new_val ON DUPLICATE KEY UPDATE status = new_val.status";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, a.getRegistrationId());
            ps.setString(2, a.getStatus());
            return ps.executeUpdate() > 0;
        }
    }

    // Returns the attendance list for one event
    public List<Attendance> getAttendanceByEvent(int eventId) throws SQLException {
        String sql = "SELECT a.* FROM Attendance a "
                   + "JOIN Registrations r ON a.registration_id = r.registration_id "
                   + "WHERE r.event_id = ? ORDER BY a.registration_id";
        List<Attendance> list = new ArrayList<>();
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(readAttendance(rs));
                }
            }
        }
        return list;
    }

    // ---- Connection-based methods: used by the service inside a single JDBC transaction ----

    // Locks the event row (SELECT ... FOR UPDATE) so concurrent registrations are serialised.
    // Returns the event's capacity, status and date, or null if the event does not exist.
    public Event lockEvent(Connection con, int eventId) throws SQLException {
        String sql = "SELECT capacity, status, event_date FROM Events WHERE event_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Event event = new Event();
                    event.setEventId(eventId);
                    event.setCapacity(rs.getInt("capacity"));
                    event.setStatus(rs.getString("status"));
                    event.setEventDate(rs.getDate("event_date").toLocalDate());
                    return event;
                }
            }
        }
        return null;
    }

    // Number of non-cancelled registrations for an event
    public int countActiveRegistrations(Connection con, int eventId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Registrations WHERE event_id = ? AND status = 'REGISTERED'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countActiveRegistrations(int eventId) throws SQLException {
        try (Connection con = DBConnection.getInstance().openConnection()) {
            return countActiveRegistrations(con, eventId);
        }
    }

    public Registration getRegistration(Connection con, int userId, int eventId) throws SQLException {
        String sql = "SELECT * FROM Registrations WHERE user_id = ? AND event_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readRegistration(rs);
                }
            }
        }
        return null;
    }

    public int addRegistration(Connection con, Registration r) throws SQLException {
        String sql = "INSERT INTO Registrations (user_id, event_id, registration_date, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUserId());
            ps.setInt(2, r.getEventId());
            ps.setDate(3, Date.valueOf(r.getRegistrationDate()));
            ps.setString(4, r.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    public boolean updateStatus(Connection con, int registrationId, String status) throws SQLException {
        String sql = "UPDATE Registrations SET status = ?, registration_date = ? WHERE registration_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setDate(2, Date.valueOf(java.time.LocalDate.now()));
            ps.setInt(3, registrationId);
            return ps.executeUpdate() > 0;
        }
    }

    // Returns the attendance record of a registration (null if not marked yet)
    public Attendance getAttendanceByRegistration(int registrationId) throws SQLException {
        String sql = "SELECT * FROM Attendance WHERE registration_id = ?";
        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, registrationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readAttendance(rs);
                }
            }
        }
        return null;
    }

    // Helper: turns one row of the result into a Registration object
    private Registration readRegistration(ResultSet rs) throws SQLException {
        Registration r = new Registration();
        r.setRegistrationId(rs.getInt("registration_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setEventId(rs.getInt("event_id"));
        Date regDate = rs.getDate("registration_date");
        if (regDate != null) {
            r.setRegistrationDate(regDate.toLocalDate());
        }
        r.setStatus(rs.getString("status"));
        return r;
    }

    // Helper: turns one row of the result into an Attendance object
    private Attendance readAttendance(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setAttendanceId(rs.getInt("attendance_id"));
        a.setRegistrationId(rs.getInt("registration_id"));
        a.setStatus(rs.getString("status"));
        return a;
    }
}
