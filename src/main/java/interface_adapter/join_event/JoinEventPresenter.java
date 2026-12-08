package interface_adapter.join_event;

import use_case.join_event.JoinEventOutputBoundary;
import use_case.join_event.JoinEventOutputData;

/**
 * Puts the outcome of joining an event into the form the screens need.
 */
public class JoinEventPresenter implements JoinEventOutputBoundary {

    private final JoinEventViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel the state the event screens show
     */
    public JoinEventPresenter(JoinEventViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(JoinEventOutputData response) {
        viewModel.succeeded("You joined the event.", response.getEventId(), response.getEventName());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.failed(errorMessage);
    }
}