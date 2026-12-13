package console;

import dto.EventDTO;
import security.AccessControl;
import security.Session;
import service.EventService;
import validation.EventValidator;
import util.DateUtil;

import exception.ErrorHandler;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Console user interface for Module 2: Event Management.
 * Provides a menu-driven console system for authorized Organizers and Admins.
 *
 * Interacts with EventService via EventDTO and ConsoleInput for robust input handling.
 */
public class EventConsole {

    private final EventService eventService;

    /**
     * Default constructor initializing with default EventService.
     */
    public EventConsole() {
        this.eventService = new EventService();
    }

    /**
     * Constructor allowing dependency injection of EventService.
     *
     * @param eventService The EventService instance to use
     */
    public EventConsole(EventService eventService) {
        this.eventService = eventService;
    }

    /**
     * Entry point for the Event Management Module.
     * Called by Member 4 from Main.java.
     */
    public void showEventMenu() {
        if (!Session.isLoggedIn()) {
            System.out.println(">> Please log in first (run Main).");
            return;
        }

        while (true) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("          EVENT MANAGEMENT          ");
            System.out.println("====================================");

            // Only show what the logged-in role is allowed to do
            List<String> options = new ArrayList<>();
            if (AccessControl.canCreateEvents()) {
                options.add("Create New Event");
            }
            options.add("View All Events");
            options.add("Search Event by ID");
            if (AccessControl.canCreateEvents()) {
                options.add("Update Event Details");
                options.add("Delete Event");
            }
            options.add("View Event Categories");
            options.add("Return to Main Menu");

            switch (ConsoleInput.readOption(options)) {
                case "Create New Event":
                    handleCreateEvent();
                    break;
                case "View All Events":
                    handleViewAllEvents();
                    break;
                case "Search Event by ID":
                    handleSearchEventById();
                    break;
                case "Update Event Details":
                    handleUpdateEvent();
                    break;
                case "Delete Event":
                    handleDeleteEvent();
                    break;
                case "View Event Categories":
                    handleViewCategories();
                    break;
                default:
                    System.out.println("\nReturning to Main Menu...");
                    return;
            }
        }
    }

    // =========================================================================
    // 1. CREATE NEW EVENT
    // =========================================================================

    private void handleCreateEvent() {
        System.out.println("\n------------------------------------");
        System.out.println("         CREATE NEW EVENT           ");
        System.out.println("------------------------------------");

        try {
            // Show available categories as a helper
            displayCategoriesHelper();

            String name = ConsoleInput.readValidated("Enter Event Name: ", EventValidator::validateName);
            String description = ConsoleInput.readValidated("Enter Description: ", EventValidator::validateDescription);
            LocalDate date = ConsoleInput.readDate("Enter Event Date (DD-MM-YYYY): ", EventValidator::validateNewEventDate);
            String venue = ConsoleInput.readValidated("Enter Venue: ", EventValidator::validateVenue);
            int capacity = ConsoleInput.readPositiveInt("Enter Maximum Capacity: ", "Event capacity must be greater than zero.");
            int categoryId = ConsoleInput.readPositiveInt("Enter Category ID: ", "Invalid category ID.", eventService::checkCategory);
            // An organiser always creates events in their own name; only an admin chooses
            int organizerId = AccessControl.isAdmin()
                    ? ConsoleInput.readPositiveInt("Enter Organizer ID: ", "Organiser ID does not exist or is not an organiser.", eventService::checkOrganiser)
                    : Session.getUserId();
            String status = "UPCOMING"; // Default initial status for newly scheduled events

            // Summary confirmation
            System.out.println("\n--- Event Summary to Confirm ---");
            System.out.println("Name         : " + name);
            System.out.println("Description  : " + description);
            System.out.println("Date         : " + DateUtil.formatDate(date));
            System.out.println("Venue        : " + venue);
            System.out.println("Capacity     : " + capacity);
            System.out.println("Category ID  : " + categoryId);
            System.out.println("Organizer ID : " + organizerId);
            System.out.println("Status       : " + status);
            System.out.println("---------------------------------");

            boolean confirm = ConsoleInput.readConfirmation("Do you want to save this event?");
            if (!confirm) {
                System.out.println(">> Event creation cancelled by user.");
                return;
            }

            EventDTO newEvent = new EventDTO(organizerId, categoryId, name, description, date, venue, capacity, status);
            boolean success = eventService.createEvent(newEvent);

            if (success) {
                System.out.println(">> SUCCESS: Event created and scheduled successfully!");
            } else {
                System.out.println(">> FAILED: Could not create event. Please check inputs and try again.");
            }

        } catch (Exception e) {
            handleException(e, ">> Database Error: ");
        }
    }

    // =========================================================================
    // 2. VIEW ALL EVENTS
    // =========================================================================

    private void handleViewAllEvents() {
        System.out.println("\n-----------------------------------------------------------------------------------------------------------------");
        System.out.println("                                               ALL AVAILABLE EVENTS                                              ");
        System.out.println("-----------------------------------------------------------------------------------------------------------------");

        try {
            List<EventDTO> events = eventService.viewAllEvents();

            if (events == null || events.isEmpty()) {
                System.out.println(">> No events found in the system.");
                return;
            }

            // Print table header
            System.out.printf("%-6s | %-25s | %-12s | %-20s | %-10s | %-8s | %-10s%n",
                    "ID", "Event Name", "Date", "Venue", "Category", "Capacity", "Status");
            System.out.println("-------+---------------------------+--------------+----------------------+------------+----------+-----------");

            // Print rows
            for (EventDTO e : events) {
                String formattedDate = DateUtil.formatDate(e.getEventDate());
                String truncatedName = truncate(e.getEventName(), 25);
                String truncatedVenue = truncate(e.getVenue(), 20);

                System.out.printf("%-6d | %-25s | %-12s | %-20s | %-10d | %-8d | %-10s%n",
                        e.getEventId(),
                        truncatedName,
                        formattedDate,
                        truncatedVenue,
                        e.getCategoryId(),
                        e.getCapacity(),
                        e.getStatus());
            }
            System.out.println("-----------------------------------------------------------------------------------------------------------------");
            System.out.println("Total Events: " + events.size());

        } catch (Exception e) {
            handleException(e, ">> Database Error: Unable to retrieve events. ");
        }
    }

    // =========================================================================
    // 3. SEARCH EVENT BY ID
    // =========================================================================

    private void handleSearchEventById() {
        System.out.println("\n------------------------------------");
        System.out.println("        SEARCH EVENT BY ID          ");
        System.out.println("------------------------------------");

        int eventId = ConsoleInput.readValidEventId("Enter Event ID to search: ");

        try {
            EventDTO event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
                return;
            }

            displayEventCard(event);

        } catch (Exception e) {
            handleException(e, ">> Database Error: ");
        }
    }

    // =========================================================================
    // 4. UPDATE EVENT DETAILS
    // =========================================================================

    private void handleUpdateEvent() {
        System.out.println("\n------------------------------------");
        System.out.println("       UPDATE EVENT DETAILS         ");
        System.out.println("------------------------------------");

        int eventId = ConsoleInput.readValidEventId("Enter Event ID to update: ");

        try {
            EventDTO event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
                return;
            }

            if (!AccessControl.canManageEvent(event.getOrganizerId())) {
                System.out.println(">> Access denied: you can only update your own events.");
                return;
            }

            System.out.println("\nExisting Details:");
            displayEventCard(event);

            // Submenu for field selection
            System.out.println("\n--- Select Field to Update ---");
            System.out.println("1. Event Name");
            System.out.println("2. Description");
            System.out.println("3. Date");
            System.out.println("4. Venue");
            System.out.println("5. Capacity");
            System.out.println("6. Category");
            System.out.println("7. Status");
            System.out.println("8. Cancel");

            int fieldChoice = ConsoleInput.readMenuChoice("Select field (1-8): ", 1, 8);

            if (fieldChoice == 8) {
                System.out.println(">> Update cancelled.");
                return;
            }

            switch (fieldChoice) {
                case 1:
                    String newName = ConsoleInput.readValidated("Enter new Event Name: ", EventValidator::validateName);
                    event.setEventName(newName);
                    break;
                case 2:
                    String newDesc = ConsoleInput.readValidated("Enter new Description: ", EventValidator::validateDescription);
                    event.setDescription(newDesc);
                    break;
                case 3:
                    LocalDate newDate = ConsoleInput.readDate("Enter new Date (DD-MM-YYYY): ");
                    event.setEventDate(newDate);
                    break;
                case 4:
                    String newVenue = ConsoleInput.readValidated("Enter new Venue: ", EventValidator::validateVenue);
                    event.setVenue(newVenue);
                    break;
                case 5:
                    int newCapacity = ConsoleInput.readPositiveInt("Enter new Capacity: ", "Event capacity must be greater than zero.");
                    event.setCapacity(newCapacity);
                    break;
                case 6:
                    displayCategoriesHelper();
                    int newCategoryId = ConsoleInput.readPositiveInt("Enter new Category ID: ", "Invalid category ID.", eventService::checkCategory);
                    event.setCategoryId(newCategoryId);
                    break;
                case 7:
                    System.out.println("Available Statuses: " + String.join(", ", EventService.VALID_STATUSES));
                    String newStatus = ConsoleInput.readValidated("Enter new Status: ", EventValidator::validateStatus).toUpperCase();
                    event.setStatus(newStatus);
                    break;
            }

            // Display updated view before saving
            System.out.println("\n--- Updated Details Preview ---");
            displayEventCard(event);

            boolean confirm = ConsoleInput.readConfirmation("Do you want to save these changes?");
            if (!confirm) {
                System.out.println(">> Update discarded by user.");
                return;
            }

            boolean success = eventService.updateEvent(event);
            if (success) {
                System.out.println(">> SUCCESS: Event ID " + eventId + " updated successfully!");
            } else {
                System.out.println(">> FAILED: Could not update event. Record may not exist.");
            }

        } catch (Exception e) {
            handleException(e, ">> Database Error: ");
        }
    }

    // =========================================================================
    // 5. DELETE EVENT
    // =========================================================================

    private void handleDeleteEvent() {
        System.out.println("\n------------------------------------");
        System.out.println("           DELETE EVENT             ");
        System.out.println("------------------------------------");

        int eventId = ConsoleInput.readValidEventId("Enter Event ID to delete: ");

        try {
            EventDTO event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
                return;
            }

            if (!AccessControl.canManageEvent(event.getOrganizerId())) {
                System.out.println(">> Access denied: you can only delete your own events.");
                return;
            }

            System.out.println("\nEvent to be deleted:");
            displayEventCard(event);

            System.out.println("WARNING: Deleting an event is a permanent action.");
            boolean confirm = ConsoleInput.readConfirmation("Are you sure you want to delete this event?");

            if (!confirm) {
                System.out.println(">> Event deletion cancelled by user.");
                return;
            }

            boolean success = eventService.deleteEvent(eventId);

            if (success) {
                System.out.println(">> SUCCESS: Event ID " + eventId + " was permanently deleted.");
            } else {
                System.out.println(">> FAILED: Event could not be deleted (Record may have already been removed).");
            }

        } catch (Exception e) {
            // Handled specifically for foreign key violations in EventService
            handleException(e, ">> Deletion Blocked: ");
        }
    }

    // =========================================================================
    // 6. VIEW EVENT CATEGORIES
    // =========================================================================

    private void handleViewCategories() {
        System.out.println("\n------------------------------------");
        System.out.println("       EVENT CATEGORIES LIST        ");
        System.out.println("------------------------------------");

        try {
            Map<Integer, String> categories = eventService.getAllCategories();

            if (categories == null || categories.isEmpty()) {
                System.out.println(">> No categories found in database.");
                return;
            }

            System.out.printf("%-12s | %-25s%n", "Category ID", "Category Name");
            System.out.println("-------------+--------------------------");

            for (Map.Entry<Integer, String> entry : categories.entrySet()) {
                System.out.printf("%-12d | %-25s%n", entry.getKey(), entry.getValue());
            }
            System.out.println("------------------------------------");
            System.out.println("Total Categories: " + categories.size());

        } catch (Exception e) {
            handleException(e, ">> Database Error: Unable to fetch categories. ");
        }
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    /**
     * Prints full details of an event in a formatted card view.
     */
    private void displayEventCard(EventDTO event) {
        String formattedDate = DateUtil.formatDate(event.getEventDate());

        System.out.println("==============================================");
        System.out.println("               EVENT DETAILS                  ");
        System.out.println("==============================================");
        System.out.printf("  Event ID       : %d%n", event.getEventId());
        System.out.printf("  Event Name     : %s%n", event.getEventName());
        System.out.printf("  Description    : %s%n", event.getDescription());
        System.out.printf("  Date           : %s%n", formattedDate);
        System.out.printf("  Venue          : %s%n", event.getVenue());
        System.out.printf("  Capacity       : %d%n", event.getCapacity());
        System.out.printf("  Category ID    : %d%n", event.getCategoryId());
        System.out.printf("  Organizer ID   : %d%n", event.getOrganizerId());
        System.out.printf("  Status         : %s%n", event.getStatus());
        System.out.println("==============================================");
    }

    /**
     * Centralized exception message printer to avoid repeated catch blocks across handlers.
     */
    private void handleException(Exception e, String ignoredPrefix) {
        ErrorHandler.print(e);
    }

    /**
     * Displays a compact list of categories to help the user choose during creation or update.
     */
    private void displayCategoriesHelper() {
        try {
            Map<Integer, String> categories = eventService.getAllCategories();
            if (categories != null && !categories.isEmpty()) {
                System.out.print("Available Categories: ");
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<Integer, String> entry : categories.entrySet()) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(entry.getKey()).append(" - ").append(entry.getValue());
                }
                System.out.println(sb.toString());
            }
        } catch (Exception e) {
            // Non-critical helper display: the real error surfaces when the category is validated
            exception.ErrorLogger.log("Displaying category helper", e);
        }
    }

    /**
     * Truncates long strings to fit into console table columns.
     */
    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }
}
