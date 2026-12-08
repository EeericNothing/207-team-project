package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.event.EventViewModel;
import interface_adapter.view_event.ViewEventViewModel;

/**
 * Tests what happens to the event dialog and the calendar after a join or a leave. Nothing here
 * needs a display: what the listener would do to the screen is recorded instead.
 */
class RefreshEventDialogAfterActionTest {

    private EventViewModel eventViewModel;
    private ViewEventViewModel viewEventViewModel;
    private List<String> calls;
    private List<String> reloadMessages;
    private int dialogNotifications;

    @BeforeEach
    void setUp() {
        eventViewModel = new EventViewModel();
        viewEventViewModel = new ViewEventViewModel();
        calls = new ArrayList<>();
        reloadMessages = new ArrayList<>();
        dialogNotifications = 0;
        viewEventViewModel.addPropertyChangeListener(event -> dialogNotifications++);
        eventViewModel.addPropertyChangeListener(new RefreshEventDialogAfterAction(eventViewModel,
                viewEventViewModel, () -> calls.add("close"), id -> calls.add("reopen " + id),
                message -> {
                    calls.add("reload");
                    reloadMessages.add(message);
                }));
    }

    @Test
    void aSuccessfulJoinOrLeaveOpensTheSameEventAgainAndReloadsTheCalendar() {
        eventViewModel.succeeded("You joined the event.", 100, "Standup", false);

        assertEquals(List.of("reopen 100", "reload"), calls);
        assertNull(reloadMessages.get(0));
        assertEquals(0, dialogNotifications);
    }

    @Test
    void leavingAnEventTheUserAuthoredClosesTheDialogAndReloadsWithTheMessage() {
        eventViewModel.succeeded("You left your own event, so it was deleted.", 100, "Standup", true);

        assertEquals(List.of("close", "reload"), calls);
        assertEquals("You left your own event, so it was deleted.", reloadMessages.get(0));
    }

    @Test
    void aFailureIsShownInTheDialogAndNothingElseChanges() {
        eventViewModel.failed("You could not be added to the event. Nothing was changed.");

        assertEquals("You could not be added to the event. Nothing was changed.",
                viewEventViewModel.getState().getErrorMessage());
        assertEquals(1, dialogNotifications);
        assertTrue(calls.isEmpty());
    }

    @Test
    void aLaterSuccessAfterAFailureDoesNotKeepTheOldReason() {
        eventViewModel.failed("Something went wrong.");
        eventViewModel.succeeded("You left the event.", 100, "Standup", false);

        assertEquals(List.of("reopen 100", "reload"), calls);
    }
}
