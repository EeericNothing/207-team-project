package interface_adapter.delete_event;

import use_case.delete_event.DeleteEventOutputBoundary;
import use_case.delete_event.DeleteEventOutputData;

/**
 * Puts the outcome of deleting an event into the form the screens need.
 */
public class DeleteEventPresenter implements DeleteEventOutputBoundary {

    private final DeleteEventViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel the state the event screens show
     */
    public DeleteEventPresenter(DeleteEventViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(DeleteEventOutputData response) {
        viewModel.succeeded("Event deleted.", response.getEventId(), response.getEventName());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.failed(errorMessage);
    }
}