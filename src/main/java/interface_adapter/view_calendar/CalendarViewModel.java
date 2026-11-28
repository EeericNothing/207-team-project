package interface_adapter.view_calendar;

import interface_adapter.ViewModel;

/**
 * The state of the calendar screen, and the labels it shows.
 */
public class CalendarViewModel extends ViewModel<CalendarState> {

    public static final String VIEW_NAME = "calendar";
    public static final String CALENDAR_ID_LABEL = "Calendar ID: ";
    public static final String EVENTS_LABEL = "Events";
    public static final String MEMBERS_LABEL = "Members";
    public static final String NO_EVENTS_LABEL = "No events yet";

    public CalendarViewModel() {
        super(VIEW_NAME);
        setState(new CalendarState());
    }
}
