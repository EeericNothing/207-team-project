package data_access;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import use_case.create_calendar.CreateCalendarDataAccessInterface;
import use_case.join_calendar.JoinCalendarDataAccessInterface;
import use_case.leave_calendar.LeaveCalendarDataAccessInterface;
import use_case.add_event.AddEventDataAccessInterface;
import use_case.DataAccessException;
import use_case.delete_event.DeleteEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.modify_event.ModifyEventDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_calendar.ViewMyCalendarDataAccessInterface;
import use_case.view_event.ViewEventDataAccessInterface;

/**
 * Keeps calendars, events and usernames in memory for the lifetime of the program.
 *
 * <p>The Calendar View and Event View tests run against this, and the app can use it with seed data
 * to demo the calendar screen before the Supabase version exists. The two are meant to
 * be interchangeable: an interactor cannot tell which one it was given.</p>
 */
public class InMemoryCalendarDataAccessObject implements ViewCalendarDataAccessInterface,
        CreateCalendarDataAccessInterface, JoinCalendarDataAccessInterface, AddEventDataAccessInterface,
        LeaveCalendarDataAccessInterface, ViewEventDataAccessInterface, JoinEventDataAccessInterface,
        LeaveEventDataAccessInterface,
        DeleteEventDataAccessInterface, ModifyEventDataAccessInterface, ViewMyCalendarDataAccessInterface {

    private final Map<Integer, SharedCalendar> calendars = new HashMap<>();
    private final Map<Integer, Event> events = new HashMap<>();
    private final Map<Integer, String> usernames = new HashMap<>();
    private int nextId = 1;
    private int nextEventId = 1;

    /** {@inheritDoc} */
    @Override
    public int createWithFirstMember(String name, String passwordHash, int creatorId) {
        while (calendars.containsKey(nextId)) {
            nextId++;
        }
        final int calendarId = nextId;
        saveCalendar(new SharedCalendar(calendarId, name, passwordHash, Set.of(creatorId), List.of()));
        nextId++;
        return calendarId;
    }

    /** {@inheritDoc} */
    @Override
    public boolean joinIfCredentialsMatch(int calendarId, String passwordHash, int userId) {
        final SharedCalendar calendar = calendars.get(calendarId);
        if (calendar == null || passwordHash == null
                || !Objects.equals(passwordHash, calendar.getCalendarPassword())) {
            return false;
        }
        calendar.addMember(userId);
        return true;
    }

    /** {@inheritDoc} */
    @Override
    public void leaveCalendar(int calendarId, int userId) {
        final SharedCalendar calendar = calendars.get(calendarId);
        if (calendar == null || !calendar.hasMember(userId)) {
            return;
        }

        if (calendar.getMemberIds().size() == 1) {
            calendar.getEventIDs().forEach(events::remove);
            calendars.remove(calendarId);
            return;
        }

        final List<Integer> remainingEventIds = new ArrayList<>(calendar.getEventIDs());
        for (Integer eventId : calendar.getEventIDs()) {
            final Event event = events.get(eventId);
            if (event != null && event.getAuthorID() == userId) {
                events.remove(eventId);
                remainingEventIds.remove(eventId);
            }
            else if (event != null) {
                event.getAttendeeIDs().remove(userId);
            }
        }

        final Set<Integer> remainingMembers = new HashSet<>(calendar.getMemberIds());
        remainingMembers.remove(userId);
        saveCalendar(new SharedCalendar(calendarId, calendar.getCalendarName(), calendar.getCalendarPassword(),
                remainingMembers, remainingEventIds));
    }

    @Override
    public List<Event> leaveAndReturnCancelled(int calendarId, int userId) {
        final SharedCalendar calendar = calendars.get(calendarId);
        final List<Event> cancelled = new ArrayList<>();
        if (calendar != null && calendar.hasMember(userId)) {
            for (int eventId : calendar.getEventIDs()) {
                final Event event = events.get(eventId);
                if (event != null && event.getAuthorID() == userId) {
                    cancelled.add(event.withId(event.getId()));
                }
            }
        }
        leaveCalendar(calendarId, userId);
        return cancelled;
    }

    /**
     * Lists the shared calendars the user can open, in calendar ID order.
     *
     * @param userId the member's ID
     * @return the calendar names keyed by ID
     */
    public Map<Integer, String> getCalendarsForMember(int userId) {
        final Map<Integer, String> memberships = new LinkedHashMap<>();
        calendars.keySet().stream().sorted().forEach(calendarId -> {
            final SharedCalendar calendar = calendars.get(calendarId);
            if (calendar.hasMember(userId)) {
                memberships.put(calendarId, calendar.getCalendarName());
            }
        });
        return memberships;
    }

    /**
     * Looks up a calendar and returns an independent copy of its state.
     *
     * @param calendarId the ID assigned when the calendar was saved
     * @return the copied calendar, or an empty result if the ID is unknown
     */
    public Optional<SharedCalendar> findById(int calendarId) {
        return Optional.ofNullable(getCalendar(calendarId))
                .map(calendar -> new SharedCalendar(
                        calendar.getCalendarId(),
                        calendar.getCalendarName(),
                        calendar.getCalendarPassword(),
                        calendar.getMemberIds(),
                        calendar.getEventIDs()));
    }

    /**
     * Stores a calendar, replacing any with the same id.
     *
     * @param calendar the calendar to store
     */
    public void saveCalendar(SharedCalendar calendar) {
        calendars.put(calendar.getCalendarId(), calendar);
    }

    /**
     * Stores an event, replacing any with the same id.
     *
     * @param event the event to store
     */
    public void saveEvent(Event event) {
        events.put(event.getId(), event);
        nextEventId = Math.max(nextEventId, event.getId() + 1);
    }

    /** {@inheritDoc} */
    @Override
    public Event save(Event event, int calendarId) {
        final SharedCalendar calendar = calendars.get(calendarId);
        if (calendar == null || !calendar.hasMember(event.getAuthorID())) {
            throw new DataAccessException("The author must belong to the selected calendar.");
        }
        while (events.containsKey(nextEventId)) {
            nextEventId++;
        }
        final Event savedEvent = event.withId(nextEventId++);
        events.put(savedEvent.getId(), savedEvent);
        calendar.addEvent(savedEvent.getId());
        return savedEvent;
    }

    /**
     * Records a user's username, so that member lists can show names.
     *
     * @param userId   the user's id
     * @param username the user's username
     */
    public void saveUsername(int userId, String username) {
        usernames.put(userId, username);
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendars.get(calendarId);
    }

    @Override
    public Event getEvent(int eventId) {
        return events.get(eventId);
    }

    /** {@inheritDoc} */
    @Override
    public Event get(int eventId) {
        return events.get(eventId);
    }

    /** {@inheritDoc} */
    @Override
    public void update(Event event) {
        events.put(event.getId(), event);
    }

    @Override
    public void addAttendee(Event event, int userId) {
        requireEventMember(event.getId(), userId).getAttendeeIDs().add(userId);
    }

    @Override
    public void removeAttendee(Event event, int userId) {
        requireEventMember(event.getId(), userId).getAttendeeIDs().remove(userId);
    }

    @Override
    public Event updateDetails(Event event, int actorId) {
        final Event current = requireEventMember(event.getId(), actorId);
        if (current.getAuthorID() != actorId) {
            throw new DataAccessException("Only the author can edit an event.");
        }
        current.modifyEvent(event.getEventName(), event.getEventDescription(), event.getTime());
        return current.withId(current.getId());
    }

    @Override
    public Event cancel(Event event, int actorId) {
        final Event current = requireEventMember(event.getId(), actorId);
        if (current.getAuthorID() != actorId) {
            throw new DataAccessException("Only the author can cancel an event.");
        }
        final Event snapshot = current.withId(current.getId());
        delete(current.getId());
        return snapshot;
    }

    private Event requireEventMember(int eventId, int userId) {
        final Event event = events.get(eventId);
        final boolean member = calendars.values().stream()
                .anyMatch(calendar -> calendar.hasEvent(eventId) && calendar.hasMember(userId));
        if (event == null || !member) {
            throw new DataAccessException("Open an event on a calendar you belong to.");
        }
        return event;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The event also goes from every calendar that listed it, so no calendar is left pointing
     * at an event that no longer exists.</p>
     */
    @Override
    public void delete(int eventId) {
        events.remove(eventId);
        for (SharedCalendar calendar : calendars.values()) {
            calendar.removeEvent(eventId);
        }
    }

    @Override
    public List<Event> getEvents(List<Integer> eventIds) {
        final List<Event> found = new ArrayList<>();
        for (Integer eventId : eventIds) {
            final Event event = events.get(eventId);
            if (event != null) {
                found.add(event);
            }
        }
        return found;
    }

    @Override
    public List<Event> getEventsForAttendee(int userId) {
        final List<Event> found = new ArrayList<>();
        for (Event event : events.values()) {
            if (event.getAttendeeIDs().contains(userId)) {
                found.add(event);
            }
        }
        return found;
    }

    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        final Map<Integer, String> found = new HashMap<>();
        for (Integer userId : userIds) {
            final String username = usernames.get(userId);
            if (username != null) {
                found.put(userId, username);
            }
        }
        return found;
    }

    /**
     * Returns the scheduled time slots of all stored events attended by the given user.
     *
     * @param userId the user's identifier
     * @return attended event time slots
     */
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        final List<TimeSlot> times = new ArrayList<>();
        for (Event event : events.values()) {
            if (event.getAttendeeIDs().contains(userId) && event.getTime() != null) {
                times.add(event.getTime());
            }
        }
        return times;
    }
}
