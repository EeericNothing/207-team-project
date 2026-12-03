package interface_adapter.event;

import interface_adapter.ViewModel;

/**
 * The state shared by the screens that add, edit, delete, join and leave events.
 *
 * <p>The calendar and the event pop-up listen to this and refresh when it changes.</p>
 */
public class EventViewModel extends ViewModel<EventState> {

    public EventViewModel() {
        super("event");
        setState(new EventState());
    }

    /**
     * Records that an event action succeeded and tells listeners.
     *
     * @param message      what to tell the user
     * @param eventId      the event concerned
     * @param eventName    its name
     * @param eventRemoved whether the event no longer exists
     */
    public void succeeded(String message, int eventId, String eventName, boolean eventRemoved) {
        final EventState state = getState();
        state.setErrorMessage(null);
        state.setMessage(message);
        state.setEventId(eventId);
        state.setEventName(eventName);
        state.setEventRemoved(eventRemoved);
        firePropertyChanged();
    }

    /**
     * Records that an event action failed and tells listeners.
     *
     * @param errorMessage what to tell the user
     */
    public void failed(String errorMessage) {
        final EventState state = getState();
        state.setMessage(null);
        state.setErrorMessage(errorMessage);
        firePropertyChanged();
    }
}
