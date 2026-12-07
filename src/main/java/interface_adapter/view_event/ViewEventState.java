package interface_adapter.view_event;

import java.util.ArrayList;
import java.util.List;

/**
 * What the event dialog currently shows.
 *
 * <p>Times are already written out for the user, and which buttons show is already
 * decided, so the dialog only copies these values onto the screen. The dialog is
 * shown only while {@link #isOpen()} is true.</p>
 */
public class ViewEventState {

    private int eventId;
    private String name = "";
    private String description = "";
    private String startText = "";
    private String endText = "";
    private String authorName = "";
    private String attendeesText = "";
    private List<String> attendeeNames = new ArrayList<>();
    private boolean attending;
    private boolean author;
    private boolean joinVisible;
    private boolean leaveVisible;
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

    public boolean isJoinVisible() {
        return joinVisible;
    }

    public void setJoinVisible(boolean joinVisible) {
        this.joinVisible = joinVisible;
    }

    public boolean isLeaveVisible() {
        return leaveVisible;
    }

    public void setLeaveVisible(boolean leaveVisible) {
        this.leaveVisible = leaveVisible;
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
