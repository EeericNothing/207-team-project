package use_case.modify_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static use_case.EventFixtures.END;
import static use_case.EventFixtures.START;
import static use_case.EventFixtures.eventBy;
import static use_case.EventFixtures.loggedInAs;
import static use_case.EventFixtures.storeThatCannotUpdate;
import static use_case.EventFixtures.user;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import entity.Event;
import entity.User;

/**
 * Tests the rules of Use Case 10, Modifying Events.
 */
class ModifyEventInteractorTest {

    private static final LocalDateTime NEW_START = LocalDateTime.of(2026, 12, 2, 14, 0);
    private static final LocalDateTime NEW_END = LocalDateTime.of(2026, 12, 2, 15, 30);

    private final User author = user(1, "eric");
    private final User other = user(2, "shawn");
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void theAuthorChangesNameDescriptionAndTime() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new ModifyEventInteractor(events, loggedInAs(author), presenter).execute(
                new ModifyEventInputData(event.getId(), "Exam prep", "Bring notes", NEW_START, NEW_END));

        assertNull(presenter.error);
        final Event changed = events.get(event.getId());
        assertEquals("Exam prep", changed.getEventName());
        assertEquals("Bring notes", changed.getEventDescription());
        assertEquals(NEW_START, changed.getTime().getStart());
        assertEquals(NEW_END, changed.getTime().getEnd());
    }

    @Test
    void someoneWhoIsNotTheAuthorCannotEdit() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new ModifyEventInteractor(events, loggedInAs(other), presenter).execute(
                new ModifyEventInputData(event.getId(), "Hijacked", "", NEW_START, NEW_END));

        assertEquals("Only the author of an event can edit it.", presenter.error);
        assertEquals("Study", events.get(event.getId()).getEventName());
    }

    @Test
    void anInvalidTimeLeavesTheEventUnchanged() {
        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event event = eventBy(events, author);

        new ModifyEventInteractor(events, loggedInAs(author), presenter).execute(
                new ModifyEventInputData(event.getId(), "Exam prep", "", NEW_END, NEW_START));

        assertEquals("Invalid Time Selected", presenter.error);
        assertEquals("Study", events.get(event.getId()).getEventName());
        assertEquals(START, events.get(event.getId()).getTime().getStart());
    }

    @Test
    void failureToStoreRestoresTheOldDetails() {
        final InMemoryEventDataAccessObject events = storeThatCannotUpdate();
        final Event event = eventBy(events, author);

        new ModifyEventInteractor(events, loggedInAs(author), presenter).execute(
                new ModifyEventInputData(event.getId(), "Exam prep", "New", NEW_START, NEW_END));

        assertEquals("The changes could not be saved. The event is unchanged.", presenter.error);
        final Event unchanged = events.get(event.getId());
        assertEquals("Study", unchanged.getEventName());
        assertEquals("Chapter 3", unchanged.getEventDescription());
        assertEquals(START, unchanged.getTime().getStart());
        assertEquals(END, unchanged.getTime().getEnd());
    }

    @Test
    void editingAMissingEventIsReported() {
        new ModifyEventInteractor(new InMemoryEventDataAccessObject(), loggedInAs(author), presenter).execute(
                new ModifyEventInputData(99, "Exam prep", "", NEW_START, NEW_END));

        assertEquals("This event no longer exists.", presenter.error);
    }

    /**
     * A presenter that remembers what it was told, so a test can check it.
     */
    private static final class RecordingPresenter implements ModifyEventOutputBoundary {

        private String error;

        @Override
        public void prepareSuccessView(ModifyEventOutputData outputData) {
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
