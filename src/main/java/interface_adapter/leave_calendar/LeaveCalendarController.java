package interface_adapter.leave_calendar;

import use_case.leave_calendar.LeaveCalendarInputBoundary;
import use_case.leave_calendar.LeaveCalendarInputData;

/**
 * Forwards Leave Calendar requests from the view to the use case.
 */
public final class LeaveCalendarController {
    private final LeaveCalendarInputBoundary leaveCalendar;

    public LeaveCalendarController(LeaveCalendarInputBoundary leaveCalendar) {
        this.leaveCalendar = leaveCalendar;
    }

    /**
     * Requests that the current user leave the selected calendar.
     *
     * @param calendarId the calendar to leave
     */
    public void execute(int calendarId) {
        leaveCalendar.execute(new LeaveCalendarInputData(calendarId));
    }
}
