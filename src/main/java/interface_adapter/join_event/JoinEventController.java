package interface_adapter.join_event;

import use_case.join_event.JoinEventInputBoundary;
import use_case.join_event.JoinEventInputData;

/**
 * Turns pressing "Join" on an event into a call on the use case.
 */
public class JoinEventController {

    private final JoinEventInputBoundary joinEventInteractor;

    /**
     * Creates the controller.
     *
     * @param joinEventInteractor the use case to drive
     */
    public JoinEventController(JoinEventInputBoundary joinEventInteractor) {
        this.joinEventInteractor = joinEventInteractor;
    }

    /**
     * Asks for the current user to join an event.
     *
     * @param eventId the event shown
     */
    public void execute(int eventId) {
        joinEventInteractor.execute(new JoinEventInputData(eventId));
    }
}
