package interface_adapter.add_event;

import interface_adapter.ViewModel;

/**
 * Holds the outcome of adding an event and tells the new-event form on the calendar when it changes.
 */
public class AddEventViewModel extends ViewModel<AddEventState> {

    public AddEventViewModel() {
        super("add event");
        setState(new AddEventState());
    }

    /**
     * Records that the event was created and tells listeners.
     *
     * @param eventId   the new event's identifier
     * @param eventName the new event's name
     */
    public void succeeded(int eventId, String eventName) {
        final AddEventState state = getState();
        state.setErrorMessage(null);
        state.setEventId(eventId);
        state.setEventName(eventName);
        state.setEventCreated(true);
        firePropertyChanged();
    }

    /**
     * Records that no event was created and tells listeners.
     *
     * @param errorMessage what to tell the user
     */
    public void failed(String errorMessage) {
        final AddEventState state = getState();
        state.setErrorMessage(errorMessage);
        state.setEventCreated(false);
        firePropertyChanged();
    }
}