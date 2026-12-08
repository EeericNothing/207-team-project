package use_case.notify_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.modify_event.ModifyEventInputData;
import use_case.modify_event.ModifyEventInteractor;
import use_case.modify_event.ModifyEventOutputBoundary;
import use_case.modify_event.ModifyEventOutputData;

/** Tests failure isolation around the durable event-write boundary. */
class NotificationCommitSemanticsTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 7, 10, 0);

    @Test
    void failedWriteCannotEmitAChangeEmail() {
        final Store store = new Store();
        final Event event = store.event();
        final List<NotifyEventInputData> notifications = new ArrayList<>();
        final Outcome outcome = new Outcome();
        store.failWrite = true;
        new ModifyEventInteractor(store, () -> user(1), outcome, notifications::add)
                .execute(request(event.getId(), "After"));
        assertTrue(notifications.isEmpty());
        assertFalse(outcome.success);
        assertEquals("Before", store.get(event.getId()).getEventName());
    }

    @Test
    void emailOutageLeavesTheSavedChangeAndRecordsEveryRecipient() {
        final Store store = new Store();
        final Event event = store.event();
        final List<Integer> recorded = new ArrayList<>();
        final Outcome outcome = new Outcome();
        final NotifyEventOutputData[] result = new NotifyEventOutputData[1];
        final NotifyEventInteractor notify = new NotifyEventInteractor(NotificationCommitSemanticsTest::user,
                (to, subject, body) -> {
                    assertEquals("After", store.get(event.getId()).getEventName());
                    throw new DataAccessException("service offline");
                }, (change, id, reason) -> recorded.add(id), value -> result[0] = value);
        new ModifyEventInteractor(store, () -> user(1), outcome, notify).execute(request(event.getId(), "After"));
        assertTrue(outcome.success);
        assertEquals(List.of(2, 3), recorded);
        assertEquals(Set.of(1, 2, 3), event.getAttendeeIDs());
        assertEquals("After", event.getEventName());
        assertEquals(0, result[0].getNotifiedCount());
        assertTrue(result[0].isAllFailuresRecorded());
    }

    @Test
    void lookupAndFailureLogOutagesDoNotPreventRemainingRecipients() {
        final List<String> sent = new ArrayList<>();
        final NotifyEventOutputData[] result = new NotifyEventOutputData[1];
        final NotifyEventInteractor notify = new NotifyEventInteractor(id -> {
            if (id == 2) {
                throw new DataAccessException("account service offline");
            }
            return user(id);
        }, (to, subject, body) -> sent.add(to), (change, id, reason) -> {
            throw new DataAccessException("disk full");
        }, value -> result[0] = value);
        notify.execute(new NotifyEventInputData(7, "Demo", 1, Set.of(1, 2, 3),
                NotifyEventInputData.ChangeType.CANCELLED));
        assertEquals(List.of("user3@example.com"), sent);
        assertEquals(Set.of(2), result[0].getFailedAttendees().keySet());
        assertFalse(result[0].isAllFailuresRecorded());
    }

    @Test
    void cancellationSnapshotSurvivesCallerMutation() {
        final Set<Integer> attendees = new HashSet<>(Set.of(1, 2));
        final NotifyEventInputData change = new NotifyEventInputData(7, "Demo", 1, attendees,
                NotifyEventInputData.ChangeType.CANCELLED);
        attendees.clear();
        final List<String> sent = new ArrayList<>();
        new NotifyEventInteractor(NotificationCommitSemanticsTest::user,
                (to, subject, body) -> sent.add(to), (input, id, reason) -> { }, result -> { }).execute(change);
        assertEquals(List.of("user2@example.com"), sent);
    }

    @Test
    void notifierFailureDoesNotTurnASavedEditIntoAnEventFailure() {
        final Store store = new Store();
        final Event event = store.event();
        final Outcome outcome = new Outcome();
        new ModifyEventInteractor(store, () -> user(1), outcome, change -> {
            throw new DataAccessException("notification failure");
        }).execute(request(event.getId(), "After"));
        assertTrue(outcome.success);
        assertEquals("After", event.getEventName());
        assertNull(outcome.error);
    }

    private static User user(int id) {
        return new User(id, "user" + id, "pw", "user" + id + "@example.com", new ArrayList<>());
    }

    private static ModifyEventInputData request(int id, String name) {
        return new ModifyEventInputData(id, name, "", START, START.plusHours(1));
    }

    private static final class Store extends InMemoryEventDataAccessObject {
        private boolean failWrite;

        private Event event() {
            final Event event = save(new Event(0, "Before", "", new TimeSlot(START, START.plusHours(1)), 1), 9);
            event.replaceAttendees(Set.of(1, 2, 3));
            return event;
        }

        @Override
        public void update(Event event) {
            if (failWrite) {
                throw new DataAccessException("storage offline");
            }
            super.update(event);
        }
    }

    private static final class Outcome implements ModifyEventOutputBoundary {
        private boolean success;
        private String error;

        @Override
        public void prepareSuccessView(ModifyEventOutputData result) {
            success = true;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }
}
