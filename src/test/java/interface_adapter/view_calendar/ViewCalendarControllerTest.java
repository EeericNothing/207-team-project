package interface_adapter.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import use_case.view_calendar.ViewCalendarInputBoundary;
import use_case.view_calendar.ViewCalendarInputData;

class ViewCalendarControllerTest {

    @Test
    void executePassesTheCalendarIdToTheUseCase() {
        final RecordingInteractor interactor = new RecordingInteractor();

        new ViewCalendarController(interactor).execute(42);

        assertEquals(1, interactor.calls);
        assertEquals(42, interactor.received.getCalendarId());
    }

    /**
     * An input boundary that remembers what it was asked, so a test can check it.
     */
    private static final class RecordingInteractor implements ViewCalendarInputBoundary {

        private int calls;
        private ViewCalendarInputData received;

        @Override
        public void execute(ViewCalendarInputData inputData) {
            calls++;
            received = inputData;
        }
    }
}
