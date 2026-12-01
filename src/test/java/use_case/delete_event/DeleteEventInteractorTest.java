package use_case.delete_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static use_case.EventFixtures.eventBy;
import static use_case.EventFixtures.loggedInAs;
import static use_case.EventFixtures.user;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import entity.Event;
import entity.User;
import use_case.DataAccessException;

/**
 * Tests the rules of Use Case 11, Deleting Events.
 */
class DeleteEventInteractorTest {

    private final User author = user(1, "eric");
    private final User other = user(2, "shawn");
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void theAuthorDeletesTheEvent() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);
        event.joinEvent(other);

        new DeleteEventInteractor(events, loggedInAs(author), presenter)
                .execute(new DeleteEventInputData(event.getId()));

        assertNull(presenter.error);
        assertEquals("Study", presenter.deletedName);
        assertNull(events.get(event.getId()));
    }

    @Test
    void someoneWhoIsNotTheAuthorCannotDelete() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);
        event.joinEvent(other);

        new DeleteEventInteractor(events, loggedInAs(other), presenter)
                .execute(new DeleteEventInputData(event.getId()));

        assertEquals("Only the author of an event can delete it.", presenter.error);
        assertNotNull(events.get(event.getId()));
    }

    @Test
    void deletingAMissingEventIsReported() {
        new DeleteEventInteractor(new InMemoryEventDataAccessObject(), loggedInAs(author), presenter)
                .execute(new DeleteEventInputData(99));

        assertEquals("This event no longer exists.", presenter.error);
    }

    @Test
    void unreachableStorageLeavesTheEventInPlace() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject() {
            @Override
            public void delete(int eventId) {
                throw new DataAccessException("down");
            }
        };
        final Event event = eventBy(events, author);

        new DeleteEventInteractor(events, loggedInAs(author), presenter)
                .execute(new DeleteEventInputData(event.getId()));

        assertEquals("The event could not be deleted. Nothing was changed.", presenter.error);
        assertNotNull(events.get(event.getId()));
    }

    /**
     * A presenter that remembers what it was told, so a test can check it.
     */
    private static final class RecordingPresenter implements DeleteEventOutputBoundary {

        private String error;
        private String deletedName;

        @Override
        public void prepareSuccessView(DeleteEventOutputData outputData) {
            deletedName = outputData.getEventName();
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
