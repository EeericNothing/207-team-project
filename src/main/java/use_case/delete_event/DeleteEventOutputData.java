package use_case.delete_event;

/**
 * What the delete-event use case reports when an event has been deleted.
 */
public class DeleteEventOutputData {

    private final int eventId;
    private final String eventName;

    /**
     * Creates the result.
     *
     * @param eventId   the event that was deleted
     * @param eventName its name
     */
    public DeleteEventOutputData(int eventId, String eventName) {
        this.eventId = eventId;
        this.eventName = eventName;
    }

    public int getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }
}
