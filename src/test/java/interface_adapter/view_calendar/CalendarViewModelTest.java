package interface_adapter.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class CalendarViewModelTest {

    @Test
    void startsWithAnEmptyState() {
        final CalendarState state = new CalendarViewModel().getState();

        assertNotNull(state);
        assertEquals("", state.getCalendarName());
        assertTrue(state.getEvents().isEmpty());
        assertTrue(state.getMemberNames().isEmpty());
        assertNull(state.getErrorMessage());
    }

    @Test
    void isShownUnderTheCalendarViewName() {
        assertEquals("calendar", new CalendarViewModel().getViewName());
    }

    @Test
    void listenersHearAboutChangesToTheState() {
        final CalendarViewModel viewModel = new CalendarViewModel();
        final List<Object> heard = new ArrayList<>();
        viewModel.addPropertyChangeListener(event -> heard.add(event.getNewValue()));

        viewModel.firePropertyChanged();

        assertEquals(1, heard.size());
        assertSame(viewModel.getState(), heard.get(0));
    }
}
