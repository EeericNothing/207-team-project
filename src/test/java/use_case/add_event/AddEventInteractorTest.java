package use_case.add_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.EventFixtures.CALENDAR_ID;
import static use_case.EventFixtures.END;
import static use_case.EventFixtures.START;
import static use_case.EventFixtures.loggedInAs;
import static use_case.EventFixtures.user;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import entity.Event;
import use_case.DataAccessException;

/**
 * Tests the rules of Use Case 9, Adding Events.
 */
class AddEventInteractorTest {

    private final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void addedEventIsStoredAndItsAuthorIsAttending() {
        final entity.User shawn = user(7, "shawn");
        interactor(events, shawn).execute(new AddEventInputData(CALENDAR_ID, "Study", "Chapter 3", START, END));

        assertNull(presenter.error);
        final Event stored = events.get(presenter.eventId);
        assertNotNull(stored);
        assertEquals("Study", stored.getEventName());
        assertTrue(stored.isAuthor(shawn));
        assertTrue(stored.isAttending(shawn));
        assertEquals(CALENDAR_ID, events.getCalendarId(stored.getId()));
    }

    @Test
    void noTimeSelectedIsInvalidAndNothingIsStored() {
        interactor(events, user(7, "shawn")).execute(new AddEventInputData(CALENDAR_ID, "Study", "", null, null));

        assertEquals("Invalid Time Selected", presenter.error);
        assertNull(events.get(1));
    }

    @Test
    void endBeforeStartIsInvalid() {
        interactor(events, user(7, "shawn")).execute(new AddEventInputData(CALENDAR_ID, "Study", "", END, START));

        assertEquals("Invalid Time Selected", presenter.error);
        assertNull(events.get(1));
    }

    @Test
    void blankNameIsRefused() {
        interactor(events, user(7, "shawn")).execute(new AddEventInputData(CALENDAR_ID, "   ", "", START, END));

        assertEquals("Please give the event a name.", presenter.error);
        assertNull(events.get(1));
    }

    @Test
    void missingDescriptionIsStoredAsEmpty() {
        interactor(events, user(7, "shawn")).execute(new AddEventInputData(CALENDAR_ID, "Study", null, START, END));

        assertEquals("", events.get(presenter.eventId).getEventDescription());
    }

    @Test
    void nobodyLoggedInCannotAddEvents() {
        interactor(events, null).execute(new AddEventInputData(CALENDAR_ID, "Study", "", START, END));

        assertEquals("You must be logged in to add an event.", presenter.error);
        assertNull(events.get(1));
    }

    @Test
    void unreachableStorageIsReported() {
        final InMemoryEventDataAccessObject broken = new InMemoryEventDataAccessObject() {
            @Override
            public Event save(Event event, int calendarId) {
                throw new DataAccessException("down");
            }
        };
        interactor(broken, user(7, "shawn")).execute(new AddEventInputData(CALENDAR_ID, "Study", "", START, END));

        assertEquals("The event could not be saved. Please try again.", presenter.error);
    }

    private AddEventInteractor interactor(AddEventDataAccessInterface store, entity.User loggedIn) {
        return new AddEventInteractor(store, loggedInAs(loggedIn), presenter);
    }

    /**
     * A presenter that remembers what it was told, so a test can check it.
     */
    private static final class RecordingPresenter implements AddEventOutputBoundary {

        private String error;
        private int eventId;

        @Override
        public void prepareSuccessView(AddEventOutputData outputData) {
            eventId = outputData.getEventId();
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
