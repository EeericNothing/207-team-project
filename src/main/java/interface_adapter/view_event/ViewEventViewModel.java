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

    public ViewEventViewModel() {
        super(VIEW_NAME);
        setState(new ViewEventState());
    }
}
