package use_case.join_event;

/**
 * How the outside world asks to join an event.
 */
public interface JoinEventInputBoundary {

    /**
     * Adds the current user to an event.
     *
     * @param inputData which event
     */
    void execute(JoinEventInputData inputData);
}
