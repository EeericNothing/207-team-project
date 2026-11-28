package interface_adapter.view_calendar;

import java.time.LocalDateTime;

/**
 * One event as the calendar screen shows it.
 *
 * <p>The id lets the screen hand a click on the event to View Event. The start and end
 * are kept as real times so the week grid can place the event, and the label is the
 * same span already written out for a plain list.</p>
 */
public class CalendarEventItem {

    private final int eventId;
    private final String name;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final String timeLabel;

    /**
     * Creates the item.
     *
     * @param eventId   the event's id
     * @param name      the event's name
     * @param start     when the event starts
     * @param end       when the event ends
     * @param timeLabel the start and end written out for the user
     */
    public CalendarEventItem(int eventId, String name, LocalDateTime start, LocalDateTime end, String timeLabel) {
        this.eventId = eventId;
        this.name = name;
        this.start = start;
        this.end = end;
        this.timeLabel = timeLabel;
    }

    public int getEventId() {
        return eventId;
    }

    public String getName() {
        return name;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public String getTimeLabel() {
        return timeLabel;
    }
}
