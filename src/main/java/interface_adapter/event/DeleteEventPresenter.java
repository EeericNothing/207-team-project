package interface_adapter.event;

import use_case.delete_event.DeleteEventOutputBoundary;
import use_case.delete_event.DeleteEventOutputData;

/**
 * Puts the outcome of deleting an event into the form the screens need.
 */
public class DeleteEventPresenter implements DeleteEventOutputBoundary {

    private final EventViewModel eventViewModel;

    /**
     * Creates the presenter.
     *
     * @param eventViewModel the state the event screens show
     */
    public DeleteEventPresenter(EventViewModel eventViewModel) {
        this.eventViewModel = eventViewModel;
    }

    @Override
    public void prepareSuccessView(DeleteEventOutputData response) {
        eventViewModel.succeeded("Event deleted.", response.getEventId(), response.getEventName(), true);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        eventViewModel.failed(errorMessage);
    }
}
