package interface_adapter.leave_event;

import interface_adapter.ViewModel;

/**
 * Holds the outcome of leaving an event and tells the event dialog when it changes.
 */
public class LeaveEventViewModel extends ViewModel<LeaveEventState> {

    public LeaveEventViewModel() {
        super("leave event");
        setState(new LeaveEventState());
    }

    /**
     * Records that the event was left and tells listeners.
     *
     * @param message   what to tell the user
     * @param eventId   the event concerned
     * @param eventName its name
     * @param eventDeleted whether leaving deleted the event (the author left)
     */
    public void succeeded(String message, int eventId, String eventName, boolean eventDeleted) {
        final LeaveEventState state = getState();
        state.setErrorMessage(null);
        state.setMessage(message);
        state.setEventId(eventId);
        state.setEventName(eventName);
        state.setEventDeleted(eventDeleted);
        firePropertyChanged();
    }

    /**
     * Records that nothing changed and tells listeners.
     *
     * @param errorMessage what to tell the user
     */
    public void failed(String errorMessage) {
        final LeaveEventState state = getState();
        state.setMessage(null);
        state.setErrorMessage(errorMessage);
        state.setEventDeleted(false);
        firePropertyChanged();
    }
}