package use_case.leave_calendar;

/**
 * Identifies the shared calendar the current user wants to leave.
 */
public final class LeaveCalendarInputData {

    private final int calendarId;

    public LeaveCalendarInputData(int calendarId) {
        this.calendarId = calendarId;
    }

    public int getCalendarId() {
        return calendarId;
    }
}
