package use_case.notify_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryEventDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.Event;
import entity.TimeSlot;
import entity.User;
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

/** Verifies UC16 notifications fire after confirmed event modifications and cancellations. */
class EventNotificationIntegrationTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 8, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 8, 11, 0);

    @Test
    void modifyEventNotifiesOtherAttendeesAfterConfirmedUpdate() {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User author = users.save(new User(0, "author", "pw", "author@example.com", new ArrayList<>()));
        final User guest = users.save(new User(0, "guest", "pw", "guest@example.com", new ArrayList<>()));
        users.setCurrentUser(author);

        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event stored = events.save(new Event(0, "Standup", "Daily", new TimeSlot(START, END), author.getId()), 1);
        stored.joinEvent(guest);
        events.update(stored);

        final List<String> sent = new ArrayList<>();
        final EventNotificationInteractor notifier = new EventNotificationInteractor(
                users,
                (address, subject, text) -> sent.add(address + "|" + subject),
                (req, id, reason) -> { },
                output -> { });

        final List<String> presented = new ArrayList<>();
        final ModifyEventInteractor modify = new ModifyEventInteractor(events, users, new ModifyEventOutputBoundary() {
            @Override
            public void prepareSuccessView(ModifyEventOutputData outputData) {
                presented.add(outputData.getEventName());
            }

            @Override
            public void prepareFailView(String errorMessage) {
                presented.add("FAIL:" + errorMessage);
            }
        }, notifier);

        modify.execute(new ModifyEventInputData(stored.getId(), "Sprint Sync", "Moved",
                START.plusHours(1), END.plusHours(1)));

        assertEquals(List.of("Sprint Sync"), presented);
        assertEquals(List.of("guest@example.com|Sprint Sync details have changed"), sent);
    }

    @Test
    void deleteEventNotifiesAttendeesCapturedBeforeDeletion() {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User author = users.save(new User(0, "author", "pw", "author@example.com", new ArrayList<>()));
        final User guest = users.save(new User(0, "guest", "pw", "guest@example.com", new ArrayList<>()));
        users.setCurrentUser(author);

        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event stored = events.save(new Event(0, "Design Review", "", new TimeSlot(START, END), author.getId()),
                1);
        stored.replaceAttendees(Set.of(author.getId(), guest.getId()));
        events.update(stored);

        final List<String> sent = new ArrayList<>();
        final EventNotificationInteractor notifier = new EventNotificationInteractor(
                users,
                (address, subject, text) -> sent.add(address + "|" + subject),
                (req, id, reason) -> { },
                output -> { });

        final List<String> presented = new ArrayList<>();
        final DeleteEventInteractor delete = new DeleteEventInteractor(events, users, new DeleteEventOutputBoundary() {
            @Override
            public void prepareSuccessView(DeleteEventOutputData outputData) {
                presented.add(outputData.getEventName());
            }

            @Override
            public void prepareFailView(String errorMessage) {
                presented.add("FAIL:" + errorMessage);
            }
        }, notifier);

        delete.execute(new DeleteEventInputData(stored.getId()));

        assertEquals(List.of("Design Review"), presented);
        assertEquals(List.of("guest@example.com|Design Review has been cancelled"), sent);
    }

    @Test
    void authorLeavingNotifiesAttendeesWhileGuestLeavingDoesNot() {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User author = users.save(new User(0, "author", "pw", "author@example.com", new ArrayList<>()));
        final User guest1 = users.save(new User(0, "guest1", "pw", "guest1@example.com", new ArrayList<>()));
        final User guest2 = users.save(new User(0, "guest2", "pw", "guest2@example.com", new ArrayList<>()));

        final InMemoryEventDataAccessObject events = new InMemoryEventDataAccessObject();
        final Event stored = events.save(new Event(0, "Demo", "", new TimeSlot(START, END), author.getId()), 1);
        stored.replaceAttendees(Set.of(author.getId(), guest1.getId(), guest2.getId()));
        events.update(stored);

        final List<String> sent = new ArrayList<>();
        final EventNotificationInteractor notifier = new EventNotificationInteractor(
                users,
                (address, subject, text) -> sent.add(address + "|" + subject),
                (req, id, reason) -> { },
                output -> { });

        final LeaveEventInteractor leave = new LeaveEventInteractor(events, users, new LeaveEventOutputBoundary() {
            @Override
            public void prepareSuccessView(LeaveEventOutputData outputData) {
                // Verified through sent list.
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
        assertEquals(List.of("guest2@example.com|Demo has been cancelled"), sent);
    }
}
