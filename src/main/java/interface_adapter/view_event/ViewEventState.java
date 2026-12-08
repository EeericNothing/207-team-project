package interface_adapter.view_event;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * What the event dialog currently shows.
 *
 * <p>Times are already written out for the user, so the dialog only copies these values
 * onto the screen. Whether the one Join/Leave button reads "Join" or "Leave" follows from
 * {@link #isAttending()}. The dialog is shown only while {@link #isOpen()} is true.</p>
 *
 * <p>The start and end are also kept as they are, unformatted, so the edit form the author
 * opens can start from the event's current times.</p>
 */
public class ViewEventState {

    private int eventId;
    private String name = "";
    private String description = "";
    private String startText = "";
    private String endText = "";
    private LocalDateTime start;
    private LocalDateTime end;
    private String authorName = "";
    private String attendeesText = "";
    private List<String> attendeeNames = new ArrayList<>();
    private boolean attending;
    private boolean author;
    private String errorMessage = "";
    private boolean open;

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStartText() {
        return startText;
    }

    public void setStartText(String startText) {
        this.startText = startText;
    }

    public String getEndText() {
        return endText;
    }

    public void setEndText(String endText) {
        this.endText = endText;
    }

    /**
     * Returns when the event starts, for filling in the edit form.
     *
     * @return the start, or null before any event was opened
     */
    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    /**
     * Returns when the event ends, for filling in the edit form.
     *
     * @return the end, or null before any event was opened
     */
    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAttendeesText() {
        return attendeesText;
    }

    public void setAttendeesText(String attendeesText) {
        this.attendeesText = attendeesText;
    }

    public List<String> getAttendeeNames() {
        return attendeeNames;
    }

    public void setAttendeeNames(List<String> attendeeNames) {
        this.attendeeNames = attendeeNames;
    }

    public boolean isAttending() {
        return attending;
    }

    public void setAttending(boolean attending) {
        this.attending = attending;
    }

    public boolean isAuthor() {
        return author;
    }

    public void setAuthor(boolean author) {
        this.author = author;
    }

    /**
     * Returns why the last Join, Leave or Edit did not work.
     *
     * @return the message, or an empty string when there is nothing to report
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Returns whether the dialog should be showing.
     *
     * @return true only after an event was opened successfully
     */
    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}