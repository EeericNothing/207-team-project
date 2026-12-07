package use_case.join_calendar;

/**
 * Calendar credentials entered in the join form.
 */
public final class JoinCalendarInputData {
    private final String calendarId;
    private final String password;

    public JoinCalendarInputData(String calendarId, String password) {
        this.calendarId = calendarId;
        this.password = password;
    }

    public String getCalendarId() {
        return calendarId;
    }

    public String getPassword() {
        return password;
    }
}
