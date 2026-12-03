package use_case.join_event;

/**
 * Which event the user wants to join.
 */
public class JoinEventInputData {

    private final int eventId;

    /**
     * Creates the input.
     *
     * @param eventId the event to join
     */
    public JoinEventInputData(int eventId) {
        this.eventId = eventId;
    }

    public int getEventId() {
        return eventId;
    }
}
