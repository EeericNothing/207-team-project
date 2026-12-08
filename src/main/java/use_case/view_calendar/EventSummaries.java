package use_case.view_calendar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import entity.Event;

/**
 * Turns events into the summaries Use Case 8 shows, in the order it shows them.
 */
final class EventSummaries {

    private EventSummaries() {
    }

    /**
     * Summarises the events, sorted by start, then end, then id.
     *
     * @param events the events to summarise
     * @return the summaries in display order
     */
    static List<EventSummary> sortedSummariesOf(List<Event> events) {
        final List<EventSummary> summaries = new ArrayList<>();
        for (Event event : events) {
            summaries.add(new EventSummary(event.getId(), event.getEventName(),
                    event.getTime().getStart(), event.getTime().getEnd()));
        }
        summaries.sort(Comparator.comparing(EventSummary::getStart)
                .thenComparing(EventSummary::getEnd)
                .thenComparingInt(EventSummary::getEventId));
        return summaries;
    }
}
