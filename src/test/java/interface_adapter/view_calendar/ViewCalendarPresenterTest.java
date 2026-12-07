package interface_adapter.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.ViewManagerModel;
import use_case.view_calendar.EventSummary;
import use_case.view_calendar.ViewCalendarOutputData;

class ViewCalendarPresenterTest {

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    private CalendarViewModel calendarViewModel;
    private ViewManagerModel viewManagerModel;
    private ViewCalendarPresenter presenter;
    private int calendarNotifications;
    private int viewManagerNotifications;

    @BeforeEach
    void setUp() {
        calendarViewModel = new CalendarViewModel();
        viewManagerModel = new ViewManagerModel();
        presenter = new ViewCalendarPresenter(calendarViewModel, viewManagerModel);
        calendarNotifications = 0;
        viewManagerNotifications = 0;
        calendarViewModel.addPropertyChangeListener(event -> calendarNotifications++);
        viewManagerModel.addPropertyChangeListener(event -> viewManagerNotifications++);
    }

    @Test
    void successFillsTheStateAndShowsTheCalendarScreen() {
        presenter.prepareSuccessView(new ViewCalendarOutputData(10, "CSC207 team",
                List.of(new EventSummary(100, "Standup", MONDAY_9AM, MONDAY_9AM.plusHours(1))),
                List.of("alice", "Bob")));

        final CalendarState state = calendarViewModel.getState();
        assertEquals(10, state.getCalendarId());
        assertEquals("CSC207 team", state.getCalendarName());
        assertEquals(List.of("alice", "Bob"), state.getMemberNames());
        assertEquals(1, state.getEvents().size());
        final CalendarEventItem item = state.getEvents().get(0);
        assertEquals(100, item.getEventId());
        assertEquals("Standup", item.getName());
        assertEquals(MONDAY_9AM, item.getStart());
        assertEquals(MONDAY_9AM.plusHours(1), item.getEnd());
        assertNull(state.getErrorMessage());
        assertEquals(CalendarViewModel.VIEW_NAME, viewManagerModel.getState());
        assertEquals(1, calendarNotifications);
        assertEquals(1, viewManagerNotifications);
    }

    @Test
    void anEventWithinOneDayShowsTheDayOnce() {
        presenter.prepareSuccessView(outputWithOneEvent(MONDAY_9AM, MONDAY_9AM.plusMinutes(90)));

        assertEquals("Mon Nov 23, 09:00 - 10:30", firstItem().getTimeLabel());
    }

    @Test
    void anEventCrossingMidnightShowsBothDays() {
        final LocalDateTime start = LocalDateTime.of(2026, 11, 23, 23, 0);

        presenter.prepareSuccessView(outputWithOneEvent(start, start.plusHours(2)));

        assertEquals("Mon Nov 23, 23:00 - Tue Nov 24, 01:00", firstItem().getTimeLabel());
    }

    @Test
    void aCalendarWithNoEventsGivesAnEmptyList() {
        presenter.prepareSuccessView(new ViewCalendarOutputData(10, "Empty", List.of(), List.of("alice")));

        assertTrue(calendarViewModel.getState().getEvents().isEmpty());
        assertNull(calendarViewModel.getState().getErrorMessage());
    }

    @Test
    void openingAnotherCalendarReplacesWhatWasThere() {
        presenter.prepareSuccessView(outputWithOneEvent(MONDAY_9AM, MONDAY_9AM.plusHours(1)));

        presenter.prepareSuccessView(new ViewCalendarOutputData(11, "Other", List.of(), List.of("Bob")));

        final CalendarState state = calendarViewModel.getState();
        assertEquals(11, state.getCalendarId());
        assertEquals("Other", state.getCalendarName());
        assertTrue(state.getEvents().isEmpty());
        assertEquals(List.of("Bob"), state.getMemberNames());
    }

    @Test
    void failureSetsTheMessageAndLeavesTheScreenAlone() {
        presenter.prepareFailView("You are not a member of this calendar.");

        assertEquals("You are not a member of this calendar.", calendarViewModel.getState().getErrorMessage());
        assertNull(viewManagerModel.getState());
        assertEquals(1, calendarNotifications);
        assertEquals(0, viewManagerNotifications);
    }

    @Test
    void failureKeepsTheCalendarAlreadyShown() {
        presenter.prepareSuccessView(outputWithOneEvent(MONDAY_9AM, MONDAY_9AM.plusHours(1)));

        presenter.prepareFailView("Could not load the calendar. Please try again.");

        assertEquals("CSC207 team", calendarViewModel.getState().getCalendarName());
        assertEquals(1, calendarViewModel.getState().getEvents().size());
    }

    @Test
    void aLaterSuccessClearsTheErrorMessage() {
        presenter.prepareFailView("Could not load the calendar. Please try again.");

        presenter.prepareSuccessView(outputWithOneEvent(MONDAY_9AM, MONDAY_9AM.plusHours(1)));

        assertNull(calendarViewModel.getState().getErrorMessage());
    }

    @Test
    void successClearsARequestedRefresh() {
        calendarViewModel.getState().setRefreshRequested(true);

        presenter.prepareSuccessView(outputWithOneEvent(MONDAY_9AM, MONDAY_9AM.plusHours(1)));

        assertFalse(calendarViewModel.getState().isRefreshRequested());
    }

    private CalendarEventItem firstItem() {
        return calendarViewModel.getState().getEvents().get(0);
    }

    private static ViewCalendarOutputData outputWithOneEvent(LocalDateTime start, LocalDateTime end) {
        return new ViewCalendarOutputData(10, "CSC207 team",
                List.of(new EventSummary(100, "Standup", start, end)), List.of("alice"));
    }
}
