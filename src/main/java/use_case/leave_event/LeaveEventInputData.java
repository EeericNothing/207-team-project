package use_case.leave_event;

/**
 * Which event the user wants to leave.
 */
public class LeaveEventInputData {

    private final int eventId;

    /**
     * Creates the input.
     *
     * @param eventId the event to leave
     */
    public LeaveEventInputData(int eventId) {
        this.eventId = eventId;
    }

    public int getEventId() {
        return eventId;
    }
}
