package use_case.modify_event;

/**
 * What the modify-event use case reports when an event has been changed.
 */
public class ModifyEventOutputData {

    private final int eventId;
    private final String eventName;

    /**
     * Creates the result.
     *
     * @param eventId   the event that was changed
     * @param eventName its name now
     */
    public ModifyEventOutputData(int eventId, String eventName) {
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
