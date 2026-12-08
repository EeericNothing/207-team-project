package interface_adapter.leave_event;

/**
 * What the event dialog needs to show after leaving an event: either the event concerned or why it failed.
 */
public class LeaveEventState {

    private String errorMessage;
    private String message;
    private int eventId;
    private String eventName = "";
    private boolean eventDeleted;

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public boolean isEventDeleted() {
        return eventDeleted;
    }

    public void setEventDeleted(boolean eventDeleted) {
        this.eventDeleted = eventDeleted;
    }
}