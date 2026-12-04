package use_case.leave_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.EventFixtures.eventBy;
import static use_case.EventFixtures.loggedInAs;
import static use_case.EventFixtures.storeThatCannotUpdate;
import static use_case.EventFixtures.user;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import entity.Event;
import entity.User;

/**
 * Tests the rules of Use Case 14, Leave Event.
 */
class LeaveEventInteractorTest {

    private final User author = user(1, "eric");
    private final User attendee = user(2, "shawn");
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void anAttendeeLeavesAndTheEventRemains() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);
        event.joinEvent(attendee);
        events.update(event);

        new LeaveEventInteractor(events, loggedInAs(attendee), presenter)
                .execute(new LeaveEventInputData(event.getId()));

        assertNull(presenter.error);
        assertFalse(presenter.eventDeleted);
        assertNotNull(events.get(event.getId()));
        assertFalse(events.get(event.getId()).isAttending(attendee));
        assertTrue(events.get(event.getId()).isAttending(author));
    }

    @Test
    void theAuthorLeavingDeletesTheEvent() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);
        event.joinEvent(attendee);
        events.update(event);

        new LeaveEventInteractor(events, loggedInAs(author), presenter)
                .execute(new LeaveEventInputData(event.getId()));

        assertTrue(presenter.eventDeleted);
        assertNull(events.get(event.getId()));
    }

    @Test
    void leavingAnEventYouAreNotInIsRefused() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new LeaveEventInteractor(events, loggedInAs(attendee), presenter)
                .execute(new LeaveEventInputData(event.getId()));

        assertEquals("You are not attending this event.", presenter.error);
        assertNotNull(events.get(event.getId()));
    }

    @Test
    void failureToStoreKeepsTheUserInTheEvent() {
        final InMemoryEventDataAccessObject events = storeThatCannotUpdate();
        final Event event = eventBy(events, author);
        event.joinEvent(attendee);

        new LeaveEventInteractor(events, loggedInAs(attendee), presenter)
                .execute(new LeaveEventInputData(event.getId()));

        assertEquals("You could not be removed from the event. Nothing was changed.", presenter.error);
        assertTrue(events.get(event.getId()).isAttending(attendee));
    }

    @Test
    void leavingAMissingEventIsReported() {
        new LeaveEventInteractor(new InMemoryEventDataAccessObject(), loggedInAs(attendee), presenter)
                .execute(new LeaveEventInputData(99));

        assertEquals("This event no longer exists.", presenter.error);
    }

    /**
     * A presenter that remembers what it was told, so a test can check it.
     */
    private static final class RecordingPresenter implements LeaveEventOutputBoundary {

        private String error;
        private boolean eventDeleted;

        @Override
        public void prepareSuccessView(LeaveEventOutputData outputData) {
            eventDeleted = outputData.isEventDeleted();
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
