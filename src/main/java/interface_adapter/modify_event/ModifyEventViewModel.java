package interface_adapter.modify_event;

import interface_adapter.ViewModel;

/**
 * Holds the outcome of editing an event and tells the event dialog when it changes.
 */
public class ModifyEventViewModel extends ViewModel<ModifyEventState> {

    public ModifyEventViewModel() {
        super("modify event");
        setState(new ModifyEventState());
    }

    /**
     * Records that the event was changed and tells listeners.
     *
     * @param message   what to tell the user
     * @param eventId   the event concerned
     * @param eventName its name
     */
    public void succeeded(String message, int eventId, String eventName) {
        final ModifyEventState state = getState();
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
        final ModifyEventState state = getState();
        state.setMessage(null);
        state.setErrorMessage(errorMessage);
        firePropertyChanged();
    }
}