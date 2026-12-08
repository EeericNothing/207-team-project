package app;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

import interface_adapter.delete_event.DeleteEventState;
import interface_adapter.delete_event.DeleteEventViewModel;
import interface_adapter.join_event.JoinEventState;
import interface_adapter.join_event.JoinEventViewModel;
import interface_adapter.leave_event.LeaveEventState;
import interface_adapter.leave_event.LeaveEventViewModel;
import interface_adapter.modify_event.ModifyEventState;
import interface_adapter.modify_event.ModifyEventViewModel;
import interface_adapter.view_event.ViewEventViewModel;

/**
 * Brings the event dialog and the calendar up to date after an action on the event it shows.
 *
 * <p>Each action (join, leave, modify, delete) has its own view model, filled in by its own
 * presenter; this watches the ones it is given. When the action worked and the event still
 * exists, the dialog is opened again on the same event so it shows the new details and the
 * button flips between Join and Leave. When the event is gone (it was deleted, or its author
 * left it), the dialog is closed instead. Either way the calendar behind it is reloaded. When
 * the action failed, the reason is shown in the dialog and nothing else changes.</p>
 *
 * <p>This is wiring, not a rule: what each action means is decided by its use case.
 * Everything it does to the screen is handed in, so it can be checked without a display.</p>
 */
public class RefreshEventDialogAfterAction {

    private final ViewEventViewModel viewEventViewModel;
    private final Runnable closeDialog;
    private final IntConsumer reopenEvent;
    private final Consumer<String> reloadCalendar;

    /**
     * Creates the refresher. It does nothing until it is told which view models to watch.
     *
     * @param viewEventViewModel the state of the event dialog
     * @param closeDialog        closes the event dialog
     * @param reopenEvent        opens the event with the given id in the dialog again
     * @param reloadCalendar     reloads the calendar behind the dialog, keeping the given message
     *                           on the calendar screen afterward; the message is null for none
     */
    public RefreshEventDialogAfterAction(ViewEventViewModel viewEventViewModel, Runnable closeDialog,
                                         IntConsumer reopenEvent, Consumer<String> reloadCalendar) {
        this.viewEventViewModel = viewEventViewModel;
        this.closeDialog = closeDialog;
        this.reopenEvent = reopenEvent;
        this.reloadCalendar = reloadCalendar;
    }

    /**
     * Refreshes after every join. The event always still exists afterwards.
     *
     * @param viewModel what the Join Event presenter fills in
     */
    public void watch(JoinEventViewModel viewModel) {
        viewModel.addPropertyChangeListener(evt -> {
            final JoinEventState state = viewModel.getState();
            refresh(state.getErrorMessage(), false, state.getMessage(), state.getEventId());
        });
    }

    /**
     * Refreshes after every leave. The event is gone when its author was the one who left.
     *
     * @param viewModel what the Leave Event presenter fills in
     */
    public void watch(LeaveEventViewModel viewModel) {
        viewModel.addPropertyChangeListener(evt -> {
            final LeaveEventState state = viewModel.getState();
            refresh(state.getErrorMessage(), state.isEventDeleted(), state.getMessage(), state.getEventId());
        });
    }

    /**
     * Refreshes after every edit. The event always still exists afterwards.
     *
     * @param viewModel what the Modify Event presenter fills in
     */
    public void watch(ModifyEventViewModel viewModel) {
        viewModel.addPropertyChangeListener(evt -> {
            final ModifyEventState state = viewModel.getState();
            refresh(state.getErrorMessage(), false, state.getMessage(), state.getEventId());
        });
    }

    /**
     * Refreshes after every delete. When it worked, the event is always gone.
     *
     * @param viewModel what the Delete Event presenter fills in
     */
    public void watch(DeleteEventViewModel viewModel) {
        viewModel.addPropertyChangeListener(evt -> {
            final DeleteEventState state = viewModel.getState();
            refresh(state.getErrorMessage(), true, state.getMessage(), state.getEventId());
        });
    }

    private void refresh(String errorMessage, boolean eventRemoved, String message, int eventId) {
        if (errorMessage != null) {
            viewEventViewModel.getState().setErrorMessage(errorMessage);
            viewEventViewModel.firePropertyChanged();
        }
        else if (eventRemoved) {
            closeDialog.run();
            reloadCalendar.accept(message);
        }
        else {
            reopenEvent.accept(eventId);
            reloadCalendar.accept(null);
        }
    }
}