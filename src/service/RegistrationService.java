package service;

import dao.EventDAO;
import dao.RegistrationDAO;
import dao.UserDAO;
import database.DBConnection;
import dto.AttendanceDTO;
import dto.RegistrationDTO;
import exception.DuplicateRegistrationException;
import exception.EmsException;
import exception.ErrorLogger;
import exception.ResourceNotFoundException;
import exception.SqlExceptionTranslator;
import model.Attendance;
import model.Event;
import model.Registration;
import validation.AttendanceValidator;
import validation.EventValidator;
import validation.RegistrationValidator;
import validation.UserValidator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Business rules for registration and attendance (Modules 3 and 4)
public class RegistrationService {

    private static final String STATUS_REGISTERED = RegistrationValidator.REGISTERED;
    private static final String STATUS_CANCELLED = RegistrationValidator.CANCELLED;

    private final RegistrationDAO dao;
    private final UserValidator userValidator;
    private final EventValidator eventValidator;

    public RegistrationService() {
        this(new RegistrationDAO());
    }

    public RegistrationService(RegistrationDAO dao) {
        this(dao, new UserDAO(), new EventDAO());
    }

    public RegistrationService(RegistrationDAO dao, UserDAO userDAO, EventDAO eventDAO) {
        this.dao = dao;
        this.userValidator = new UserValidator(userDAO);
        this.eventValidator = new EventValidator(eventDAO, userDAO);
    }

    /**
     * Registers a user for an event. The capacity check, duplicate check and insert
     * run in ONE transaction, with the event row locked, so two people cannot take the last seat.
     *
     * @throws DuplicateRegistrationException if the user is already registered
     * @throws exception.EventCapacityException if the event is full
     * @throws ResourceNotFoundException      if the user or event does not exist
     * @throws exception.ValidationException  if the event is cancelled, completed or in the past
     */
    public String registerForEvent(int userId, int eventId) throws EmsException {
        UserValidator.validateUserId(userId);
        EventValidator.validateEventId(eventId);
        userValidator.requireUserExists(userId);

        try (Connection con = DBConnection.getInstance().openConnection()) {
            con.setAutoCommit(false);
            try {
                Event event = dao.lockEvent(con, eventId);
                if (event == null) {
                    throw new ResourceNotFoundException("Event ID does not exist.");
                }
                RegistrationValidator.validateEventIsOpen(event.getStatus(), event.getEventDate());
                Registration existing = dao.getRegistration(con, userId, eventId);
                int active = dao.countActiveRegistrations(con, eventId);

                RegistrationValidator.validateCanRegister(existing, active, event.getCapacity());

                String message;
                if (existing != null) {
                    // It was cancelled before, so register again
                    dao.updateStatus(con, existing.getRegistrationId(), STATUS_REGISTERED);
                    message = "Registered again! Registration ID: " + existing.getRegistrationId();
                } else {
                    int newId = dao.addRegistration(con,
                            new Registration(userId, eventId, LocalDate.now(), STATUS_REGISTERED));
                    message = "Registered successfully! Registration ID: " + newId;
                }
                con.commit();
                return message;
            } catch (SQLException | EmsException | RuntimeException e) {
                rollbackQuietly(con);
                throw e;
            }
        } catch (SQLException e) {
            if (SqlExceptionTranslator.isDuplicateKey(e)) {
                ErrorLogger.log("Duplicate registration on insert", e);
                throw new DuplicateRegistrationException("You are already registered for this event.", e);
            }
            throw SqlExceptionTranslator.translate(e, "Registering user " + userId + " for event " + eventId);
        }
    }

    public List<RegistrationDTO> getAllRegistrations() throws EmsException {
        try {
            return toRegistrationDTOList(dao.getAllRegistrations());
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing registrations");
        }
    }

    public List<RegistrationDTO> getRegistrationsByEvent(int eventId) throws EmsException {
        eventValidator.requireEventExists(eventId);
        try {
            return toRegistrationDTOList(dao.getRegistrationsByEvent(eventId));
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing registrations for event " + eventId);
        }
    }

    public List<RegistrationDTO> getRegistrationsByUser(int userId) throws EmsException {
        try {
            return toRegistrationDTOList(dao.getRegistrationsByUser(userId));
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing registrations for user " + userId);
        }
    }

    // Used to check who owns a registration before cancelling or marking it
    public RegistrationDTO getRegistrationById(int registrationId) throws EmsException {
        RegistrationValidator.validateRegistrationId(registrationId);
        try {
            Registration r = dao.getRegistrationById(registrationId);
            if (r == null) {
                throw new ResourceNotFoundException("Registration not found. Please enter a valid registration ID.");
            }
            return new RegistrationDTO(r.getRegistrationId(), r.getUserId(), r.getEventId(),
                    r.getRegistrationDate(), r.getStatus());
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Finding registration " + registrationId);
        }
    }

    // Cancels a registration
    public String cancelRegistration(int registrationId) throws EmsException {
        RegistrationValidator.validateRegistrationId(registrationId);
        try {
            Registration r = dao.getRegistrationById(registrationId);
            RegistrationValidator.validateCanCancel(r);
            dao.updateStatus(registrationId, RegistrationValidator.validateStatus(STATUS_CANCELLED));
            return "Registration " + registrationId + " cancelled.";
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Cancelling registration " + registrationId);
        }
    }

    // Returns REGISTERED, CANCELLED or NOT REGISTERED
    public String checkStatus(int userId, int eventId) throws EmsException {
        userValidator.requireUserExists(userId);
        eventValidator.requireEventExists(eventId);
        try {
            Registration r = dao.getRegistration(userId, eventId);
            return r == null ? "NOT REGISTERED" : r.getStatus();
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Checking registration status");
        }
    }

    /**
     * Marks attendance for a registration.
     *
     * @param status PRESENT or ABSENT (case-insensitive)
     */
    public String markAttendance(int registrationId, String status) throws EmsException {
        RegistrationValidator.validateRegistrationId(registrationId);
        String normalised = AttendanceValidator.validateStatus(status);
        try {
            Registration r = dao.getRegistrationById(registrationId);
            AttendanceValidator.validateRegistrationCanReceiveAttendance(r);
            AttendanceValidator.validateNotDuplicate(dao.getAttendanceByRegistration(registrationId), normalised);

            dao.markAttendance(new Attendance(registrationId, normalised));
            return "Attendance marked as " + normalised + " for registration " + registrationId + ".";
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Marking attendance for registration " + registrationId);
        }
    }

    // Kept for backward compatibility
    public String markAttendance(int registrationId, boolean present) throws EmsException {
        return markAttendance(registrationId,
                present ? AttendanceValidator.PRESENT : AttendanceValidator.ABSENT);
    }

    public List<AttendanceDTO> getAttendanceByEvent(int eventId) throws EmsException {
        eventValidator.requireEventExists(eventId);
        try {
            List<Attendance> attendanceList = dao.getAttendanceByEvent(eventId);
            List<AttendanceDTO> dtoList = new ArrayList<>();
            if (attendanceList != null) {
                for (Attendance a : attendanceList) {
                    dtoList.add(new AttendanceDTO(a.getRegistrationId(), a.getStatus()));
                }
            }
            return dtoList;
        } catch (SQLException e) {
            throw SqlExceptionTranslator.translate(e, "Listing attendance for event " + eventId);
        }
    }

    private void rollbackQuietly(Connection con) {
        try {
            con.rollback();
        } catch (SQLException rollbackError) {
            ErrorLogger.log("Rollback failed", rollbackError);
        }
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
