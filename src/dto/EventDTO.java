package dto;

import util.DateUtil;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;

/**
 * Data Transfer Object for transferring Event data between
 * the Console layer (EventConsole) and Service layer (EventService).
 */
public class EventDTO implements Comparable<EventDTO> {

    private int eventId;
    private int organizerId;
    private int categoryId;
    private String eventName;
    private String description;
    private LocalDate eventDate;
    private String venue;
    private int capacity;
    private String status;

    public EventDTO() {
    }

    public EventDTO(int organizerId, int categoryId, String eventName, String description,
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

    public EventDTO(int eventId, int organizerId, int categoryId, String eventName, String description,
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

    @Override
    public int compareTo(EventDTO other) {
        Objects.requireNonNull(other, "Cannot compare EventDTO to null");
        int dateCmp = Comparator.nullsLast(LocalDate::compareTo).compare(this.eventDate, other.eventDate);
        if (dateCmp != 0) {
            return dateCmp;
        }
        return Integer.compare(this.eventId, other.eventId);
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

    @Override
    public String toString() {
        return "Event [" +
                "ID=" + eventId +
                ", Name='" + eventName + '\'' +
                ", Date=" + DateUtil.formatDate(eventDate) +
                ", Venue='" + venue + '\'' +
                ", Capacity=" + capacity +
                ", CategoryId=" + categoryId +
                ", OrganizerId=" + organizerId +
                ", Status='" + status + '\'' +
                ']';
    }
}
