package data_access;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import entity.SharedCalendar;
import use_case.create_calendar.CreateCalendarDataAccessInterface;

/**
 * Stores shared calendars in memory for single-threaded use.
 */
public final class InMemoryCalendarDataAccessObject implements CreateCalendarDataAccessInterface {

    private final Map<Integer, SharedCalendar> calendars = new HashMap<>();
    private int nextId = 1;

    /** {@inheritDoc} */
    @Override
    public int createWithFirstMember(String name, String passwordHash, int creatorId) {
        final int calendarId = nextId;
        final Set<Integer> members = new HashSet<>();
        members.add(creatorId);
        final SharedCalendar calendar = new SharedCalendar(calendarId, name, passwordHash, members, new ArrayList<>());
        calendars.put(calendarId, calendar);
        nextId++;
        return calendarId;
    }

    /**
     * Looks up a calendar and returns an independent copy of its state.
     *
     * @param calendarId the ID assigned when the calendar was saved
     * @return the copied calendar, or an empty result if the ID is unknown
     */
    public Optional<SharedCalendar> findById(int calendarId) {
        return Optional.ofNullable(calendars.get(calendarId))
                .map(calendar -> new SharedCalendar(
                        calendar.getCalendarId(),
                        calendar.getCalendarName(),
                        calendar.getCalendarPassword(),
                        new HashSet<>(calendar.getMemberIds()),
                        new ArrayList<>(calendar.getEventIDs())));
    }
}
