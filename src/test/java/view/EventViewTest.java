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
    void joinShowsOnlyWhenNotAttendingAndLeaveOnlyWhenAttending() {
        open(100, "Standup", "", false);
        assertTrue(view.isJoinShown());
        assertFalse(view.isLeaveShown());

        open(100, "Standup", "", true);
        assertFalse(view.isJoinShown());
        assertTrue(view.isLeaveShown());
    }

    @Test
    void joinAndLeaveAreDisabledUntilAnActionIsGiven() {
        open(100, "Standup", "", false);
        assertFalse(view.isJoinEnabled());
        assertFalse(view.isLeaveEnabled());

        view.setJoinAction(id -> { });
        view.setLeaveAction(id -> { });

        assertTrue(view.isJoinEnabled());
        assertTrue(view.isLeaveEnabled());
    }

    @Test
    void pressingJoinGivesTheEventIdToTheAction() {
        final List<Integer> joined = new ArrayList<>();
        view.setJoinAction(joined::add);
        open(100, "Standup", "", false);

        view.pressJoin();

        assertEquals(List.of(100), joined);
    }

    @Test
    void pressingLeaveGivesTheEventIdToTheAction() {
        final List<Integer> left = new ArrayList<>();
        view.setLeaveAction(left::add);
        open(100, "Standup", "", true);

        view.pressLeave();

        assertEquals(List.of(100), left);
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
        final ViewEventState state = viewModel.getState();
        state.setEventId(eventId);
        state.setName(name);
        state.setDescription(description);
        state.setStartText("Mon Nov 23, 09:00");
        state.setEndText("Mon Nov 23, 10:00");
        state.setAuthorName("alice");
        state.setAttendeesText("alice, Bob");
        state.setAttending(attending);
        state.setJoinVisible(!attending);
        state.setLeaveVisible(attending);
        state.setOpen(true);
        viewModel.firePropertyChanged();
    }
}
