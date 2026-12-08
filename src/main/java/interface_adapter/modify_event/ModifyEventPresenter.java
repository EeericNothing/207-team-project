package interface_adapter.modify_event;

import use_case.modify_event.ModifyEventOutputBoundary;
import use_case.modify_event.ModifyEventOutputData;

/**
 * Puts the outcome of editing an event into the form the screens need.
 */
public class ModifyEventPresenter implements ModifyEventOutputBoundary {

    private final ModifyEventViewModel viewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel the state the event screens show
     */
    public ModifyEventPresenter(ModifyEventViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(ModifyEventOutputData response) {
        viewModel.succeeded("Event updated.", response.getEventId(), response.getEventName());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.failed(errorMessage);
    }
}