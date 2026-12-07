package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_event.ViewEventState;
import interface_adapter.view_event.ViewEventViewModel;

/**
 * Tests that the event content shows what its view model's state says. The panel is built but
 * never put in a window, so these run without a display.
 */
class EventViewTest {

    private ViewEventViewModel viewModel;
    private EventView view;

    @BeforeEach
    void setUp() {
        viewModel = new ViewEventViewModel();
        view = new EventView(viewModel);
    }

    @Test
    void showsEveryDetailOfTheEvent() {
        open(100, "Standup", "Daily sync", true);

        assertEquals("Standup", view.getTitleText());
        assertEquals("Mon Nov 23, 09:00", view.getStartText());
        assertEquals("Mon Nov 23, 10:00", view.getEndText());
        assertEquals("alice", view.getAuthorText());
        assertEquals("Daily sync", view.getDescriptionText());
        assertEquals("alice, Bob", view.getAttendeesText());
    }

    @Test
    void anEventWithNoDescriptionLeavesTheAreaBlank() {
        open(100, "Standup", "", false);

        assertEquals("", view.getDescriptionText());
    }

    @Test
    void saysWhetherTheUserIsAttending() {
        open(100, "Standup", "", true);
        assertEquals("You are attending", view.getAttendingText());

        open(100, "Standup", "", false);
        assertEquals("You are not attending", view.getAttendingText());
    }

    @Test
    void theOneButtonSaysJoinWhenNotAttendingAndLeaveWhenAttending() {
        open(100, "Standup", "", false);
        assertEquals("Join", view.getAttendButtonText());

        open(100, "Standup", "", true);
        assertEquals("Leave", view.getAttendButtonText());

        open(100, "Standup", "", false);
        assertEquals("Join", view.getAttendButtonText());
    }

    @Test
    void theButtonIsDisabledUntilTheActionItWouldRunIsGiven() {
        open(100, "Standup", "", false);
        assertFalse(view.isAttendEnabled());

        view.setLeaveAction(id -> { });
        assertFalse(view.isAttendEnabled());

        view.setJoinAction(id -> { });
        assertTrue(view.isAttendEnabled());

        open(100, "Standup", "", true);
        assertTrue(view.isAttendEnabled());
    }

    @Test
    void theButtonFollowsTheActionForTheCurrentAttendance() {
        open(100, "Standup", "", true);
        assertEquals("Leave", view.getAttendButtonText());
        assertFalse(view.isAttendEnabled());

        view.setJoinAction(id -> { });
        assertFalse(view.isAttendEnabled());

        view.setLeaveAction(id -> { });
        assertTrue(view.isAttendEnabled());
    }

    @Test
    void pressingItWhileNotAttendingJoinsAndNeverLeaves() {
        final List<Integer> joined = new ArrayList<>();
        final List<Integer> left = new ArrayList<>();
        view.setJoinAction(joined::add);
        view.setLeaveAction(left::add);
        open(100, "Standup", "", false);

        view.pressAttend();

        assertEquals(List.of(100), joined);
        assertTrue(left.isEmpty());
    }

    @Test
    void pressingItWhileAttendingLeavesAndNeverJoins() {
        final List<Integer> joined = new ArrayList<>();
        final List<Integer> left = new ArrayList<>();
        view.setJoinAction(joined::add);
        view.setLeaveAction(left::add);
        open(100, "Standup", "", true);

        view.pressAttend();

        assertEquals(List.of(100), left);
        assertTrue(joined.isEmpty());
    }

    @Test
    void theSameButtonJoinsThenLeavesAsTheStateChanges() {
        final List<String> calls = new ArrayList<>();
        view.setJoinAction(id -> {
            calls.add("join " + id);
            open(id, "Standup", "", true);
        });
        view.setLeaveAction(id -> {
            calls.add("leave " + id);
            open(id, "Standup", "", false);
        });
        open(100, "Standup", "", false);

        view.pressAttend();
        assertEquals("Leave", view.getAttendButtonText());
        view.pressAttend();
        assertEquals("Join", view.getAttendButtonText());

        assertEquals(List.of("join 100", "leave 100"), calls);
    }

    @Test
    void deleteShowsOnlyToTheAuthor() {
        open(100, "Standup", "", true, false);
        assertFalse(view.isDeleteShown());

        open(100, "Standup", "", true, true);
        assertTrue(view.isDeleteShown());

        open(101, "Review", "", false, false);
        assertFalse(view.isDeleteShown());
    }

    @Test
    void deleteIsDisabledUntilAnActionIsGiven() {
        open(100, "Standup", "", true, true);
        assertFalse(view.isDeleteEnabled());

        view.setDeleteAction(id -> { });

        assertTrue(view.isDeleteEnabled());
    }

    @Test
    void pressingDeleteAsksFirstAndGivesTheEventIdToTheActionWhenTheUserAgrees() {
        final List<Integer> deleted = new ArrayList<>();
        view.setDeleteAction(deleted::add);
        view.setDeleteConfirmation(() -> true);
        open(100, "Standup", "", true, true);

        view.pressDelete();

        assertEquals(List.of(100), deleted);
    }

    @Test
    void pressingDeleteDoesNothingWhenTheUserDoesNotAgree() {
        final List<Integer> deleted = new ArrayList<>();
        view.setDeleteAction(deleted::add);
        view.setDeleteConfirmation(() -> false);
        open(100, "Standup", "", true, true);

        view.pressDelete();

        assertTrue(deleted.isEmpty());
    }

    @Test
    void showsTheReasonAnActionFailedAndClearsItWhenThereIsNone() {
        open(100, "Standup", "", false);
        assertEquals(" ", view.getErrorText());

        viewModel.getState().setErrorMessage("This event no longer exists.");
        viewModel.firePropertyChanged();
        assertEquals("This event no longer exists.", view.getErrorText());

        viewModel.getState().setErrorMessage("");
        viewModel.firePropertyChanged();
        assertEquals(" ", view.getErrorText());
    }

    @Test
    void pressingCloseRunsTheCloseAction() {
        final int[] closes = {0};
        view.setCloseAction(() -> closes[0]++);

        view.pressClose();

        assertEquals(1, closes[0]);
    }

    @Test
    void anotherEventReplacesWhatWasShown() {
        open(100, "Standup", "Daily sync", true);

        open(101, "Review", "", false);

        assertEquals("Review", view.getTitleText());
        assertEquals("", view.getDescriptionText());
    }

    private void open(int eventId, String name, String description, boolean attending) {
        open(eventId, name, description, attending, false);
    }

    private void open(int eventId, String name, String description, boolean attending, boolean author) {
        final ViewEventState state = viewModel.getState();
        state.setEventId(eventId);
        state.setName(name);
        state.setDescription(description);
        state.setStartText("Mon Nov 23, 09:00");
        state.setEndText("Mon Nov 23, 10:00");
        state.setAuthorName("alice");
        state.setAttendeesText("alice, Bob");
        state.setAttending(attending);
        state.setAuthor(author);
        state.setOpen(true);
        viewModel.firePropertyChanged();
    }
}
