package use_case.leave_calendar;

/**
 * Reports the outcome of a request to leave a shared calendar.
 */
public interface LeaveCalendarOutputBoundary {

    /**
     * Returns the user to the main screen after leaving the calendar.
     */
    void prepareSuccessView();

    /**
     * Reports a failed leave request.
     *
     * @param message the reason shown to the user
     */
    void prepareFailView(String message);
}
