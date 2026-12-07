package use_case.view_event;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the event dialog needs once an event has been opened.
 *
 * <p>The description is never null (an event with none gives ""), and attendee names are
 * sorted alphabetically, so the presenter only formats them.</p>
 */
public class ViewEventOutputData {

    private final int eventId;
    private final String name;
    private final String description;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final String authorName;
    private final List<String> attendeeNames;
    private final boolean attending;
    private final boolean author;

    /**
     * Creates the output.
     *
     * @param eventId       the event's id
     * @param name          the event's name
     * @param description   the description, or "" if there is none
     * @param start         when the event starts
     * @param end           when the event ends
     * @param authorName    the username of the user who created the event
     * @param attendeeNames the attendees' usernames, sorted alphabetically
     * @param attending     whether the user opening the event is attending it
     * @param author        whether the user opening the event created it
     */
    public ViewEventOutputData(int eventId, String name, String description, LocalDateTime start,
                               LocalDateTime end, String authorName, List<String> attendeeNames,
                               boolean attending, boolean author) {
        this.eventId = eventId;
        this.name = name;
        this.description = description;
        this.start = start;
        this.end = end;
        this.authorName = authorName;
        this.attendeeNames = List.copyOf(attendeeNames);
        this.attending = attending;
        this.author = author;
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

    public String getAuthorName() {
        return authorName;
    }

    public List<String> getAttendeeNames() {
        return attendeeNames;
    }

    public boolean isAttending() {
        return attending;
    }

    public boolean isAuthor() {
        return author;
    }
}
