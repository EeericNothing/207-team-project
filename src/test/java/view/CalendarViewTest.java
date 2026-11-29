package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_calendar.CalendarEventItem;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;

/**
 * Tests that the calendar screen shows what its view model's state says. The panel is
 * built but never put in a window, so these run without a display.
 */
class CalendarViewTest {

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    private CalendarViewModel viewModel;
    private CalendarView view;

    @BeforeEach
    void setUp() {
        viewModel = new CalendarViewModel();
        view = new CalendarView(viewModel);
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
    void listsEachEventWithItsTimeInOrder() {
        final CalendarState state = viewModel.getState();
        state.setCalendarName("CSC207 team");
        state.setEvents(List.of(
                new CalendarEventItem(1, "Standup", MONDAY_9AM, MONDAY_9AM.plusMinutes(30),
                        "Mon Nov 23, 09:00 - 09:30"),
                new CalendarEventItem(2, "Review", MONDAY_9AM.plusDays(1), MONDAY_9AM.plusDays(1).plusHours(1),
                        "Tue Nov 24, 09:00 - 10:00")));

        viewModel.firePropertyChanged();

        assertEquals(List.of("Standup (Mon Nov 23, 09:00 - 09:30)", "Review (Tue Nov 24, 09:00 - 10:00)"),
                view.getEventLines());
    }

    @Test
    void listsTheMembers() {
        viewModel.getState().setMemberNames(List.of("alice", "Bob"));

        viewModel.firePropertyChanged();

        assertEquals(List.of("alice", "Bob"), view.getMemberLines());
    }

    @Test
    void aCalendarWithNoEventsSaysSo() {
        viewModel.getState().setCalendarName("Empty");

        viewModel.firePropertyChanged();

        assertEquals(List.of(CalendarViewModel.NO_EVENTS_LABEL), view.getEventLines());
    }

    @Test
    void anotherStateReplacesWhatWasShown() {
        final CalendarState state = viewModel.getState();
        state.setCalendarName("First");
        state.setMemberNames(List.of("alice"));
        state.setEvents(List.of(new CalendarEventItem(1, "Standup", MONDAY_9AM, MONDAY_9AM.plusHours(1), "label")));
        viewModel.firePropertyChanged();

        state.setCalendarName("Second");
        state.setMemberNames(List.of("Bob"));
        state.setEvents(List.of());
        viewModel.firePropertyChanged();

        assertEquals("Second", view.getCalendarNameText());
        assertEquals(List.of("Bob"), view.getMemberLines());
        assertEquals(List.of(CalendarViewModel.NO_EVENTS_LABEL), view.getEventLines());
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
}
