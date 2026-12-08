package use_case.view_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.NoCurrentUserException;

/**
 * Tests the rules of Use Case 13, Event View.
 */
class ViewEventInteractorTest {

    private static final int CALENDAR_ID = 10;
    private static final int EVENT_ID = 100;
    private static final int ALICE_ID = 1;
    private static final int BOB_ID = 2;
    private static final int OUTSIDER_ID = 3;
    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    private final CommonUserFactory userFactory = new CommonUserFactory();
    private InMemoryCalendarDataAccessObject store;
    private InMemoryUserDataAccessObject session;
    private RecordingPresenter presenter;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        store = new InMemoryCalendarDataAccessObject();
        session = new InMemoryUserDataAccessObject();
        presenter = new RecordingPresenter();
        alice = userFactory.createStored(ALICE_ID, "alice", "alice@example.com", "pw");
        bob = userFactory.createStored(BOB_ID, "Bob", "bob@example.com", "pw");
        store.saveUsername(ALICE_ID, "alice");
        store.saveUsername(BOB_ID, "Bob");
        session.setCurrentUser(alice);
        saveCalendar(Set.of(ALICE_ID, BOB_ID), List.of(EVENT_ID));
    }

    @Test
    void successShowsTheEventsDetails() {
        store.saveEvent(event(EVENT_ID, "Standup", "Daily sync", ALICE_ID));

        open(store);

        assertNull(presenter.failure);
        final ViewEventOutputData output = presenter.success;
        assertEquals(EVENT_ID, output.getEventId());
        assertEquals("Standup", output.getName());
        assertEquals("Daily sync", output.getDescription());
        assertEquals(MONDAY_9AM, output.getStart());
        assertEquals(MONDAY_9AM.plusHours(1), output.getEnd());
        assertEquals("alice", output.getAuthorName());
        assertEquals(List.of("alice"), output.getAttendeeNames());
    }

    @Test
    void attendeeNamesAreSortedAlphabetically() {
        final Event event = event(EVENT_ID, "Standup", "", ALICE_ID);
        event.joinEvent(bob);
        store.saveEvent(event);

        open(store);

        assertEquals(List.of("alice", "Bob"), presenter.success.getAttendeeNames());
    }

    @Test
    void attendingIsTrueOnlyWhenTheUserIsAnAttendee() {
        store.saveEvent(event(EVENT_ID, "Standup", "", BOB_ID));

        open(store);
        assertFalse(presenter.success.isAttending());

        final Event joined = event(EVENT_ID, "Standup", "", BOB_ID);
        joined.joinEvent(alice);
        store.saveEvent(joined);

        open(store);
        assertTrue(presenter.success.isAttending());
    }

    @Test
    void authorIsTrueOnlyForTheCreator() {
        store.saveEvent(event(EVENT_ID, "Standup", "", ALICE_ID));
        open(store);
        assertTrue(presenter.success.isAuthor());

        store.saveEvent(event(EVENT_ID, "Standup", "", BOB_ID));
        open(store);
        assertFalse(presenter.success.isAuthor());
        assertEquals("Bob", presenter.success.getAuthorName());
    }

    @Test
    void aMissingDescriptionBecomesAnEmptyString() {
        store.saveEvent(event(EVENT_ID, "Standup", null, ALICE_ID));

        open(store);

        assertEquals("", presenter.success.getDescription());
    }

    @Test
    void anEventWithNoAttendeesGivesAnEmptyList() {
        final Event event = event(EVENT_ID, "Standup", "", ALICE_ID);
        event.leaveEvent(alice);
        store.saveEvent(event);

        open(store);

        assertNull(presenter.failure);
        assertTrue(presenter.success.getAttendeeNames().isEmpty());
    }

    @Test
    void anAuthorWithNoStoredUsernameIsShownAsUnknown() {
        store.saveEvent(event(EVENT_ID, "Standup", "", 99));

        open(store);

        assertEquals("Unknown user", presenter.success.getAuthorName());
    }

    @Test
    void aDeletedEventReportsNotFoundWithTheCalendarToRefresh() {
        open(store);

        assertNull(presenter.success);
        assertNull(presenter.failure);
        assertEquals(CALENDAR_ID, presenter.notFoundCalendarId);
        assertEquals(ViewEventInteractor.EVENT_NOT_FOUND_MESSAGE, presenter.notFoundMessage);
    }

    @Test
    void anEventNoLongerOnTheCalendarReportsNotFound() {
        store.saveEvent(event(EVENT_ID, "Standup", "", ALICE_ID));
        saveCalendar(Set.of(ALICE_ID), List.of());

        open(store);

        assertNull(presenter.success);
        assertEquals(CALENDAR_ID, presenter.notFoundCalendarId);
    }

    @Test
    void anUnknownCalendarFails() {
        store.saveEvent(event(EVENT_ID, "Standup", "", ALICE_ID));

        new ViewEventInteractor(store, session, presenter).execute(new ViewEventInputData(EVENT_ID, 999));

        assertEquals(ViewEventInteractor.CALENDAR_NOT_FOUND_MESSAGE, presenter.failure);
        assertNull(presenter.success);
    }

    @Test
    void aUserWhoIsNotAMemberCannotOpenTheEvent() {
        store.saveEvent(event(EVENT_ID, "Standup", "", ALICE_ID));
        session.setCurrentUser(userFactory.createStored(OUTSIDER_ID, "eve", "eve@example.com", "pw"));

        open(store);

        assertEquals(ViewEventInteractor.NOT_A_MEMBER_MESSAGE, presenter.failure);
        assertNull(presenter.success);
    }

    @Test
    void storageFailingReportsACouldNotLoadFailure() {
        open(new ThrowingDataAccess());

        assertEquals(ViewEventInteractor.COULD_NOT_LOAD_MESSAGE, presenter.failure);
        assertNull(presenter.success);
    }

    @Test
    void nobodyLoggedInIsAWiringBug() {
        session.setCurrentUser(null);

        assertThrows(NoCurrentUserException.class, () -> open(store));
    }

    @Test
    void viewingAnEventChangesNothing() {
        final Event event = event(EVENT_ID, "Standup", "Daily sync", ALICE_ID);
        event.joinEvent(bob);
        store.saveEvent(event);
        final Set<Integer> attendeesBefore = Set.copyOf(event.getAttendeeIDs());
        final List<Integer> eventIdsBefore = List.copyOf(store.getCalendar(CALENDAR_ID).getEventIDs());

        open(store);

        assertEquals(attendeesBefore, event.getAttendeeIDs());
        assertEquals("Standup", event.getEventName());
        assertEquals("Daily sync", event.getEventDescription());
        assertEquals(MONDAY_9AM, event.getTime().getStart());
        assertEquals(eventIdsBefore, store.getCalendar(CALENDAR_ID).getEventIDs());
    }

    private void open(ViewEventDataAccessInterface dataAccess) {
        new ViewEventInteractor(dataAccess, session, presenter)
                .execute(new ViewEventInputData(EVENT_ID, CALENDAR_ID));
    }

    private void saveCalendar(Set<Integer> memberIds, List<Integer> eventIds) {
        store.saveCalendar(new SharedCalendar(CALENDAR_ID, "CSC207 team", "secret", memberIds, eventIds));
    }

    private static Event event(int id, String name, String description, int authorId) {
        return new Event(id, name, description, new TimeSlot(MONDAY_9AM, MONDAY_9AM.plusHours(1)), authorId);
    }

    /** Stands in for storage that is down. */
    private static final class ThrowingDataAccess implements ViewEventDataAccessInterface {

        @Override
        public Event getEvent(int eventId) {
            throw new DataAccessException("down");
        }

        @Override
        public SharedCalendar getCalendar(int calendarId) {
            throw new DataAccessException("down");
        }

        @Override
        public Map<Integer, String> getUsernames(Set<Integer> userIds) {
            throw new DataAccessException("down");
        }
    }

    /** Records what the interactor sent, instead of showing it. */
    private static final class RecordingPresenter implements ViewEventOutputBoundary {

        private ViewEventOutputData success;
        private String failure;
        private Integer notFoundCalendarId;
        private String notFoundMessage;

        @Override
        public void prepareSuccessView(ViewEventOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareEventNotFoundView(int calendarId, String errorMessage) {
            notFoundCalendarId = calendarId;
            notFoundMessage = errorMessage;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failure = errorMessage;
        }
    }
}
