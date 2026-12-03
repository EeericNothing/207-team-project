package use_case.join_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * Tests the rules of Use Case 12, Join Events.
 */
class JoinEventInteractorTest {

    private final User author = user(1, "eric");
    private final User joiner = user(2, "shawn");
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void joiningAddsTheUserToTheEvent() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new JoinEventInteractor(events, loggedInAs(joiner), presenter).execute(new JoinEventInputData(event.getId()));

        assertNull(presenter.error);
        assertEquals(event.getId(), presenter.joinedId);
        assertTrue(events.get(event.getId()).isAttending(joiner));
        assertTrue(events.get(event.getId()).isAttending(author));
    }

    @Test
    void alreadyAttendingIsRefusedAndAttendeesStayTheSame() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new JoinEventInteractor(events, loggedInAs(author), presenter).execute(new JoinEventInputData(event.getId()));

        assertEquals("You are already attending this event.", presenter.error);
        assertEquals(1, events.get(event.getId()).getAttendeeIDs().size());
    }

    @Test
    void joiningAMissingEventIsReported() {
        new JoinEventInteractor(new InMemoryEventDataAccessObject(), loggedInAs(joiner), presenter)
                .execute(new JoinEventInputData(99));

        assertEquals("This event no longer exists.", presenter.error);
    }

    @Test
    void failureToStoreLeavesTheEventUnchanged() {
        final InMemoryEventDataAccessObject events = storeThatCannotUpdate();
        final Event event = eventBy(events, author);

        new JoinEventInteractor(events, loggedInAs(joiner), presenter).execute(new JoinEventInputData(event.getId()));

        assertEquals("You could not be added to the event. Nothing was changed.", presenter.error);
        assertFalse(events.get(event.getId()).isAttending(joiner));
    }

    @Test
    void nobodyLoggedInCannotJoin() {
        new JoinEventInteractor(new InMemoryEventDataAccessObject(), loggedInAs(null), presenter)
                .execute(new JoinEventInputData(1));

        assertEquals("You must be logged in to join an event.", presenter.error);
    }

    /**
     * A presenter that remembers what it was told, so a test can check it.
     */
    private static final class RecordingPresenter implements JoinEventOutputBoundary {

        private String error;
        private int joinedId;

        @Override
        public void prepareSuccessView(JoinEventOutputData outputData) {
            joinedId = outputData.getEventId();
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
