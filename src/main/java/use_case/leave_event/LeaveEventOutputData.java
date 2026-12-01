package use_case.leave_event;

/**
 * What the leave-event use case reports when someone has left.
 */
public class LeaveEventOutputData {

    private final int eventId;
    private final String eventName;
    private final boolean eventDeleted;

    /**
     * Creates the result.
     *
     * @param eventId      the event that was left
     * @param eventName    its name
     * @param eventDeleted whether the event was deleted because its author left
     */
    public LeaveEventOutputData(int eventId, String eventName, boolean eventDeleted) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.eventDeleted = eventDeleted;
    }

    public int getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public boolean isEventDeleted() {
        return eventDeleted;
    }
}
