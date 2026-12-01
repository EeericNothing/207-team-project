package use_case.modify_event;

import java.time.LocalDateTime;

/**
 * The new details the user saved for an event.
 */
public class ModifyEventInputData {

    private final int eventId;
    private final String name;
    private final String description;
    private final LocalDateTime start;
    private final LocalDateTime end;

    /**
     * Creates the input.
     *
     * @param eventId     the event to change
     * @param name        its new name
     * @param description its new description, which may be empty
     * @param start       its new start
     * @param end         its new end
     */
    public ModifyEventInputData(int eventId, String name, String description,
                                LocalDateTime start, LocalDateTime end) {
        this.eventId = eventId;
        this.name = name;
        this.description = description;
        this.start = start;
        this.end = end;
    }

    public int getEventId() {
        return eventId;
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
