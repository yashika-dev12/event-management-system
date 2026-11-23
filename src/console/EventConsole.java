package console;

import model.Event;
import service.EventService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Console user interface for Module 2: Event Management.
 * Provides a menu-driven console system for authorized Organizers and Admins.
 * 
 * Interacts with EventService for business logic and ConsoleInput for robust input handling.
 */
public class EventConsole {

    private final EventService eventService;
    private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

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
        boolean exitModule = false;

        while (!exitModule) {
            System.out.println();
            System.out.println("====================================");
            System.out.println("          EVENT MANAGEMENT          ");
            System.out.println("====================================");
            System.out.println("1. Create New Event");
            System.out.println("2. View All Events");
            System.out.println("3. Search Event by ID");
            System.out.println("4. Update Event Details");
            System.out.println("5. Delete Event");
            System.out.println("6. View Event Categories");
            System.out.println("7. Return to Main Menu");
            System.out.println("====================================");

            int choice = ConsoleInput.readMenuChoice("Enter your choice: ", 1, 7);

            switch (choice) {
                case 1:
                    handleCreateEvent();
                    break;
                case 2:
                    handleViewAllEvents();
                    break;
                case 3:
                    handleSearchEventById();
                    break;
                case 4:
                    handleUpdateEvent();
                    break;
                case 5:
                    handleDeleteEvent();
                    break;
                case 6:
                    handleViewCategories();
                    break;
                case 7:
                    System.out.println("\nReturning to Main Menu...");
                    exitModule = true;
                    break;
                default:
                    System.out.println("Invalid selection. Please try again.");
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

            String name = ConsoleInput.readNonEmptyString("Enter Event Name: ");
            String description = ConsoleInput.readNonEmptyString("Enter Description: ");
            LocalDate date = ConsoleInput.readDate("Enter Event Date (DD-MM-YYYY): ");
            String venue = ConsoleInput.readNonEmptyString("Enter Venue: ");
            int capacity = ConsoleInput.readPositiveInt("Enter Maximum Capacity: ");
            int categoryId = ConsoleInput.readPositiveInt("Enter Category ID: ");
            int organizerId = ConsoleInput.readPositiveInt("Enter Organizer ID: ");
            String status = "UPCOMING"; // Default initial status for newly scheduled events

            // Summary confirmation
            System.out.println("\n--- Event Summary to Confirm ---");
            System.out.println("Name         : " + name);
            System.out.println("Description  : " + description);
            System.out.println("Date         : " + date.format(DISPLAY_DATE_FORMAT));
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

            Event newEvent = new Event(organizerId, categoryId, name, description, date, venue, capacity, status);
            boolean success = eventService.createEvent(newEvent);

            if (success) {
                System.out.println(">> SUCCESS: Event created and scheduled successfully!");
            } else {
                System.out.println(">> FAILED: Could not create event. Please check inputs and try again.");
            }

        } catch (IllegalArgumentException e) {
            System.out.println(">> Validation Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println(">> Database Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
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
            List<Event> events = eventService.viewAllEvents();

            if (events == null || events.isEmpty()) {
                System.out.println(">> No events found in the system.");
                return;
            }

            // Print table header
            System.out.printf("%-6s | %-25s | %-12s | %-20s | %-10s | %-8s | %-10s%n",
                    "ID", "Event Name", "Date", "Venue", "Category", "Capacity", "Status");
            System.out.println("-------+---------------------------+--------------+----------------------+------------+----------+-----------");

            // Print rows
            for (Event e : events) {
                String formattedDate = (e.getEventDate() != null)
                        ? e.getEventDate().format(DISPLAY_DATE_FORMAT)
                        : "N/A";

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

        } catch (SQLException e) {
            System.out.println(">> Database Error: Unable to retrieve events. " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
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
            Event event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
                return;
            }

            displayEventCard(event);

        } catch (IllegalArgumentException e) {
            System.out.println(">> Validation Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println(">> Database Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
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
            Event event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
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
                    String newName = ConsoleInput.readNonEmptyString("Enter new Event Name: ");
                    event.setEventName(newName);
                    break;
                case 2:
                    String newDesc = ConsoleInput.readNonEmptyString("Enter new Description: ");
                    event.setDescription(newDesc);
                    break;
                case 3:
                    LocalDate newDate = ConsoleInput.readDate("Enter new Date (DD-MM-YYYY): ");
                    event.setEventDate(newDate);
                    break;
                case 4:
                    String newVenue = ConsoleInput.readNonEmptyString("Enter new Venue: ");
                    event.setVenue(newVenue);
                    break;
                case 5:
                    int newCapacity = ConsoleInput.readPositiveInt("Enter new Capacity: ");
                    event.setCapacity(newCapacity);
                    break;
                case 6:
                    displayCategoriesHelper();
                    int newCategoryId = ConsoleInput.readPositiveInt("Enter new Category ID: ");
                    event.setCategoryId(newCategoryId);
                    break;
                case 7:
                    System.out.println("Available Statuses: " + String.join(", ", EventService.VALID_STATUSES));
                    String newStatus = ConsoleInput.readNonEmptyString("Enter new Status: ").toUpperCase();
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

        } catch (IllegalArgumentException e) {
            System.out.println(">> Validation Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println(">> Database Error: " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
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
            Event event = eventService.getEventById(eventId);

            if (event == null) {
                System.out.println(">> No event found with ID: " + eventId);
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

        } catch (IllegalArgumentException e) {
            System.out.println(">> Validation Error: " + e.getMessage());
        } catch (SQLException e) {
            // Handled specifically for foreign key violations in EventService
            System.out.println(">> Deletion Blocked: " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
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

        } catch (SQLException e) {
            System.out.println(">> Database Error: Unable to fetch categories. " + e.getMessage());
        } catch (Exception e) {
            System.out.println(">> Unexpected Error: " + e.getMessage());
        }
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    /**
     * Prints full details of an event in a formatted card view.
     */
    private void displayEventCard(Event event) {
        String formattedDate = (event.getEventDate() != null)
                ? event.getEventDate().format(DISPLAY_DATE_FORMAT)
                : "N/A";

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
        } catch (Exception ignored) {
            // Non-critical helper display; ignore if database is temporarily unavailable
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
