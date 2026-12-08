package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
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

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);
    private static final String NAME_REQUIRED = "Please give the event a name.";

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
    void editShowsOnlyToTheAuthor() {
        open(100, "Standup", "", true, false);
        assertFalse(view.isEditShown());

        open(100, "Standup", "", true, true);
        assertTrue(view.isEditShown());

        open(101, "Review", "", false, false);
        assertFalse(view.isEditShown());
    }

    @Test
    void editIsDisabledUntilAnActionIsGiven() {
        open(100, "Standup", "", true, true);
        assertFalse(view.isEditEnabled());

        view.setEditAction((id, name, description, start, end) -> { });

        assertTrue(view.isEditEnabled());
    }

    @Test
    void theEditFormStartsFromTheEventsCurrentDetails() {
        final List<EventEditForm> shown = new ArrayList<>();
        view.setEditAction((id, name, description, start, end) -> { });
        view.setEditPrompt(form -> {
            shown.add(form);
            return false;
        });
        open(100, "Standup", "Daily sync", true, true);

        view.pressEdit();

        assertEquals(1, shown.size());
        assertEquals("Standup", shown.get(0).getEventName());
        assertEquals("Daily sync", shown.get(0).getDescription());
        assertEquals(MONDAY_9AM, shown.get(0).getStart());
        assertEquals(MONDAY_9AM.plusHours(1), shown.get(0).getEnd());
    }

    @Test
    void savingHandsTheChosenDetailsToTheEditAction() {
        final List<String> saved = new ArrayList<>();
        view.setEditAction((id, name, description, start, end) ->
                saved.add(id + " " + name + " " + description + " " + start + " " + end));
        view.setEditPrompt(form -> {
            form.setEventName("Planning");
            form.setDescription("Sprint planning");
            form.setStart(MONDAY_9AM.plusHours(2));
            form.setEnd(MONDAY_9AM.plusHours(3));
            return true;
        });
        open(100, "Standup", "Daily sync", true, true);

        view.pressEdit();

        assertEquals(List.of("100 Planning Sprint planning 2026-11-23T11:00 2026-11-23T12:00"), saved);
    }

    @Test
    void cancellingTheEditSavesNothing() {
        final List<Integer> saved = new ArrayList<>();
        view.setEditAction((id, name, description, start, end) -> saved.add(id));
        view.setEditPrompt(form -> {
            form.setEventName("Planning");
            return false;
        });
        open(100, "Standup", "", true, true);

        view.pressEdit();

        assertTrue(saved.isEmpty());
    }

    @Test
    void aRejectedEditKeepsTheFormOpenWithTheReasonUntilItIsFixed() {
        final List<String> saved = new ArrayList<>();
        final List<String> errorsShown = new ArrayList<>();
        view.setEditAction((id, name, description, start, end) -> {
            saved.add(name);
            if (name.trim().isEmpty()) {
                viewModel.getState().setErrorMessage(NAME_REQUIRED);
            }
        });
        final String[] typed = {"", "Planning"};
        final int[] round = {0};
        view.setEditPrompt(form -> {
            errorsShown.add(form.getErrorText());
            form.setEventName(typed[round[0]++]);
            return true;
        });
        open(100, "Standup", "", true, true);

        view.pressEdit();

        assertEquals(List.of("", "Planning"), saved);
        assertEquals(List.of(" ", NAME_REQUIRED), errorsShown);
    }

    @Test
    void givingUpAfterARejectedEditClearsTheReasonFromTheDialog() {
        view.setEditAction((id, name, description, start, end) -> {
            viewModel.getState().setErrorMessage(NAME_REQUIRED);
            viewModel.firePropertyChanged();
        });
        final int[] round = {0};
        view.setEditPrompt(form -> round[0]++ == 0);
        open(100, "Standup", "", true, true);

        view.pressEdit();

        assertEquals(" ", view.getErrorText());
        assertEquals("", viewModel.getState().getErrorMessage());
    }

    @Test
    void aDayThatDoesNotExistIsCaughtBeforeAnythingIsSaved() {
        final List<Integer> saved = new ArrayList<>();
        final List<String> errorsShown = new ArrayList<>();
        view.setEditAction((id, name, description, start, end) -> saved.add(id));
        final int[] round = {0};
        view.setEditPrompt(form -> {
            errorsShown.add(form.getErrorText());
            if (round[0]++ == 0) {
                form.selectStartDay(2026, 2, 30);
                return true;
            }
            return false;
        });
        open(100, "Standup", "", true, true);

        view.pressEdit();

        assertTrue(saved.isEmpty());
        assertEquals(List.of(" ", "Please choose a date that exists."), errorsShown);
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
        state.setStart(MONDAY_9AM);
        state.setEnd(MONDAY_9AM.plusHours(1));
        state.setAuthorName("alice");
        state.setAttendeesText("alice, Bob");
        state.setAttending(attending);
        state.setAuthor(author);
        state.setOpen(true);
        viewModel.firePropertyChanged();
    }
}