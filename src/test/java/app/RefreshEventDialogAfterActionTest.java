package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.delete_event.DeleteEventViewModel;
import interface_adapter.join_event.JoinEventViewModel;
import interface_adapter.leave_event.LeaveEventViewModel;
import interface_adapter.modify_event.ModifyEventViewModel;
import interface_adapter.view_event.ViewEventViewModel;

/**
 * Tests what happens to the event dialog and the calendar after a join, leave, edit or delete.
 * Nothing here needs a display: what the refresher would do to the screen is recorded instead.
 */
class RefreshEventDialogAfterActionTest {

    private JoinEventViewModel joinEventViewModel;
    private LeaveEventViewModel leaveEventViewModel;
    private ModifyEventViewModel modifyEventViewModel;
    private DeleteEventViewModel deleteEventViewModel;
    private ViewEventViewModel viewEventViewModel;
    private List<String> calls;
    private List<String> reloadMessages;
    private int dialogNotifications;

    @BeforeEach
    void setUp() {
        joinEventViewModel = new JoinEventViewModel();
        leaveEventViewModel = new LeaveEventViewModel();
        modifyEventViewModel = new ModifyEventViewModel();
        deleteEventViewModel = new DeleteEventViewModel();
        viewEventViewModel = new ViewEventViewModel();
        calls = new ArrayList<>();
        reloadMessages = new ArrayList<>();
        dialogNotifications = 0;
        viewEventViewModel.addPropertyChangeListener(event -> dialogNotifications++);

        final RefreshEventDialogAfterAction refresher = new RefreshEventDialogAfterAction(viewEventViewModel,
            () -> calls.add("close"), id -> calls.add("reopen " + id),
            message -> {
                calls.add("reload");
                reloadMessages.add(message);
            });
        refresher.watch(joinEventViewModel);
        refresher.watch(leaveEventViewModel);
        refresher.watch(modifyEventViewModel);
        refresher.watch(deleteEventViewModel);
    }

    @Test
    void aSuccessfulJoinOpensTheSameEventAgainAndReloadsTheCalendar() {
        joinEventViewModel.succeeded("You joined the event.", 100, "Standup");

        assertEquals(List.of("reopen 100", "reload"), calls);
        assertNull(reloadMessages.get(0));
        assertEquals(0, dialogNotifications);
    }

    @Test
    void anAttendeeLeavingOpensTheSameEventAgainAndReloadsTheCalendar() {
        leaveEventViewModel.succeeded("You left the event.", 100, "Standup", false);

        assertEquals(List.of("reopen 100", "reload"), calls);
        assertNull(reloadMessages.get(0));
    }

    @Test
    void leavingAnEventTheUserAuthoredClosesTheDialogAndReloadsWithTheMessage() {
        leaveEventViewModel.succeeded("You left your own event, so it was deleted.", 100, "Standup", true);

        assertEquals(List.of("close", "reload"), calls);
        assertEquals("You left your own event, so it was deleted.", reloadMessages.get(0));
    }

    @Test
    void aSuccessfulEditOpensTheSameEventAgainAndReloadsTheCalendar() {
        modifyEventViewModel.succeeded("Event updated.", 100, "Standup");

        assertEquals(List.of("reopen 100", "reload"), calls);
    }

    @Test
    void aSuccessfulDeleteClosesTheDialogAndReloadsWithTheMessage() {
        deleteEventViewModel.succeeded("Event deleted.", 100, "Standup");

        assertEquals(List.of("close", "reload"), calls);
        assertEquals("Event deleted.", reloadMessages.get(0));
    }

    @Test
    void aFailureIsShownInTheDialogAndNothingElseChanges() {
        joinEventViewModel.failed("You could not be added to the event. Nothing was changed.");

        assertEquals("You could not be added to the event. Nothing was changed.",
            viewEventViewModel.getState().getErrorMessage());
        assertEquals(1, dialogNotifications);
        assertTrue(calls.isEmpty());
    }

    @Test
    void aFailedDeleteIsShownInTheDialogAndTheDialogStaysOpen() {
        deleteEventViewModel.failed("Only the author of an event can delete it.");

        assertEquals("Only the author of an event can delete it.",
            viewEventViewModel.getState().getErrorMessage());
        assertTrue(calls.isEmpty());
    }

    @Test
    void aLaterSuccessAfterAFailureDoesNotKeepTheOldReason() {
        leaveEventViewModel.failed("Something went wrong.");
        leaveEventViewModel.succeeded("You left the event.", 100, "Standup", false);

        assertEquals(List.of("reopen 100", "reload"), calls);
    }

    @Test
    void eachActionOnlyAffectsItsOwnViewModel() {
        joinEventViewModel.succeeded("You joined the event.", 100, "Standup");

        assertNull(leaveEventViewModel.getState().getMessage());
        assertNull(deleteEventViewModel.getState().getMessage());
        assertEquals("You joined the event.", joinEventViewModel.getState().getMessage());
    }
}