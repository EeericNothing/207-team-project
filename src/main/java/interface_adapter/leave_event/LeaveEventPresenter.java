package interface_adapter.leave_event;

import use_case.leave_event.LeaveEventOutputBoundary;
import use_case.leave_event.LeaveEventOutputData;

/**
 * Puts the outcome of leaving an event into the form the screens need.
 */
public class LeaveEventPresenter implements LeaveEventOutputBoundary {

    private final LeaveEventViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel the state the event screens show
     */
    public LeaveEventPresenter(LeaveEventViewModel viewModel) {
        this.viewModel = viewModel;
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
        viewModel.succeeded(message, response.getEventId(), response.getEventName(),
            response.isEventDeleted());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.failed(errorMessage);
    }
}