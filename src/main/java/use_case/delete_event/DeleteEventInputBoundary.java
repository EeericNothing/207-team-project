package use_case.delete_event;

/**
 * How the outside world asks for an event to be deleted.
 */
public interface DeleteEventInputBoundary {

    /**
     * Deletes an event on behalf of the current user.
     *
     * @param inputData which event
     */
    void execute(DeleteEventInputData inputData);
}
