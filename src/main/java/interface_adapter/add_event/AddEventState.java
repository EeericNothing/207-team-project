package interface_adapter.add_event;

/**
 * What the new-event form on the calendar needs to show after adding an event: either the
 * event concerned or why it failed.
 */
public class AddEventState {

    private String errorMessage;
    private int eventId;
    private String eventName = "";
    private boolean eventCreated;

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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

    public boolean isEventCreated() {
        return eventCreated;
    }

    public void setEventCreated(boolean eventCreated) {
        this.eventCreated = eventCreated;
    }
}