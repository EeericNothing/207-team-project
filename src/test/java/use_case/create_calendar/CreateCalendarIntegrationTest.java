package use_case.create_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.PlainTextPasswordHasher;
import entity.CommonUserFactory;
import entity.SharedCalendar;
import entity.User;
import interface_adapter.create_calendar.CreateCalendarController;

/** Verifies that a controller submission creates a calendar in the in-memory store. */
class CreateCalendarIntegrationTest {

    @Test
    void savesAnEmptyCalendarWithTheCreatorAsItsOnlyMember() {
        final User creator = new CommonUserFactory().createStored(7, "eric", "eric@example.com", "account-password");
        final InMemoryCalendarDataAccessObject calendars = new InMemoryCalendarDataAccessObject();
        final RecordingPresenter presenter = new RecordingPresenter();
        final String password = "calendar-password";
        final CreateCalendarController controller = new CreateCalendarController(
                new CreateCalendarInteractor(() -> creator, calendars, new PlainTextPasswordHasher(), presenter));

        controller.execute("Study group", password);

        assertNotNull(presenter.result, "The controller submission should produce a success result");
        final int calendarId = presenter.result.getCalendarId();
        final SharedCalendar savedCalendar = calendars.findById(calendarId).orElseThrow();
        assertEquals(calendarId, savedCalendar.getCalendarId());
        assertEquals("Study group", presenter.result.getCalendarName());
        assertEquals("Study group", savedCalendar.getCalendarName());
        assertEquals(password, savedCalendar.getCalendarPassword());
        assertEquals(Set.of(creator.getId()), savedCalendar.getMemberIds());
        assertTrue(savedCalendar.getEventIDs().isEmpty());
    }

    /** Captures the success result and fails the test if the use case reports an error. */
    private static final class RecordingPresenter implements CreateCalendarOutputBoundary {

        private CreateCalendarOutputData result;

        @Override
        public void prepareSuccessView(CreateCalendarOutputData output) {
            result = output;
        }

        @Override
        public void prepareFailView(String message) {
            fail(message);
        }
    }
}
