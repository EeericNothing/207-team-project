package use_case.view_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.NoCurrentUserException;

/**
 * Tests My Calendar, the logged-in user's own events (Use Case 8, Calendar View).
 */
class ViewMyCalendarInteractorTest {

    private static final int ALICE_ID = 1;
    private static final int BOB_ID = 2;
    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    private final CommonUserFactory userFactory = new CommonUserFactory();
    private InMemoryCalendarDataAccessObject calendars;
    private InMemoryUserDataAccessObject session;
    private RecordingPresenter presenter;
    private User alice;

    @BeforeEach
    void setUp() {
        calendars = new InMemoryCalendarDataAccessObject();
        session = new InMemoryUserDataAccessObject();
        presenter = new RecordingPresenter();
        alice = userFactory.createStored(ALICE_ID, "alice", "alice@example.com", "pw");
        session.setCurrentUser(alice);
    }

    @Test
    void showsEventsTheUserCreatedAndEventsTheyJoinedButNotOthers() {
        calendars.saveEvent(new Event(1, "Created", "", slot(MONDAY_9AM), ALICE_ID));
        final Event joined = new Event(2, "Joined", "", slot(MONDAY_9AM.plusDays(1)), BOB_ID);
        joined.joinEvent(alice);
        calendars.saveEvent(joined);
        calendars.saveEvent(new Event(3, "Bob only", "", slot(MONDAY_9AM.plusDays(2)), BOB_ID));

        open(calendars);

        assertNull(presenter.failure);
        assertEquals(List.of("Created", "Joined"), names(presenter.success.getEvents()));
    }

    @Test
    void eventsTheUserLeftAreNotShown() {
        final Event left = new Event(1, "Left", "", slot(MONDAY_9AM), BOB_ID);
        left.joinEvent(alice);
        left.leaveEvent(alice);
        calendars.saveEvent(left);

        open(calendars);

        assertTrue(presenter.success.getEvents().isEmpty());
    }

    @Test
    void listsOnlyTheLoggedInUserAsTheMemberAndHasNoCalendarName() {
        open(calendars);

        assertEquals(List.of("alice"), presenter.success.getMemberNames());
        assertEquals("", presenter.success.getCalendarName());
        assertEquals(ViewMyCalendarInteractor.MY_CALENDAR_ID, presenter.success.getCalendarId());
    }

    @Test
    void eventsComeBackSortedByStartTime() {
        calendars.saveEvent(new Event(1, "Later", "", slot(MONDAY_9AM.plusDays(1)), ALICE_ID));
        calendars.saveEvent(new Event(2, "Earlier", "", slot(MONDAY_9AM), ALICE_ID));

        open(calendars);

        assertEquals(List.of("Earlier", "Later"), names(presenter.success.getEvents()));
    }

    @Test
    void storageThatCannotBeReachedFailsWithCouldNotLoad() {
        open(userId -> {
            throw new DataAccessException("down");
        });

        assertNull(presenter.success);
        assertEquals(ViewMyCalendarInteractor.COULD_NOT_LOAD_MESSAGE, presenter.failure);
    }

    @Test
    void nobodyLoggedInIsAWiringBug() {
        session.setCurrentUser(null);

        assertThrows(NoCurrentUserException.class, () -> open(calendars));
        assertFalse(presenter.called());
    }

    private void open(ViewMyCalendarDataAccessInterface storage) {
        new ViewMyCalendarInteractor(storage, session, presenter).execute();
    }

    private static TimeSlot slot(LocalDateTime start) {
        return new TimeSlot(start, start.plusHours(1));
    }

    private static List<String> names(List<EventSummary> events) {
        final List<String> names = new ArrayList<>();
        for (EventSummary event : events) {
            names.add(event.getName());
        }
        return names;
    }

    /**
     * An output boundary that remembers what it was told.
     */
    private static final class RecordingPresenter implements ViewCalendarOutputBoundary {

        private ViewCalendarOutputData success;
        private String failure;

        @Override
        public void prepareSuccessView(ViewCalendarOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failure = errorMessage;
        }

        private boolean called() {
            return success != null || failure != null;
        }
    }
}
