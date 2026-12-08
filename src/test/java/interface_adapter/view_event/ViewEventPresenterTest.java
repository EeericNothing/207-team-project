package interface_adapter.view_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.ViewManagerModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.view_event.ViewEventOutputData;

class ViewEventPresenterTest {

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);
    private static final String GONE_MESSAGE = "That event no longer exists. The calendar will refresh.";
    private static final String FAIL_MESSAGE = "Could not load the event. Please try again.";

    private ViewEventViewModel viewEventViewModel;
    private CalendarViewModel calendarViewModel;
    private ViewEventPresenter presenter;
    private int eventNotifications;
    private int calendarNotifications;

    @BeforeEach
    void setUp() {
        viewEventViewModel = new ViewEventViewModel();
        calendarViewModel = new CalendarViewModel();
        presenter = new ViewEventPresenter(viewEventViewModel, calendarViewModel);
        eventNotifications = 0;
        calendarNotifications = 0;
        viewEventViewModel.addPropertyChangeListener(event -> eventNotifications++);
        calendarViewModel.addPropertyChangeListener(event -> calendarNotifications++);
    }

    @Test
    void successFillsEveryFieldAndOpensTheDialog() {
        presenter.prepareSuccessView(new ViewEventOutputData(100, "Standup", "Daily sync",
                MONDAY_9AM, MONDAY_9AM.plusMinutes(90), "alice", List.of("alice", "Bob"), true, true));

        final ViewEventState state = viewEventViewModel.getState();
        assertEquals(100, state.getEventId());
        assertEquals("Standup", state.getName());
        assertEquals("Daily sync", state.getDescription());
        assertEquals("Mon Nov 23, 09:00", state.getStartText());
        assertEquals("Mon Nov 23, 10:30", state.getEndText());
        assertEquals(MONDAY_9AM, state.getStart());
        assertEquals(MONDAY_9AM.plusMinutes(90), state.getEnd());
        assertEquals("alice", state.getAuthorName());
        assertEquals(List.of("alice", "Bob"), state.getAttendeeNames());
        assertEquals("alice, Bob", state.getAttendeesText());
        assertTrue(state.isAttending());
        assertTrue(state.isAuthor());
        assertTrue(state.isOpen());
        assertEquals(1, eventNotifications);
        assertEquals(0, calendarNotifications);
    }

    @Test
    void anEventCrossingMidnightWritesBothDays() {
        final LocalDateTime start = LocalDateTime.of(2026, 11, 23, 23, 0);

        presenter.prepareSuccessView(output(start, start.plusHours(2), List.of(), false));

        assertEquals("Mon Nov 23, 23:00", viewEventViewModel.getState().getStartText());
        assertEquals("Tue Nov 24, 01:00", viewEventViewModel.getState().getEndText());
    }

    @Test
    void noAttendeesSaysSo() {
        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of(), false));

        assertEquals("No attendees yet", viewEventViewModel.getState().getAttendeesText());
        assertTrue(viewEventViewModel.getState().getAttendeeNames().isEmpty());
    }

    @Test
    void successTellsTheDialogWhetherTheUserIsAttending() {
        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), false));
        assertFalse(viewEventViewModel.getState().isAttending());

        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));
        assertTrue(viewEventViewModel.getState().isAttending());
    }

    @Test
    void successClearsTheReasonAnEarlierJoinOrLeaveFailed() {
        viewEventViewModel.getState().setErrorMessage("You are already attending this event.");

        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));

        assertEquals("", viewEventViewModel.getState().getErrorMessage());
    }

    @Test
    void eventNotFoundAsksTheCalendarToRefreshAndKeepsTheDialogClosed() {
        presenter.prepareEventNotFoundView(10, GONE_MESSAGE);

        final CalendarState calendarState = calendarViewModel.getState();
        assertEquals(GONE_MESSAGE, calendarState.getErrorMessage());
        assertTrue(calendarState.isRefreshRequested());
        assertFalse(viewEventViewModel.getState().isOpen());
        assertEquals(1, calendarNotifications);
        assertEquals(0, eventNotifications);
    }

    @Test
    void failureShowsTheMessageWithoutARefreshAndKeepsTheDialogClosed() {
        presenter.prepareFailView(FAIL_MESSAGE);

        final CalendarState calendarState = calendarViewModel.getState();
        assertEquals(FAIL_MESSAGE, calendarState.getErrorMessage());
        assertFalse(calendarState.isRefreshRequested());
        assertFalse(viewEventViewModel.getState().isOpen());
        assertEquals(1, calendarNotifications);
        assertEquals(0, eventNotifications);
    }

    @Test
    void failureAfterEventNotFoundDoesNotAskForAnotherRefresh() {
        presenter.prepareEventNotFoundView(10, GONE_MESSAGE);

        presenter.prepareFailView(FAIL_MESSAGE);

        assertFalse(calendarViewModel.getState().isRefreshRequested());
    }

    @Test
    void failureClosesADialogThatWasOpen() {
        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));

        presenter.prepareFailView(FAIL_MESSAGE);

        assertFalse(viewEventViewModel.getState().isOpen());
        assertEquals(2, eventNotifications);
    }

    @Test
    void removalDuringAnOpenDialogTellsItToCloseAndRefreshesTheCalendar() {
        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));

        presenter.prepareEventNotFoundView(10, GONE_MESSAGE);

        assertFalse(viewEventViewModel.getState().isOpen());
        assertEquals(2, eventNotifications);
        assertTrue(calendarViewModel.getState().isRefreshRequested());
    }

    @Test
    void aLaterSuccessOpensTheDialogAndLeavesTheCalendarStateAlone() {
        presenter.prepareEventNotFoundView(10, GONE_MESSAGE);

        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), false));

        assertTrue(viewEventViewModel.getState().isOpen());
        assertEquals("Bob", viewEventViewModel.getState().getAttendeesText());
        assertEquals(GONE_MESSAGE, calendarViewModel.getState().getErrorMessage());
        assertTrue(calendarViewModel.getState().isRefreshRequested());
        assertEquals(1, calendarNotifications);
    }

    @Test
    void openingAnotherEventReplacesWhatWasThere() {
        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));

        presenter.prepareSuccessView(new ViewEventOutputData(101, "Review", "", MONDAY_9AM.plusDays(1),
                MONDAY_9AM.plusDays(1).plusHours(1), "carol", List.of(), false, false));

        final ViewEventState state = viewEventViewModel.getState();
        assertEquals(101, state.getEventId());
        assertEquals("Review", state.getName());
        assertEquals("", state.getDescription());
        assertEquals("carol", state.getAuthorName());
        assertEquals("No attendees yet", state.getAttendeesText());
        assertFalse(state.isAttending());
        assertFalse(state.isAuthor());
    }

    @Test
    void neverChangesWhichScreenIsShowing() {
        final ViewManagerModel viewManagerModel = new ViewManagerModel();
        final int[] viewManagerNotifications = {0};
        viewManagerModel.addPropertyChangeListener(event -> viewManagerNotifications[0]++);

        presenter.prepareSuccessView(output(MONDAY_9AM, MONDAY_9AM.plusHours(1), List.of("Bob"), true));
        presenter.prepareEventNotFoundView(10, GONE_MESSAGE);
        presenter.prepareFailView(FAIL_MESSAGE);

        assertNull(viewManagerModel.getState());
        assertEquals(0, viewManagerNotifications[0]);
    }

    private static ViewEventOutputData output(LocalDateTime start, LocalDateTime end,
                                              List<String> attendees, boolean attending) {
        return new ViewEventOutputData(100, "Standup", "Daily sync", start, end, "alice",
                attendees, attending, false);
    }
}
