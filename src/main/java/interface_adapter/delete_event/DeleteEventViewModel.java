package interface_adapter.delete_event;

import interface_adapter.ViewModel;

/**
 * Holds the outcome of deleting an event and tells the event dialog when it changes.
 */
public class DeleteEventViewModel extends ViewModel<DeleteEventState> {

    public DeleteEventViewModel() {
        super("delete event");
        setState(new DeleteEventState());
    }

    /**
     * Records that the event was deleted and tells listeners.
     *
     * @param message   what to tell the user
     * @param eventId   the event concerned
     * @param eventName its name
     */
    public void succeeded(String message, int eventId, String eventName) {
        final DeleteEventState state = getState();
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
        final DeleteEventState state = getState();
        state.setMessage(null);
        state.setErrorMessage(errorMessage);
        firePropertyChanged();
    }
}