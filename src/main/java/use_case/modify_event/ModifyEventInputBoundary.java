package use_case.modify_event;

/**
 * How the outside world asks for an event to be changed.
 */
public interface ModifyEventInputBoundary {

    /**
     * Changes an event on behalf of the current user.
     *
     * @param inputData the event and its new details
     */
    void execute(ModifyEventInputData inputData);
}
