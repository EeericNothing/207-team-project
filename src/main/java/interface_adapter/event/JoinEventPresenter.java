package interface_adapter.event;

import use_case.join_event.JoinEventOutputBoundary;
import use_case.join_event.JoinEventOutputData;

/**
 * Puts the outcome of joining an event into the form the screens need.
 */
public class JoinEventPresenter implements JoinEventOutputBoundary {

    private final EventViewModel eventViewModel;

    /**
     * Creates the presenter.
     *
     * @param eventViewModel the state the event screens show
     */
    public JoinEventPresenter(EventViewModel eventViewModel) {
        this.eventViewModel = eventViewModel;
    }

    @Override
    public void prepareSuccessView(JoinEventOutputData response) {
        eventViewModel.succeeded("You joined the event.", response.getEventId(), response.getEventName(), false);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        eventViewModel.failed(errorMessage);
    }
}
