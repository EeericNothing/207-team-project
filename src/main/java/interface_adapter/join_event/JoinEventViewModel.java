package interface_adapter.join_event;

import interface_adapter.ViewModel;

/**
 * Holds the outcome of joining an event and tells the event dialog when it changes.
 */
public class JoinEventViewModel extends ViewModel<JoinEventState> {

    public JoinEventViewModel() {
        super("join event");
        setState(new JoinEventState());
    }

    /**
     * Records that the event was joined and tells listeners.
     *
     * @param message   what to tell the user
     * @param eventId   the event concerned
     * @param eventName its name
     */
    public void succeeded(String message, int eventId, String eventName) {
        final JoinEventState state = getState();
        state.setErrorMessage(null);
        state.setMessage(message);
        state.setEventId(eventId);
        state.setEventName(eventName);
        firePropertyChanged();
    }

    /**
     * Records that nothing changed and tells listeners.
     *
     * @param errorMessage what to tell the user
     */
    public void failed(String errorMessage) {
        final JoinEventState state = getState();
        state.setMessage(null);
        state.setErrorMessage(errorMessage);
        firePropertyChanged();
    }
}