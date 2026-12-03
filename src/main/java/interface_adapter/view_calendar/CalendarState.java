package interface_adapter.view_calendar;

import java.util.ArrayList;
import java.util.List;

/**
 * What the calendar screen currently shows.
 */
public class CalendarState {

    private int calendarId;
    private String calendarName = "";
    private List<CalendarEventItem> events = new ArrayList<>();
    private List<String> memberNames = new ArrayList<>();
    private String errorMessage;
    private boolean eventCreationSucceeded;

    public int getCalendarId() {
        return calendarId;
    }

    public void setCalendarId(int calendarId) {
        this.calendarId = calendarId;
    }

    public String getCalendarName() {
        return calendarName;
    }

    public void setCalendarName(String calendarName) {
        this.calendarName = calendarName;
    }

    public List<CalendarEventItem> getEvents() {
        return events;
    }

    public void setEvents(List<CalendarEventItem> events) {
        this.events = events;
    }

    public List<String> getMemberNames() {
        return memberNames;
    }

    public void setMemberNames(List<String> memberNames) {
        this.memberNames = memberNames;
    }

    /**
     * Returns what went wrong the last time a calendar was opened.
     *
     * @return the message to show the user, or null if nothing has gone wrong
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public boolean isEventCreationSucceeded() {
        return eventCreationSucceeded;
    }

    public void setEventCreationSucceeded(boolean eventCreationSucceeded) {
        this.eventCreationSucceeded = eventCreationSucceeded;
    }
}
