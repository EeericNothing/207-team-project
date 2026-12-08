package interface_adapter.delete_event;

import use_case.delete_event.DeleteEventInputBoundary;
import use_case.delete_event.DeleteEventInputData;

/**
 * Turns pressing "Delete event" into a call on the use case.
 */
public class DeleteEventController {

    private final DeleteEventInputBoundary deleteEventInteractor;

    /**
     * Creates the controller.
     *
     * @param deleteEventInteractor the use case to drive
     */
    public DeleteEventController(DeleteEventInputBoundary deleteEventInteractor) {
        this.deleteEventInteractor = deleteEventInteractor;
    }

    /**
     * Asks for an event to be deleted.
     *
     * @param eventId the event shown
     */
    public void execute(int eventId) {
        deleteEventInteractor.execute(new DeleteEventInputData(eventId));
    }
}
