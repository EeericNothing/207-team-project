package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_calendar.CalendarEventItem;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import view.week_grid.LaidOutBlock;

/**
 * Tests that the calendar screen shows what its view model's state says. The panel is
 * built but never put in a window, so these run without a display. The clock is fixed
 * on Wednesday 25 November 2026, so "this week" is 23 to 29 November.
 */
class CalendarViewTest {

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);
    private static final String THIS_WEEK = "Nov 23 - Nov 29, 2026";
    private static final String NEXT_WEEK = "Nov 30 - Dec 6, 2026";
    private static final String LAST_WEEK = "Nov 16 - Nov 22, 2026";

    private CalendarViewModel viewModel;
    private CalendarView view;

    @BeforeEach
    void setUp() {
        final Clock clock = Clock.fixed(LocalDateTime.of(2026, 11, 25, 12, 0).toInstant(ZoneOffset.UTC),
                ZoneId.of("UTC"));
        viewModel = new CalendarViewModel();
        view = new CalendarView(viewModel, clock);
    }

    @Test
    void isShownUnderTheCalendarViewName() {
        assertEquals("calendar", view.getViewName());
    }

    @Test
    void showsTheNameAndIdOfTheCalendar() {
        final CalendarState state = viewModel.getState();
        state.setCalendarId(10);
        state.setCalendarName("CSC207 team");

        viewModel.firePropertyChanged();

        assertEquals("CSC207 team", view.getCalendarNameText());
        assertEquals("Calendar ID: 10", view.getCalendarIdText());
    }

    @Test
    void myCalendarIsTitledAndHasNoAddEventButton() {
        viewModel.firePropertyChanged();

        assertEquals("My Calendar", view.getCalendarNameText());
        assertFalse(view.isAddEventVisible());
    }

    @Test
    void aSharedCalendarShowsTheAddEventButton() {
        viewModel.getState().setCalendarId(10);
        viewModel.getState().setCalendarName("CSC207 team");

        viewModel.firePropertyChanged();

        assertTrue(view.isAddEventVisible());
    }

    @Test
    void showsTheEventsOfThisWeekAsBlocks() {
        showEvents(10, item(1, "Standup", MONDAY_9AM, MONDAY_9AM.plusMinutes(30)),
                item(2, "Review", MONDAY_9AM.plusDays(1), MONDAY_9AM.plusDays(1).plusHours(1)));

        assertEquals(THIS_WEEK, view.getWeekLabelText());
        assertEquals(List.of(1, 2), eventIds());
        assertEquals(List.of(0, 1), dayIndexes());
    }

    @Test
    void anEventOutsideTheShownWeekIsNotShown() {
        showEvents(10, item(1, "Later", MONDAY_9AM.plusDays(10), MONDAY_9AM.plusDays(10).plusHours(1)));

        assertTrue(view.getDisplayedBlocks().isEmpty());
    }

    @Test
    void navigatingMovesBetweenWeeksAndBackToToday() {
        showEvents(10, item(1, "Later", MONDAY_9AM.plusDays(7), MONDAY_9AM.plusDays(7).plusHours(1)));

        view.showNextWeek();
        assertEquals(NEXT_WEEK, view.getWeekLabelText());
        assertEquals(List.of(1), eventIds());

        view.showThisWeek();
        assertEquals(THIS_WEEK, view.getWeekLabelText());
        assertTrue(view.getDisplayedBlocks().isEmpty());

        view.showPreviousWeek();
        assertEquals(LAST_WEEK, view.getWeekLabelText());
    }

    @Test
    void refreshingTheSameCalendarKeepsTheChosenWeek() {
        showEvents(10);
        view.showNextWeek();

        showEvents(10);

        assertEquals(NEXT_WEEK, view.getWeekLabelText());
    }

    @Test
    void openingAnotherCalendarJumpsBackToThisWeek() {
        showEvents(10);
        view.showNextWeek();

        showEvents(11);

        assertEquals(THIS_WEEK, view.getWeekLabelText());
    }

    @Test
    void listsTheMembers() {
        viewModel.getState().setMemberNames(List.of("alice", "Bob"));

        viewModel.firePropertyChanged();

        assertEquals(List.of("alice", "Bob"), view.getMemberLines());
    }

    @Test
    void anotherStateReplacesWhatWasShown() {
        final CalendarState state = viewModel.getState();
        state.setCalendarId(10);
        state.setCalendarName("First");
        state.setMemberNames(List.of("alice"));
        state.setEvents(List.of(item(1, "Standup", MONDAY_9AM, MONDAY_9AM.plusHours(1))));
        viewModel.firePropertyChanged();

        state.setCalendarName("Second");
        state.setMemberNames(List.of("Bob"));
        state.setEvents(List.of());
        viewModel.firePropertyChanged();

        assertEquals("Second", view.getCalendarNameText());
        assertEquals(List.of("Bob"), view.getMemberLines());
        assertTrue(view.getDisplayedBlocks().isEmpty());
    }

    @Test
    void anErrorMessageAppearsInTheStatusLabelAndClearsLater() {
        viewModel.getState().setErrorMessage("You are not a member of this calendar.");
        viewModel.firePropertyChanged();
        assertEquals("You are not a member of this calendar.", view.getStatusText());

        viewModel.getState().setErrorMessage(null);
        viewModel.firePropertyChanged();
        assertEquals(" ", view.getStatusText());
    }

    @Test
    void pressingLogOutRunsTheLogoutAction() {
        final int[] presses = {0};
        view.setLogoutAction(() -> presses[0]++);

        view.pressLogOut();

        assertEquals(1, presses[0]);
    }

    @Test
    void aRequestedRefreshRunsTheRefreshActionOnceAndClearsTheRequest() {
        final int[] refreshes = {0};
        view.setRefreshAction(() -> refreshes[0]++);
        viewModel.getState().setRefreshRequested(true);

        viewModel.firePropertyChanged();
        viewModel.firePropertyChanged();

        assertEquals(1, refreshes[0]);
        assertFalse(viewModel.getState().isRefreshRequested());
    }

    @Test
    void aStateWithoutARefreshRequestDoesNotRefresh() {
        final int[] refreshes = {0};
        view.setRefreshAction(() -> refreshes[0]++);

        showEvents(10, item(1, "Standup", MONDAY_9AM, MONDAY_9AM.plusHours(1)));

        assertEquals(0, refreshes[0]);
    }

    @Test
    void theMessageThatExplainedARefreshStaysOnScreenAfterTheReload() {
        view.setRefreshAction(() -> {
            viewModel.getState().setErrorMessage(null);
            viewModel.firePropertyChanged();
        });
        viewModel.getState().setErrorMessage("That event no longer exists. The calendar will refresh.");
        viewModel.getState().setRefreshRequested(true);

        viewModel.firePropertyChanged();

        assertEquals("That event no longer exists. The calendar will refresh.", view.getStatusText());
    }

    @Test
    void aReloadThatFailsDoesNotAskForAnotherReload() {
        final int[] refreshes = {0};
        view.setRefreshAction(() -> {
            refreshes[0]++;
            viewModel.getState().setErrorMessage("Could not load the calendar. Please try again.");
            viewModel.firePropertyChanged();
        });
        viewModel.getState().setRefreshRequested(true);

        viewModel.firePropertyChanged();

        assertEquals(1, refreshes[0]);
    }

    private void showEvents(int calendarId, CalendarEventItem... items) {
        final CalendarState state = viewModel.getState();
        state.setCalendarId(calendarId);
        state.setCalendarName("CSC207 team");
        state.setEvents(List.of(items));
        viewModel.firePropertyChanged();
    }

    private List<Integer> eventIds() {
        final List<Integer> ids = new ArrayList<>();
        for (LaidOutBlock block : view.getDisplayedBlocks()) {
            ids.add(block.getBlock().getEventId());
        }
        return ids;
    }

    private List<Integer> dayIndexes() {
        final List<Integer> days = new ArrayList<>();
        for (LaidOutBlock block : view.getDisplayedBlocks()) {
            days.add(block.getBlock().getDayIndex());
        }
        return days;
    }

    private static CalendarEventItem item(int id, String name, LocalDateTime start, LocalDateTime end) {
        return new CalendarEventItem(id, name, start, end, "label");
    }
}
