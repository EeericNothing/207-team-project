package use_case.delete_event;

/**
 * Which event the user wants to delete.
 */
public class DeleteEventInputData {

    private final int eventId;

    /**
     * Creates the input.
     *
     * @param eventId the event to delete
     */
    public DeleteEventInputData(int eventId) {
        this.eventId = eventId;
    }

    public int getEventId() {
        return eventId;
    }
}
