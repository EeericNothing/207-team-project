package interface_adapter.leave_event;

import use_case.leave_event.LeaveEventInputBoundary;
import use_case.leave_event.LeaveEventInputData;

/**
 * Turns pressing "Leave" on an event into a call on the use case.
 */
public class LeaveEventController {

    private final LeaveEventInputBoundary leaveEventInteractor;

    /**
     * Creates the controller.
     *
     * @param leaveEventInteractor the use case to drive
     */
    public LeaveEventController(LeaveEventInputBoundary leaveEventInteractor) {
        this.leaveEventInteractor = leaveEventInteractor;
    }

    /**
     * Asks for the current user to leave an event.
     *
     * @param eventId the event shown
     */
    public void execute(int eventId) {
        leaveEventInteractor.execute(new LeaveEventInputData(eventId));
    }
}
