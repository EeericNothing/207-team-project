package use_case.leave_calendar;

/**
 * Accepts requests for the current user to leave a shared calendar.
 */
public interface LeaveCalendarInputBoundary {

    /**
     * Processes the request and reports the result through the output boundary.
     *
     * @param input the calendar to leave
     */
    void execute(LeaveCalendarInputData input);
}
