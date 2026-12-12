package dto;

import java.time.LocalDate;

/**
 * Data Transfer Object for transferring Registration data between
 * the Console layer (RegistrationConsole) and Service layer (RegistrationService).
 */
public class RegistrationDTO {

    private int registrationId;
    private int userId;
    private int eventId;
    private LocalDate registrationDate;
    private String status;

    public RegistrationDTO() {
    }

    public RegistrationDTO(int registrationId, int userId, int eventId, LocalDate registrationDate, String status) {
        this.registrationId = registrationId;
        this.userId = userId;
        this.eventId = eventId;
        this.registrationDate = registrationDate;
        this.status = status;
    }

    public int getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(int registrationId) {
        this.registrationId = registrationId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDate registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Registration ID: " + registrationId
                + " | User ID: " + userId
                + " | Event ID: " + eventId
                + " | Date: " + registrationDate
                + " | Status: " + status;
    }
}
