package use_case.join_calendar;

/**
 * Presents the outcome of a request to join a shared calendar.
 */
public interface JoinCalendarOutputBoundary {

    /**
     * Opens the calendar after a successful join request.
     *
     * @param output identifies the calendar the user can open
     */
    void prepareSuccessView(JoinCalendarOutputData output);

    /**
     * Shows an error on the join calendar form.
     *
     * @param message the message explaining what happened
     */
    void prepareFailView(String message);
}
