package interface_adapter.notify_event;

import interface_adapter.ViewModel;

/**
 * Observable view model for Use Case 16 (Notify When Event Details Change).
 */
public final class NotifyEventViewModel extends ViewModel<NotifyEventState> {

    public static final String VIEW_NAME = "notify event";

    /**
     * Creates the view model with an empty initial state.
     */
    public NotifyEventViewModel() {
        super(VIEW_NAME);
        setState(new NotifyEventState());
    }
}
