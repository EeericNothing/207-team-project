package interface_adapter.join_calendar;

import use_case.join_calendar.JoinCalendarInputBoundary;
import use_case.join_calendar.JoinCalendarInputData;

/**
 * Adapts the join form submission to a join calendar request.
 */
public final class JoinCalendarController {

    private final JoinCalendarInputBoundary joinCalendar;

    /**
     * Creates a controller for the join calendar use case.
     *
     * @param joinCalendar the input boundary that processes join requests
     */
    public JoinCalendarController(JoinCalendarInputBoundary joinCalendar) {
        this.joinCalendar = joinCalendar;
    }

    /**
     * Forwards the credentials as entered for validation by the use case.
     *
     * @param calendarId the submitted calendar ID
     * @param password the submitted calendar password
     */
    public void execute(String calendarId, String password) {
        joinCalendar.execute(new JoinCalendarInputData(calendarId, password));
    }
}
