package interface_adapter.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import use_case.view_calendar.ViewMyCalendarInputBoundary;

class ViewMyCalendarControllerTest {

    @Test
    void executeAsksTheUseCaseToOpenMyCalendar() {
        final int[] calls = {0};
        final ViewMyCalendarInputBoundary interactor = () -> calls[0]++;

        new ViewMyCalendarController(interactor).execute();

        assertEquals(1, calls[0]);
    }
}
