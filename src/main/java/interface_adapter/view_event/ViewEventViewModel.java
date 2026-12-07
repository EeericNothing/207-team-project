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

    public ViewEventViewModel() {
        super(VIEW_NAME);
        setState(new ViewEventState());
    }
}
