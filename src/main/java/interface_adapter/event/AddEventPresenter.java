package interface_adapter.event;

import use_case.add_event.AddEventOutputBoundary;
import use_case.add_event.AddEventOutputData;

/**
 * Puts the outcome of adding an event into the form the screens need.
 */
public class AddEventPresenter implements AddEventOutputBoundary {

    private final EventViewModel eventViewModel;

    /**
     * Creates the presenter.
     *
     * @param eventViewModel the state the event screens show
     */
    public AddEventPresenter(EventViewModel eventViewModel) {
        this.eventViewModel = eventViewModel;
    }

    @Override
    public void prepareSuccessView(AddEventOutputData response) {
        eventViewModel.succeeded("Event created.", response.getEventId(), response.getEventName(), false);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        eventViewModel.failed(errorMessage);
    }
}
