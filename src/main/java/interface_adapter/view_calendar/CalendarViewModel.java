package interface_adapter.view_calendar;

import interface_adapter.ViewModel;

/**
 * The state of the calendar screen, and the labels it shows.
 */
public class CalendarViewModel extends ViewModel<CalendarState> {

    public static final String VIEW_NAME = "calendar";
    public static final String CALENDAR_ID_LABEL = "Calendar ID: ";
    public static final String MY_CALENDAR_LABEL = "My Calendar";
    public static final String MEMBERS_LABEL = "Members";
    public static final String NO_EVENTS_THIS_WEEK_LABEL = "No events this week";
    public static final String PREVIOUS_WEEK_LABEL = "<";
    public static final String THIS_WEEK_LABEL = "Today";
    public static final String NEXT_WEEK_LABEL = ">";
    public static final String LEAVE_CALENDAR_LABEL = "Leave calendar";
    public static final String LOGOUT_LABEL = "Log out";

    public CalendarViewModel() {
        super(VIEW_NAME);
        setState(new CalendarState());
    }
}
