package use_case.view_event;

/**
 * Where the Event View interactor sends its result. The presenter implements this.
 *
 * <p>There is one method for each way the use case can end.</p>
 */
public interface ViewEventOutputBoundary {

    /**
     * Shows the opened event.
     *
     * @param outputData the event's details
     */
    void prepareSuccessView(ViewEventOutputData outputData);

    /**
     * Reports that the event was deleted, or is no longer on the calendar, so the
     * calendar on screen is out of date and should be refreshed.
     *
     * @param calendarId   the calendar the user clicked the event on
     * @param errorMessage what to tell the user
     */
    void prepareEventNotFoundView(int calendarId, String errorMessage);

    /**
     * Reports that the event could not be opened for any other reason. The user stays
     * on the calendar.
     *
     * @param errorMessage what to tell the user
     */
    void prepareFailView(String errorMessage);
}
