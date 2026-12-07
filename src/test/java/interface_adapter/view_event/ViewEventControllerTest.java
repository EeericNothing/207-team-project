package interface_adapter.view_event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import use_case.view_event.ViewEventInputBoundary;
import use_case.view_event.ViewEventInputData;

class ViewEventControllerTest {

    @Test
    void executePassesTheEventAndCalendarIdsToTheUseCase() {
        final RecordingInteractor interactor = new RecordingInteractor();

        new ViewEventController(interactor).execute(100, 10);

        assertEquals(1, interactor.calls);
        assertEquals(100, interactor.received.getEventId());
        assertEquals(10, interactor.received.getCalendarId());
    }

    /**
     * An input boundary that remembers what it was asked, so a test can check it.
     */
    private static final class RecordingInteractor implements ViewEventInputBoundary {

        private int calls;
        private ViewEventInputData received;

        @Override
        public void execute(ViewEventInputData inputData) {
            calls++;
            received = inputData;
        }
    }
}
