package interface_adapter.view_event;

import use_case.view_event.ViewEventInputBoundary;
import use_case.view_event.ViewEventInputData;

/**
 * Turns a click on an event in the calendar into a call on the Event View use case.
 *
 * <p>It does not say who is asking: the interactor reads the logged-in user from the
 * session.</p>
 */
public class ViewEventController {

    private final ViewEventInputBoundary viewEventUseCaseInteractor;

    /**
     * Creates the controller.
     *
     * @param viewEventUseCaseInteractor the use case to drive
     */
    public ViewEventController(ViewEventInputBoundary viewEventUseCaseInteractor) {
        this.viewEventUseCaseInteractor = viewEventUseCaseInteractor;
    }

    /**
     * Asks for the event to be opened.
     *
     * @param eventId    the id of the event that was clicked
     * @param calendarId the id of the calendar it was clicked on
     */
    public void execute(int eventId, int calendarId) {
        viewEventUseCaseInteractor.execute(new ViewEventInputData(eventId, calendarId));
    }
}
