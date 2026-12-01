package interface_adapter.event;

import use_case.modify_event.ModifyEventOutputBoundary;
import use_case.modify_event.ModifyEventOutputData;

/**
 * Puts the outcome of editing an event into the form the screens need.
 */
public class ModifyEventPresenter implements ModifyEventOutputBoundary {

    private final EventViewModel eventViewModel;

    /**
     * Creates the presenter.
     *
     * @param eventViewModel the state the event screens show
     */
    public ModifyEventPresenter(EventViewModel eventViewModel) {
        this.eventViewModel = eventViewModel;
    }

    @Override
    public void prepareSuccessView(ModifyEventOutputData response) {
        eventViewModel.succeeded("Event updated.", response.getEventId(), response.getEventName(), false);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        eventViewModel.failed(errorMessage);
    }
}
