package model;

// Model class for the attendance of one registration (Module 3)
public class Attendance {

    private int attendanceId;
    private int registrationId;
    private String status; // PRESENT or ABSENT

    public Attendance() {
    }

    public Attendance(int registrationId, String status) {
        this.registrationId = registrationId;
        this.status = status;
    }

    public int getAttendanceId() {
        return attendanceId;
    }

    public void setAttendanceId(int attendanceId) {
        this.attendanceId = attendanceId;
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
