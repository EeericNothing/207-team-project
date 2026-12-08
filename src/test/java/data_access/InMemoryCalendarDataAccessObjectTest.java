package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.CommonUserFactory;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;

class InMemoryCalendarDataAccessObjectTest {

    private final InMemoryCalendarDataAccessObject store = new InMemoryCalendarDataAccessObject();
    private final User author = new CommonUserFactory().createStored(1, "alice", "alice@example.com", "pw");

    @Test
    void returnsTheSavedCalendarOrNull() {
        final SharedCalendar calendar = new SharedCalendar(5, "Team", "pw", Set.of(1), List.of());
        store.saveCalendar(calendar);

        assertSame(calendar, store.getCalendar(5));
        assertNull(store.getCalendar(6));
    }

    @Test
    void getEventsLeavesOutUnknownIds() {
        final LocalDateTime start = LocalDateTime.of(2026, 11, 24, 10, 0);
        final Event event = new Event(3, "Demo", "",
                new TimeSlot(start, start.plusHours(1)), author.getId());
        store.saveEvent(event);

        assertEquals(List.of(event), store.getEvents(List.of(3, 4)));
    }

    @Test
    void savesNewEventAndAddsItsIdToTheCalendar() {
        final SharedCalendar calendar = new SharedCalendar(5, "Team", "pw", Set.of(1), List.of());
        store.saveCalendar(calendar);
        final LocalDateTime start = LocalDateTime.of(2026, 12, 5, 10, 0);
        final Event unsaved = new Event(Event.UNSAVED_ID, "Planning", "Details",
                new TimeSlot(start, start.plusHours(1)), author.getId());

        final Event saved = store.save(unsaved, 5);

        assertEquals("Planning", saved.getEventName());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getId() > 0);
        assertEquals(List.of(saved.getId()), calendar.getEventIDs());
        assertEquals(List.of(saved), store.getEvents(calendar.getEventIDs()));
        assertEquals(Set.of(1), saved.getAttendeeIDs());
    }

    @Test
    void getUsernamesLeavesOutUnknownIds() {
        store.saveUsername(1, "alice");
        store.saveUsername(2, "bob");

        assertEquals(Map.of(1, "alice"), store.getUsernames(Set.of(1, 9)));
    }

    @Test
    void getFindsAStoredEventOrReturnsNull() {
        final Event event = storedEvent(3);

        assertSame(event, store.get(3));
        assertNull(store.get(4));
    }

    @Test
    void updateStoresTheChangedAttendees() {
        final Event event = storedEvent(3);
        final User bob = new CommonUserFactory().createStored(2, "bob", "bob@example.com", "pw");
        event.joinEvent(bob);

        store.update(event);

        assertEquals(Set.of(1, 2), store.getEvent(3).getAttendeeIDs());
    }

    @Test
    void deleteRemovesTheEventFromStorageAndFromItsCalendar() {
        final SharedCalendar calendar = new SharedCalendar(5, "Team", "pw", Set.of(1), List.of(3, 4));
        store.saveCalendar(calendar);
        storedEvent(3);

        store.delete(3);

        assertNull(store.get(3));
        assertEquals(List.of(4), calendar.getEventIDs());
    }

    private Event storedEvent(int id) {
        final LocalDateTime start = LocalDateTime.of(2026, 11, 24, 10, 0);
        final Event event = new Event(id, "Demo", "", new TimeSlot(start, start.plusHours(1)), author.getId());
        store.saveEvent(event);
        return event;
    }
}
