package use_case.add_event;

import java.time.LocalDateTime;

/**
 * What the user entered when adding an event.
 */
public class AddEventInputData {

    private final int calendarId;
    private final String name;
    private final String description;
    private final LocalDateTime start;
    private final LocalDateTime end;

    /**
     * Creates the input.
     *
     * @param calendarId  the calendar the event is added to
     * @param name        the event's name
     * @param description the event's description, which may be empty
     * @param start       when it starts, or null if no time was selected
     * @param end         when it ends, or null if no time was selected
     */
    public AddEventInputData(int calendarId, String name, String description,
                             LocalDateTime start, LocalDateTime end) {
        this.calendarId = calendarId;
        this.name = name;
        this.description = description;
        this.start = start;
        this.end = end;
    }

    public int getCalendarId() {
        return calendarId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }
}
