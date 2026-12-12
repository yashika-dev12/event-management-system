package dto;

/**
 * Data Transfer Object for transferring Attendance data between
 * the Console layer and Service layer without exposing internal attendanceId primary keys.
 */
public class AttendanceDTO {

    private int registrationId;
    private String status;

    public AttendanceDTO() {
    }

    public AttendanceDTO(int registrationId, String status) {
        this.registrationId = registrationId;
        this.status = status;
    }

    public int getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(int registrationId) {
        this.registrationId = registrationId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Registration ID: " + registrationId + " | Attendance: " + status;
    }
}
