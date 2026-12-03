package interface_adapter.event;

/**
 * What the event screens need to show after an event action.
 */
public class EventState {

    private String errorMessage;
    private String message;
    private int eventId;
    private String eventName = "";
    private boolean eventRemoved;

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

    public boolean isEventRemoved() {
        return eventRemoved;
    }

    public void setEventRemoved(boolean eventRemoved) {
        this.eventRemoved = eventRemoved;
    }
}
