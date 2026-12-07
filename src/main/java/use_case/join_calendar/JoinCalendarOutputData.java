package use_case.join_calendar;

/**
 * Identifies the shared calendar to open after a successful join request.
 */
public final class JoinCalendarOutputData {

    private final int calendarId;

    /**
     * Creates the result of a successful join calendar request.
     *
     * @param calendarId the ID of the shared calendar the user can open
     */
    public JoinCalendarOutputData(int calendarId) {
        this.calendarId = calendarId;
    }

    public int getCalendarId() {
        return calendarId;
    }
}
