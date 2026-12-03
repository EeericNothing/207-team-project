package use_case.leave_event;

/**
 * How the outside world asks to leave an event.
 */
public interface LeaveEventInputBoundary {

    /**
     * Removes the current user from an event.
     *
     * @param inputData which event
     */
    void execute(LeaveEventInputData inputData);
}
