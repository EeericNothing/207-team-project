package data_access;

import java.util.HashMap;
import java.util.Map;

import entity.Event;
import use_case.add_event.AddEventDataAccessInterface;
import use_case.delete_event.DeleteEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.modify_event.ModifyEventDataAccessInterface;

/**
 * Keeps events in memory for the lifetime of the program.
 *
 * <p>Like the in-memory accounts, it hands out identifiers starting at one, the way the
 * database will, so a test cannot pass here and fail against real storage because of
 * identifiers.</p>
 */
public class InMemoryEventDataAccessObject implements AddEventDataAccessInterface,
        JoinEventDataAccessInterface, LeaveEventDataAccessInterface,
        ModifyEventDataAccessInterface, DeleteEventDataAccessInterface {

    private static final int FIRST_ID = 1;

    private final Map<Integer, Event> events = new HashMap<>();
    private final Map<Integer, Integer> calendarOfEvent = new HashMap<>();
    private int nextId = FIRST_ID;

    @Override
    public Event save(Event event, int calendarId) {
        final Event stored = new Event(nextId, event.getEventName(), event.getEventDescription(),
                event.getTime(), event.getAuthorID());
        events.put(nextId, stored);
        calendarOfEvent.put(nextId, calendarId);
        nextId++;
        return stored;
    }

    @Override
    public Event get(int eventId) {
        return events.get(eventId);
    }

    @Override
    public void update(Event event) {
        events.put(event.getId(), event);
    }

    @Override
    public void delete(int eventId) {
        events.remove(eventId);
        calendarOfEvent.remove(eventId);
    }

    /**
     * Returns the calendar an event belongs to.
     *
     * @param eventId the event's identifier
     * @return the calendar's identifier, or null if the event does not exist
     */
    public Integer getCalendarId(int eventId) {
        return calendarOfEvent.get(eventId);
    }
}
