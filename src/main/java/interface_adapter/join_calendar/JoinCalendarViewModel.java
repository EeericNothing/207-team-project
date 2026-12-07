package interface_adapter.join_calendar;

import interface_adapter.ViewModel;

/**
 * Holds the join calendar form's state and display labels.
 */
public final class JoinCalendarViewModel extends ViewModel<JoinCalendarState> {

    public static final String TITLE_LABEL = "Join calendar";
    public static final String CALENDAR_ID_LABEL = "Calendar ID";
    public static final String PASSWORD_LABEL = "Calendar password";
    public static final String JOIN_BUTTON_LABEL = "Join";
    public static final String CANCEL_BUTTON_LABEL = "Cancel";

    public JoinCalendarViewModel() {
        super("join calendar");
        setState(new JoinCalendarState());
    }
}
