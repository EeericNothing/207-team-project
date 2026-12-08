package app;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import interface_adapter.event.EventState;
import interface_adapter.event.EventViewModel;
import interface_adapter.view_event.ViewEventViewModel;

/**
 * Brings the event dialog and the calendar up to date after the user joins, leaves, edits or
 * deletes an event.
 *
 * <p>It listens to the event view model, which the Join, Leave, Modify and Delete Event
 * presenters fill in. When the action worked, the dialog is opened again on the same event so it
 * shows the new attendee list or edited details and the button flips between Join and Leave; when
 * the event is gone (it was deleted, or the user left an event they authored), the dialog is
 * closed instead. Either way the calendar behind it is reloaded. When the action failed, the
 * reason is shown in the dialog and nothing else changes.</p>
 *
 * <p>This is wiring, not a rule: what each action means is decided by its use case.
 * Everything it does to the screen is handed in, so it can be checked without a display.</p>
 */
public class RefreshEventDialogAfterAction implements PropertyChangeListener {

    private final EventViewModel eventViewModel;
    private final ViewEventViewModel viewEventViewModel;
    private final Runnable closeDialog;
    private final IntConsumer reopenEvent;
    private final Consumer<String> reloadCalendar;

    /**
     * Creates the listener.
     *
     * @param eventViewModel     the outcome of joining and leaving, which this listens to
     * @param viewEventViewModel the state of the event dialog
     * @param closeDialog        closes the event dialog
     * @param reopenEvent        opens the event with the given id in the dialog again
     * @param reloadCalendar     reloads the calendar behind the dialog, keeping the given message
     *                           on the calendar screen afterward; the message is null for none
     */
    public RefreshEventDialogAfterAction(EventViewModel eventViewModel, ViewEventViewModel viewEventViewModel,
                                         Runnable closeDialog, IntConsumer reopenEvent,
                                         Consumer<String> reloadCalendar) {
        this.eventViewModel = eventViewModel;
        this.viewEventViewModel = viewEventViewModel;
        this.closeDialog = closeDialog;
        this.reopenEvent = reopenEvent;
        this.reloadCalendar = reloadCalendar;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final EventState state = eventViewModel.getState();
        if (state.getErrorMessage() != null) {
            viewEventViewModel.getState().setErrorMessage(state.getErrorMessage());
            viewEventViewModel.firePropertyChanged();
        }
        else if (state.isEventRemoved()) {
            closeDialog.run();
            reloadCalendar.accept(state.getMessage());
        }
        else {
            reopenEvent.accept(state.getEventId());
            reloadCalendar.accept(null);
        }
    }
}