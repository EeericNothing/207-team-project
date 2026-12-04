package interface_adapter.event;

import use_case.leave_event.LeaveEventOutputBoundary;
import use_case.leave_event.LeaveEventOutputData;

/**
 * Puts the outcome of leaving an event into the form the screens need.
 */
public class LeaveEventPresenter implements LeaveEventOutputBoundary {

    private final EventViewModel eventViewModel;

    /**
     * Creates the presenter.
     *
     * @param eventViewModel the state the event screens show
     */
    public LeaveEventPresenter(EventViewModel eventViewModel) {
        this.eventViewModel = eventViewModel;
    }

    @Override
    public void prepareSuccessView(LeaveEventOutputData response) {
        final String message;
        if (response.isEventDeleted()) {
            message = "You left your own event, so it was deleted.";
        }
        else {
            message = "You left the event.";
        }
        eventViewModel.succeeded(message, response.getEventId(), response.getEventName(),
                response.isEventDeleted());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        eventViewModel.failed(errorMessage);
    }
}
