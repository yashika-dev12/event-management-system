package test;

import dto.EventDTO;
import util.EventComparators;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Unit tests for EventDTO Comparable and EventComparators reusable sorting.
 */
public class SortingTestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testComparableDefaultDateOrder();
        testComparableNullDateAndTieBreaker();
        testByNameCaseInsensitiveAndNull();
        testByCapacityAndEqualValues();
        testNullListHandling();

        System.out.println("\nRESULT: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testComparableDefaultDateOrder() {
        EventDTO e1 = new EventDTO(1, 1, 1, "Tech Talk", "", LocalDate.of(2027, 5, 10), "Hall A", 100, "UPCOMING");
        EventDTO e2 = new EventDTO(2, 1, 1, "AI Summit", "", LocalDate.of(2027, 3, 15), "Hall B", 50, "UPCOMING");
        List<EventDTO> list = Arrays.asList(e1, e2);
        Collections.sort(list);
        assertTrue("Comparable sorts earlier date first", list.get(0).getEventId() == 2);
    }

    private static void testComparableNullDateAndTieBreaker() {
        EventDTO e1 = new EventDTO(5, 1, 1, "B", "", LocalDate.of(2027, 5, 10), "Hall A", 100, "UPCOMING");
        EventDTO e2 = new EventDTO(3, 1, 1, "A", "", LocalDate.of(2027, 5, 10), "Hall B", 50, "UPCOMING");
        EventDTO eNull = new EventDTO(1, 1, 1, "NullDate", "", null, "Hall C", 20, "UPCOMING");

        List<EventDTO> sorted = EventComparators.sorted(Arrays.asList(eNull, e1, e2), null);
        assertTrue("Equal dates tie-break by eventId (3 before 5)", sorted.get(0).getEventId() == 3 && sorted.get(1).getEventId() == 5);
        assertTrue("Null date placed last", sorted.get(2).getEventId() == 1);
    }

    private static void testByNameCaseInsensitiveAndNull() {
        EventDTO e1 = new EventDTO(1, 1, 1, "zebra", "", LocalDate.of(2027, 1, 1), "V1", 10, "UPCOMING");
        EventDTO e2 = new EventDTO(2, 1, 1, "Alpha", "", LocalDate.of(2027, 1, 1), "V2", 10, "UPCOMING");
        EventDTO eNull = new EventDTO(3, 1, 1, null, "", LocalDate.of(2027, 1, 1), "V3", 10, "UPCOMING");

        List<EventDTO> sorted = EventComparators.sorted(Arrays.asList(e1, eNull, e2), EventComparators.BY_NAME);
        assertTrue("BY_NAME case-insensitive (Alpha before zebra)", sorted.get(0).getEventId() == 2 && sorted.get(1).getEventId() == 1);
        assertTrue("BY_NAME places null name last", sorted.get(2).getEventId() == 3);
    }

    private static void testByCapacityAndEqualValues() {
        EventDTO e1 = new EventDTO(10, 1, 1, "Big", "", LocalDate.of(2027, 1, 1), "V1", 200, "UPCOMING");
        EventDTO e2 = new EventDTO(4, 1, 1, "SmallB", "", LocalDate.of(2027, 1, 1), "V2", 50, "UPCOMING");
        EventDTO e3 = new EventDTO(2, 1, 1, "SmallA", "", LocalDate.of(2027, 1, 1), "V3", 50, "UPCOMING");

        List<EventDTO> sorted = EventComparators.sorted(Arrays.asList(e1, e2, e3), EventComparators.BY_CAPACITY);
        assertTrue("BY_CAPACITY sorts 50 (id 2), 50 (id 4), 200 (id 10)",
                sorted.get(0).getEventId() == 2 && sorted.get(1).getEventId() == 4 && sorted.get(2).getEventId() == 10);
    }

    private static void testNullListHandling() {
        List<EventDTO> sorted = EventComparators.sorted(null, EventComparators.BY_DATE);
        assertTrue("Null list returns empty list", sorted != null && sorted.isEmpty());
    }

    private static void assertTrue(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.out.println("[FAIL] " + label);
        }
    }
}
