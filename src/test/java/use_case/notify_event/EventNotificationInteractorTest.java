package use_case.notify_event;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import interface_adapter.notify_event.EventNotificationController;
import use_case.DataAccessException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class EventNotificationInteractorTest {
    private final Map<Integer, User> users = new HashMap<>();
    private final List<String> sent = new ArrayList<>();
    private final List<Integer> failedIds = new ArrayList<>();
    private EventNotificationOutputData result;

    @Test
    void changedEmailsExcludeActorAndIncludeEveryDistinctAttendee() {
        users.put(1, user(1, "one@example.com"));
        users.put(2, user(2, "two@example.com"));
        users.put(3, user(3, "three@example.com"));
        notifier(false, false).execute(request(EventNotificationInputData.Change.DETAILS_CHANGED, Set.of(1, 2, 3)));
        assertEquals(2, sent.size());
        assertTrue(sent.get(0).contains("details have changed"));
        assertTrue(sent.stream().noneMatch(message -> message.startsWith("one@example.com")));
        assertEquals(2, result.getSentCount());
    }
    @Test
    void cancellationSnapshotStillWorksAfterOriginalAttendeeListIsCleared() {
        users.put(2, user(2, "two@example.com"));
        final TimeSlot time = new TimeSlot(LocalDateTime.of(2026, 12, 7, 10, 0),
                LocalDateTime.of(2026, 12, 7, 11, 0));
        final Event event = new Event(9, "Study group", "", time, 1);
        event.replaceAttendees(Set.of(1, 2));
        final EventNotificationController controller = new EventNotificationController(notifier(false, false));
        final EventNotificationInputData snapshot = controller.snapshot(event, 1,
                EventNotificationInputData.Change.CANCELLED);
        event.replaceAttendees(Set.of());
        controller.execute(snapshot);
        assertEquals(1, sent.size());
        assertTrue(sent.get(0).contains("has been cancelled"));
    }
    @Test
    void missingEmailsDoNotPreventOtherAttendeesFromBeingNotified() {
        users.put(2, user(2, ""));
        users.put(3, user(3, "three@example.com"));
        notifier(false, false).execute(request(EventNotificationInputData.Change.DETAILS_CHANGED, Set.of(1, 2, 3, 4)));
        assertEquals(List.of(2, 4), failedIds);
        assertEquals(1, sent.size());
        assertEquals(Set.of(2, 4), result.getFailures().keySet());
    }
    @Test
    void emailOutageIsRecordedForEachAttendeeAndNeverThrowsIntoEventWrite() {
        users.put(2, user(2, "two@example.com"));
        users.put(3, user(3, "three@example.com"));
        assertDoesNotThrow(() -> notifier(true, false).execute(
                request(EventNotificationInputData.Change.CANCELLED, Set.of(1, 2, 3))));
        assertEquals(List.of(2, 3), failedIds);
        assertEquals(0, result.getSentCount());
        assertTrue(result.isFailuresRecorded());
    }
    @Test
    void failureLogOutageIsExposedWithoutUndoingEventChange() {
        notifier(false, true).execute(request(EventNotificationInputData.Change.CANCELLED, Set.of(2)));
        assertFalse(result.isFailuresRecorded());
        assertEquals(Set.of(2), result.getFailures().keySet());
    }
    @Test
    void everyConfirmedChangeGetsItsOwnNotification() {
        users.put(2, user(2, "two@example.com"));
        final EventNotificationInteractor notifier = notifier(false, false);
        final EventNotificationInputData request = request(
                EventNotificationInputData.Change.DETAILS_CHANGED, Set.of(1, 2));
        notifier.execute(request);
        notifier.execute(request);
        assertEquals(2, sent.size());
    }
    @Test
    void actorOnlyEventNeedsNoEmailAndLookupFailureIsIsolated() {
        notifier(false, false).execute(request(EventNotificationInputData.Change.CANCELLED, Set.of(1)));
        assertEquals(0, sent.size());
        assertTrue(result.getFailures().isEmpty());
        final EventNotificationInteractor notifier = new EventNotificationInteractor(id -> {
            throw new DataAccessException("Lookup failed.");
        }, (address, subject, text) -> sent.add(address),
                (event, id, reason) -> failedIds.add(id), response -> result = response);
        notifier.execute(request(EventNotificationInputData.Change.CANCELLED, Set.of(2, 3)));
        assertEquals(List.of(2, 3), failedIds);
    }
    private EventNotificationInteractor notifier(boolean failEmail, boolean failLog) {
        return new EventNotificationInteractor(users::get, (address, subject, text) -> {
            if (failEmail) {
                throw new DataAccessException("Email unavailable.");
            }
            sent.add(address + " " + subject + " " + text);
        }, (event, id, reason) -> {
            if (failLog) {
                throw new DataAccessException("Disk unavailable.");
            }
            failedIds.add(id);
        }, response -> result = response);
    }
    private static User user(int id, String email) {
        return new User(id, "user" + id, "pw", email, new ArrayList<>());
    }
    private static EventNotificationInputData request(EventNotificationInputData.Change change, Set<Integer> ids) {
        return new EventNotificationInputData(9, "Study group", 1, ids, change);
    }
}
