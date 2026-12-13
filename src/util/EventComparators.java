package util;

import dto.EventDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Reusable Comparator definitions and sorting helpers for EventDTO.
 */
public final class EventComparators {

    public static final Comparator<EventDTO> BY_DATE =
            Comparator.nullsLast(
                    Comparator.comparing(EventDTO::getEventDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparingInt(EventDTO::getEventId)
            );

    public static final Comparator<EventDTO> BY_NAME =
            Comparator.nullsLast(
                    Comparator.comparing(EventDTO::getEventName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                            .thenComparingInt(EventDTO::getEventId)
            );

    public static final Comparator<EventDTO> BY_CAPACITY =
            Comparator.nullsLast(
                    (a, b) -> {
                        int cmp = Integer.compare(a.getCapacity(), b.getCapacity());
                        return cmp != 0 ? cmp : Integer.compare(a.getEventId(), b.getEventId());
                    }
            );

    private EventComparators() {
    }

    /**
     * Returns a new sorted list using the given comparator (or natural Comparable order if null).
     */
    public static List<EventDTO> sorted(List<EventDTO> events, Comparator<EventDTO> comparator) {
        if (events == null) {
            return new ArrayList<>();
        }
        List<EventDTO> copy = new ArrayList<>(events);
        if (comparator == null) {
            Collections.sort(copy);
        } else {
            copy.sort(comparator);
        }
        return copy;
    }
}
