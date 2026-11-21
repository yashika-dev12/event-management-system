package model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing an Event in the Event Management System.
 * Belongs to Module 2 (Event Management).
 * 
 * Encapsulates all attributes and state of a college event or workshop.
 */
public class Event {

    private int eventId;
    private int organizerId;
    private int categoryId;
    private String eventName;
    private String description;
    private LocalDate eventDate;
    private String venue;
    private int capacity;
    private String status;

    // Default formatter for displaying dates in DD-MM-YYYY format
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    /**
     * Default constructor.
     */
    public Event() {
    }

    /**
     * Parameterized constructor for creating a new Event (before eventId is assigned by MySQL Auto-Increment).
     *
     * @param organizerId ID of the user organizing the event
     * @param categoryId  ID of the event category
     * @param eventName   Name or title of the event
     * @param description Detailed description of the event
     * @param eventDate   Date on which the event takes place
     * @param venue       Location or venue of the event
     * @param capacity    Maximum number of participants allowed
     * @param status      Status of the event (e.g., UPCOMING, ONGOING, COMPLETED, CANCELLED)
     */
    public Event(int organizerId, int categoryId, String eventName, String description,
                 LocalDate eventDate, String venue, int capacity, String status) {
        this.organizerId = organizerId;
        this.categoryId = categoryId;
        this.eventName = eventName;
        this.description = description;
        this.eventDate = eventDate;
        this.venue = venue;
        this.capacity = capacity;
        this.status = status;
    }

    /**
     * Full parameterized constructor (typically used when retrieving existing records from MySQL).
     *
     * @param eventId     Unique primary key of the event
     * @param organizerId ID of the user organizing the event
     * @param categoryId  ID of the event category
     * @param eventName   Name or title of the event
     * @param description Detailed description of the event
     * @param eventDate   Date on which the event takes place
     * @param venue       Location or venue of the event
     * @param capacity    Maximum number of participants allowed
     * @param status      Status of the event
     */
    public Event(int eventId, int organizerId, int categoryId, String eventName, String description,
                 LocalDate eventDate, String venue, int capacity, String status) {
        this.eventId = eventId;
        this.organizerId = organizerId;
        this.categoryId = categoryId;
        this.eventName = eventName;
        this.description = description;
        this.eventDate = eventDate;
        this.venue = venue;
        this.capacity = capacity;
        this.status = status;
    }

    // ================= Getters and Setters =================

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public int getOrganizerId() {
        return organizerId;
    }

    public void setOrganizerId(int organizerId) {
        this.organizerId = organizerId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * Returns a clean, readable string representation of the Event.
     */
    @Override
    public String toString() {
        String formattedDate = (eventDate != null) ? eventDate.format(DATE_FORMATTER) : "N/A";
        return "Event [" +
                "ID=" + eventId +
                ", Name='" + eventName + '\'' +
                ", Date=" + formattedDate +
                ", Venue='" + venue + '\'' +
                ", Capacity=" + capacity +
                ", CategoryId=" + categoryId +
                ", OrganizerId=" + organizerId +
                ", Status='" + status + '\'' +
                ']';
    }
}
