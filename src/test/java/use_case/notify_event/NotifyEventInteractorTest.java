package use_case.notify_event;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.delete_event.DeleteEventInputData;
import use_case.delete_event.DeleteEventInteractor;
import use_case.delete_event.DeleteEventOutputBoundary;
import use_case.delete_event.DeleteEventOutputData;
import use_case.leave_event.LeaveEventInputData;
import use_case.leave_event.LeaveEventInteractor;
import use_case.leave_event.LeaveEventOutputBoundary;
import use_case.leave_event.LeaveEventOutputData;
import use_case.modify_event.ModifyEventInputData;
import use_case.modify_event.ModifyEventInteractor;
import use_case.modify_event.ModifyEventOutputBoundary;
import use_case.modify_event.ModifyEventOutputData;

/** Unit and integration tests for Use Case 16 (Notify When Event Details Change). */
class NotifyEventInteractorTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 8, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 8, 11, 0);

    @Test
    void detailsChangedExcludesActorAndEmailsEachRemainingAttendee() {
        final Map<Integer, User> users = Map.of(
                1, new User(1, "actor", "pw", "actor@example.com", new ArrayList<>()),
                2, new User(2, "bob", "pw", "bob@example.com", new ArrayList<>()),
                3, new User(3, "carol", "pw", "carol@example.com", new ArrayList<>()));
        final List<String> sent = new ArrayList<>();
        final NotifyEventOutputData[] holder = new NotifyEventOutputData[1];

        final NotifyEventInteractor interactor = new NotifyEventInteractor(
                users::get,
                (to, subject, body) -> sent.add(to + "|" + subject + "|" + body),
                (req, id, reason) -> { },
                out -> holder[0] = out);

        interactor.execute(new NotifyEventInputData(
                5, "Team Sync", 1, Set.of(1, 2, 3), NotifyEventInputData.ChangeType.DETAILS_CHANGED));

        assertEquals(2, sent.size());
        assertEquals(2, holder[0].getNotifiedCount());
        assertTrue(holder[0].getFailedAttendees().isEmpty());
        assertTrue(sent.get(0).contains("\"Team Sync\" details have been changed"));
        assertTrue(sent.stream().noneMatch(entry -> entry.startsWith("actor@example.com")));
    }

    @Test
    void missingEmailAndServiceOutageAreRecordedWithoutStoppingOtherEmails() {
        final Map<Integer, User> users = new HashMap<>();
        users.put(2, new User(2, "noemail", "pw", "", new ArrayList<>()));
        users.put(3, new User(3, "carol", "pw", "carol@example.com", new ArrayList<>()));
        final List<String> sent = new ArrayList<>();
        final List<Integer> loggedFailures = new ArrayList<>();
        final NotifyEventOutputData[] holder = new NotifyEventOutputData[1];

        final NotifyEventInteractor interactor = new NotifyEventInteractor(
                users::get,
                (to, subject, body) -> sent.add(to),
                (req, id, reason) -> loggedFailures.add(id),
                out -> holder[0] = out);

        // Extension 5a: user 2 has blank email, user 4 doesn't exist, user 3 still gets emailed.
        interactor.execute(new NotifyEventInputData(
                5, "Demo", 1, Set.of(1, 2, 3, 4), NotifyEventInputData.ChangeType.CANCELLED));

        assertEquals(List.of("carol@example.com"), sent);
        assertEquals(List.of(2, 4), loggedFailures);
        assertEquals(Set.of(2, 4), holder[0].getFailedAttendees().keySet());

        // Extension 5b: email service outage does not throw and records failures.
        final List<Integer> outageFailures = new ArrayList<>();
        final NotifyEventInteractor failingInteractor = new NotifyEventInteractor(
                users::get,
                (to, subject, body) -> {
                    throw new DataAccessException("SMTP unreachable");
                },
                (req, id, reason) -> outageFailures.add(id),
                out -> holder[0] = out);

        assertDoesNotThrow(() -> failingInteractor.execute(new NotifyEventInputData(
                5, "Demo", 1, Set.of(1, 3), NotifyEventInputData.ChangeType.CANCELLED)));
        assertEquals(List.of(3), outageFailures);
        assertEquals(0, holder[0].getNotifiedCount());
        assertTrue(holder[0].isAllFailuresRecorded());
    }

    @Test
    void repeatedChangesEachSendOwnEmailAndActorOnlySendsNone() {
        final Map<Integer, User> users = Map.of(
                2, new User(2, "bob", "pw", "bob@example.com", new ArrayList<>()));
        final List<String> sent = new ArrayList<>();
        final NotifyEventOutputData[] holder = new NotifyEventOutputData[1];
        final NotifyEventInteractor interactor = new NotifyEventInteractor(
                users::get,
                (to, subject, body) -> sent.add(to + "|" + subject),
                (req, id, reason) -> {
                    throw new DataAccessException("Disk full");
                },
                out -> holder[0] = out);

        // Extension 3a: only actor attending -> no email sent.
        interactor.execute(new NotifyEventInputData(
                7, "Solo", 1, Set.of(1), NotifyEventInputData.ChangeType.DETAILS_CHANGED));
        assertTrue(sent.isEmpty());

        // Extension 1a: two confirmed changes send two emails.
        final NotifyEventInputData change = new NotifyEventInputData(
                7, "Sprint", 1, Set.of(1, 2), NotifyEventInputData.ChangeType.DETAILS_CHANGED);
        interactor.execute(change);
        interactor.execute(change);
        assertEquals(2, sent.size());

        // Failure log failure is tracked cleanly.
        interactor.execute(new NotifyEventInputData(
                7, "Sprint", 1, Set.of(99), NotifyEventInputData.ChangeType.CANCELLED));
        assertFalse(holder[0].isAllFailuresRecorded());
    }

    @Test
    void modifyDeleteAndOwnerLeaveTriggerNotificationsAfterPersistence() {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User author = users.save(new User(0, "author", "pw", "author@example.com", new ArrayList<>()));
        final User guest1 = users.save(new User(0, "guest1", "pw", "guest1@example.com", new ArrayList<>()));
        final User guest2 = users.save(new User(0, "guest2", "pw", "guest2@example.com", new ArrayList<>()));

        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event stored = events.save(
                new Event(0, "Standup", "Daily", new TimeSlot(START, END), author.getId()), 1);
        stored.replaceAttendees(Set.of(author.getId(), guest1.getId(), guest2.getId()));
        events.update(stored);

        final List<String> sent = new ArrayList<>();
        final NotifyEventInteractor notifier = new NotifyEventInteractor(
                users,
                (to, subject, body) -> sent.add(to + "|" + subject),
                (req, id, reason) -> { },
                out -> { });

        // 1. Modify event -> emails guest1 & guest2
        users.setCurrentUser(author);
        final ModifyEventInteractor modify = new ModifyEventInteractor(events, users,
                new ModifyEventOutputBoundary() {
                    @Override
                    public void prepareSuccessView(ModifyEventOutputData outputData) {
                        // Expected.
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        // Not expected.
                    }
                }, notifier);
        modify.execute(new ModifyEventInputData(
                stored.getId(), "Sprint Sync", "Moved", START.plusHours(1), END.plusHours(1)));
        assertEquals(List.of(
                "guest1@example.com|\"Sprint Sync\" details have been changed",
                "guest2@example.com|\"Sprint Sync\" details have been changed"), sent);

        // 2. Non-author leaving does NOT send cancellation emails; author leaving DOES.
        sent.clear();
        final LeaveEventInteractor leave = new LeaveEventInteractor(events, users,
                new LeaveEventOutputBoundary() {
                    @Override
                    public void prepareSuccessView(LeaveEventOutputData outputData) {
                        // Expected.
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        // Not expected.
                    }
                }, notifier);
        users.setCurrentUser(guest1);
        leave.execute(new LeaveEventInputData(stored.getId()));
        assertTrue(sent.isEmpty());

        users.setCurrentUser(author);
        leave.execute(new LeaveEventInputData(stored.getId()));
        assertEquals(List.of("guest2@example.com|\"Sprint Sync\" has been cancelled"), sent);

        // 3. Explicit delete also sends cancellation emails using snapshot captured before delete.
        sent.clear();
        final Event second = events.save(
                new Event(0, "Retro", "", new TimeSlot(START, END), author.getId()), 1);
        second.replaceAttendees(Set.of(author.getId(), guest1.getId()));
        events.update(second);

        final DeleteEventInteractor delete = new DeleteEventInteractor(events, users,
                new DeleteEventOutputBoundary() {
                    @Override
                    public void prepareSuccessView(DeleteEventOutputData outputData) {
                        // Expected.
                    }

                    @Override
                    public void prepareFailView(String errorMessage) {
                        // Not expected.
                    }
                }, notifier);
        delete.execute(new DeleteEventInputData(second.getId()));
        assertEquals(List.of("guest1@example.com|\"Retro\" has been cancelled"), sent);
    }
}
