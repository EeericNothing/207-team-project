package use_case.add_event;

/**
 * What the add-event use case reports when an event has been added.
 */
public class AddEventOutputData {

    private final int eventId;
    private final String eventName;

    /**
     * Creates the result.
     *
     * @param eventId   the identifier of the new event
     * @param eventName the name of the new event
     */
    public AddEventOutputData(int eventId, String eventName) {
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
