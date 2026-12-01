package use_case.join_event;

/**
 * What the join-event use case reports when someone has joined.
 */
public class JoinEventOutputData {

    private final int eventId;
    private final String eventName;

    /**
     * Creates the result.
     *
     * @param eventId   the event that was joined
     * @param eventName its name
     */
    public JoinEventOutputData(int eventId, String eventName) {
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
