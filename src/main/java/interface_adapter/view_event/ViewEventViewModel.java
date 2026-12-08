package interface_adapter.view_event;

import interface_adapter.ViewModel;

/**
 * The state of the event dialog, and the labels it shows.
 *
 * <p>The dialog opens over the calendar screen, so this view name is never handed to
 * the view manager; it only names the view model.</p>
 */
public class ViewEventViewModel extends ViewModel<ViewEventState> {

    public static final String VIEW_NAME = "view event";
    public static final String NO_ATTENDEES_LABEL = "No attendees yet";
    public static final String STARTS_LABEL = "Starts";
    public static final String ENDS_LABEL = "Ends";
    public static final String AUTHOR_LABEL = "Created by";
    public static final String DESCRIPTION_LABEL = "Description";
    public static final String ATTENDEES_LABEL = "Attendees";
    public static final String ATTENDING_TEXT = "You are attending";
    public static final String NOT_ATTENDING_TEXT = "You are not attending";
    /** What the attend button says while the user is not attending. */
    public static final String JOIN_LABEL = "Join";
    /** What the attend button says while the user is attending. */
    public static final String LEAVE_LABEL = "Leave";
    public static final String CLOSE_LABEL = "Close";
    /** What the delete button says; it shows only to the author of the event. */
    public static final String DELETE_LABEL = "Delete event";
    public static final String DELETE_CONFIRM_TITLE = "Delete event";
    public static final String DELETE_CONFIRM_MESSAGE = "Delete this event for everyone? This cannot be undone.";

    /** What the edit button says; it shows only to the author of the event. */
    public static final String EDIT_LABEL = "Edit event";
    public static final String EDIT_TITLE = "Edit event";
    public static final String SAVE_LABEL = "Save";
    public static final String CANCEL_LABEL = "Cancel";
    public static final String NAME_FIELD_LABEL = "Event name";
    public static final String DESCRIPTION_FIELD_LABEL = "Description";
    public static final String START_DATE_LABEL = "Start date";
    public static final String START_TIME_LABEL = "Start time";
    public static final String END_DATE_LABEL = "End date";
    public static final String END_TIME_LABEL = "End time";
    public static final String YEAR_LABEL = "Year";
    public static final String MONTH_LABEL = "Month";
    public static final String DAY_LABEL = "Day";
    /** Shown in the edit form when the chosen day does not exist, such as February 30. */
    public static final String INVALID_DATE_MESSAGE = "Please choose a date that exists.";

    public ViewEventViewModel() {
        super(VIEW_NAME);
        setState(new ViewEventState());
    }
}