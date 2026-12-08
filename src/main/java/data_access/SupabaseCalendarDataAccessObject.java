package data_access;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import use_case.DataAccessException;
import use_case.add_event.AddEventDataAccessInterface;
import use_case.delete_event.DeleteEventDataAccessInterface;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.modify_event.ModifyEventDataAccessInterface;
import use_case.create_calendar.CreateCalendarDataAccessInterface;
import use_case.join_calendar.JoinCalendarDataAccessInterface;
import use_case.leave_calendar.LeaveCalendarDataAccessInterface;
import use_case.view_calendar.MemberCalendarsDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_calendar.ViewMyCalendarDataAccessInterface;
import use_case.view_event.ViewEventDataAccessInterface;

/**
 * Keeps shared calendars and their events in the project's Supabase database.
 *
 * <p>It implements what the create-calendar, join-calendar, view-calendar and add-event use cases each
 * declare, plus the sidebar's list of a member's calendars, so the app can swap it in for
 * the in-memory version directly. Event details and attendance are persisted through the
 * events and event_attendees tables.</p>
 *
 * <p>For viewing it is an adapter: the use case asks in its own terms (a calendar, some
 * events, some usernames) and this class turns each question into one request and each
 * row back into an entity.</p>
 *
 * <p>Reading never selects a password column: usernames are read as id and username
 * only, and a calendar's joining password is not read at all, so the loaded
 * {@link SharedCalendar} carries an empty one.</p>
 *
 * <p>Attendees are stored separately in event_attendees and synchronized through the
 * set_event_attendees database function.</p>
 */
public final class SupabaseCalendarDataAccessObject implements CreateCalendarDataAccessInterface,
        JoinCalendarDataAccessInterface, LeaveCalendarDataAccessInterface, ViewCalendarDataAccessInterface,
        AddEventDataAccessInterface, MemberCalendarsDataAccessInterface,
        JoinEventDataAccessInterface, LeaveEventDataAccessInterface,
        ModifyEventDataAccessInterface, DeleteEventDataAccessInterface, ViewEventDataAccessInterface,
        ViewMyCalendarDataAccessInterface {

    private static final String CALENDARS = "shared_calendars";
    private static final String MEMBERSHIPS = "calendar_memberships";
    private static final String EVENTS = "events";
    private static final String EVENT_ATTENDEES = "event_attendees";
    private static final String USERS = "users";
    private static final String EVENT_ID = "event_id";

    private static final String ID = "id";
    private static final String NAME = "name";
    private static final String USER_ID = "user_id";
    private static final String CALENDAR_ID = "calendar_id";
    private static final String USERNAME = "username";
    private static final String ENDS_AT = "ends_at";
    private static final String STARTS_AT = "starts_at";
    private static final String DESCRIPTION = "description";

    private static final String CALENDAR_COLUMNS = "id,name,calendar_memberships(user_id),events(id)";
    private static final String MEMBER_CALENDAR_COLUMNS = "shared_calendars(" + CALENDAR_COLUMNS + ")";
    private static final String EVENT_COLUMNS = "id,name,description,starts_at,ends_at,author_id,event_attendees(user_id)";
    private static final String ATTENDING_EVENT_COLUMNS = "events(starts_at,ends_at)";
    private static final String USER_COLUMNS = "id,username";

    private final SupabaseClient client;
    private final ZoneId zone;

    /**
     * Creates a calendar store backed by the given Supabase project, reading times in the
     * system time zone.
     *
     * @param client the client used to reach the project
     */
    public SupabaseCalendarDataAccessObject(SupabaseClient client) {
        this(client, ZoneId.systemDefault());
    }

    /**
     * Creates a calendar store that reads times in the given zone.
     *
     * @param client the client used to reach the project
     * @param zone   the zone in which stored instants are shown as wall-clock times
     */
    public SupabaseCalendarDataAccessObject(SupabaseClient client, ZoneId zone) {
        this.client = client;
        this.zone = zone;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The create_shared_calendar function saves both records in one transaction
     * and returns one row containing a positive integer calendar_id.</p>
     */
    @Override
    public int createWithFirstMember(String name, String passwordHash, int creatorId) {
        if (creatorId <= 0) {
            throw new DataAccessException("Calendar creation requires a stored user ID.");
        }

        final JSONObject arguments = new JSONObject()
                .put("p_name", name)
                .put("p_password", passwordHash)
                .put("p_creator_id", creatorId);
        final JSONArray result = client.callFunction("create_shared_calendar", arguments);
        if (result.length() != 1 || result.optJSONObject(0) == null) {
            throw new DataAccessException("Supabase did not return exactly one created calendar row.");
        }

        final Object calendarId = result.getJSONObject(0).opt(CALENDAR_ID);
        if (!(calendarId instanceof Integer) || (Integer) calendarId <= 0) {
            throw new DataAccessException("Supabase did not return a valid created calendar ID.");
        }
        return (Integer) calendarId;
    }

    /** {@inheritDoc} */
    @Override
    public boolean joinIfCredentialsMatch(int calendarId, String passwordHash, int userId) {
        if (userId <= 0) {
            throw new DataAccessException("Joining a calendar requires a stored user ID.");
        }

        final JSONObject arguments = new JSONObject()
                .put("p_calendar_id", calendarId)
                .put("p_password", passwordHash)
                .put("p_user_id", userId);
        final JSONArray result = client.callFunction("join_shared_calendar", arguments);
        final JSONObject row = result.optJSONObject(0);
        if (result.length() != 1 || row == null || !(row.opt("joined") instanceof Boolean)) {
            throw new DataAccessException("Supabase did not return a valid calendar join result.");
        }
        return row.getBoolean("joined");
    }

    /** {@inheritDoc} */
    @Override
    public void leaveCalendar(int calendarId, int userId) {
        if (userId <= 0) {
            throw new DataAccessException("Leaving a calendar requires a stored user ID.");
        }

        final JSONObject arguments = new JSONObject()
                .put("p_calendar_id", calendarId)
                .put("p_user_id", userId);
        client.callFunctionNoContent("leave_shared_calendar", arguments);
        final SharedCalendar calendar = getCalendar(calendarId);
        if (calendar != null && calendar.hasMember(userId)) {
            throw new DataAccessException("Supabase still shows the user as a calendar member.");
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>One request: the calendar row with its membership and event ids embedded.</p>
     */
    @Override
    public SharedCalendar getCalendar(int calendarId) {
        final JSONArray rows = client.selectWhereEquals(CALENDARS, ID, String.valueOf(calendarId),
                CALENDAR_COLUMNS);
        final SharedCalendar calendar;
        if (rows.isEmpty()) {
            calendar = null;
        }
        else {
            calendar = toCalendar(rows.getJSONObject(0));
        }
        return calendar;
    }

    /** {@inheritDoc} */
    @Override
    public List<Event> getEvents(List<Integer> eventIds) {
        final List<Event> events = new ArrayList<>();
        if (!eventIds.isEmpty()) {
            final JSONArray rows = client.selectWhereIn(EVENTS, ID, eventIds, EVENT_COLUMNS);
            for (int i = 0; i < rows.length(); i++) {
                events.add(toEvent(rows.getJSONObject(i)));
            }
        }
        return events;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Two requests: the user's attendance rows, then the events they name. An event's author
     * is stored as an attendee when it is created, so this covers created and joined events.</p>
     */
    @Override
    public List<Event> getEventsForAttendee(int userId) {
        final JSONArray rows = client.selectWhereEquals(EVENT_ATTENDEES, USER_ID, String.valueOf(userId),
                EVENT_ID);
        final List<Integer> eventIds = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            eventIds.add(rows.getJSONObject(i).getInt(EVENT_ID));
        }
        return getEvents(eventIds);
    }

    /** {@inheritDoc} */
    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        final Map<Integer, String> usernames = new HashMap<>();
        if (!userIds.isEmpty()) {
            final JSONArray rows = client.selectWhereIn(USERS, ID, userIds, USER_COLUMNS);
            for (int i = 0; i < rows.length(); i++) {
                final JSONObject row = rows.getJSONObject(i);
                usernames.put(row.getInt(ID), row.getString(USERNAME));
            }
        }
        return usernames;
    }

    /**
     * {@inheritDoc}
     *
     * <p>One request: the user's membership rows with each calendar embedded.</p>
     */
    @Override
    public List<SharedCalendar> getCalendarsForMember(int userId) {
        final JSONArray rows = client.selectWhereEquals(MEMBERSHIPS, USER_ID, String.valueOf(userId),
                MEMBER_CALENDAR_COLUMNS);
        final List<SharedCalendar> calendars = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            final JSONObject calendar = rows.getJSONObject(i).optJSONObject(CALENDARS);
            if (calendar != null) {
                calendars.add(toCalendar(calendar));
            }
        }
        calendars.sort(Comparator.comparingInt(SharedCalendar::getCalendarId));
        return calendars;
    }

    /**
     * Returns the scheduled time slots of all events attended by the given user.
     *
     * @param userId the user's identifier
     * @return attended event time slots
     */
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        final JSONArray rows = client.selectWhereEquals(EVENT_ATTENDEES, USER_ID, String.valueOf(userId),
                ATTENDING_EVENT_COLUMNS);
        final List<TimeSlot> times = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            final JSONObject event = rows.getJSONObject(i).optJSONObject(EVENTS);
            if (event != null) {
                try {
                    times.add(new TimeSlot(toLocal(event.getString(STARTS_AT)),
                            toLocal(event.getString(ENDS_AT))));
                }
                catch (JSONException | DateTimeParseException | IllegalArgumentException exception) {
                    throw new DataAccessException("Supabase returned an attended event that could not be read.",
                            exception);
                }
            }
        }
        return times;
    }

    /**
     * Inserts an event, then stores its attendee identifiers against the ID assigned
     * by Supabase. The attendee synchronization function writes the event_id/user_id
     * pairs as one database operation.
     *
     * @param event      the unsaved event to persist
     * @param calendarId the calendar that owns the event
     * @return the event with the ID assigned by Supabase
     * @throws DataAccessException if the event insert or attendee synchronization fails
     */
    @Override
    public Event save(Event event, int calendarId) {
        final JSONArray attendees = new JSONArray();
        event.getAttendeeIDs().forEach(attendees::put);
        final JSONObject arguments = eventDetails(event).put("p_calendar_id", calendarId)
                .put("p_author_id", event.getAuthorID()).put("p_attendee_ids", attendees);
        return confirmedEvent(client.callFunction("create_calendar_event", arguments), null);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The same single request as {@link #get(int)}, with the attendees embedded.</p>
     */
    @Override
    public Event getEvent(int eventId) {
        return get(eventId);
    }

    @Override
    public Event get(int eventId) {
        final JSONArray rows = client.selectWhereEquals(EVENTS, ID, String.valueOf(eventId), EVENT_COLUMNS);
        return rows.isEmpty() ? null : toEvent(rows.getJSONObject(0));
    }

    @Override
    public void update(Event event) {
        updateDetails(event, event.getAuthorID());
    }

    @Override
    public Event updateDetails(Event event, int actorId) {
        return confirmedEvent(client.callFunction("update_calendar_event", eventDetails(event)
                .put("p_event_id", event.getId()).put("p_actor_id", actorId)), event.getId());
    }

    @Override
    public void addAttendee(Event event, int userId) {
        changeAttendance(event.getId(), userId, true);
    }

    @Override
    public void removeAttendee(Event event, int userId) {
        changeAttendance(event.getId(), userId, false);
    }

    private void changeAttendance(int eventId, int userId, boolean attending) {
        final Event stored = confirmedEvent(client.callFunction("set_calendar_event_attendance", new JSONObject()
                .put("p_event_id", eventId).put("p_user_id", userId).put("p_attending", attending)), eventId);
        if (stored.getAttendeeIDs().contains(userId) != attending) {
            throw new DataAccessException("Attendance change could not be confirmed.");
        }
    }

    @Override
    public Event cancel(Event event, int actorId) {
        return confirmedEvent(client.callFunction("cancel_calendar_event", new JSONObject()
                .put("p_event_id", event.getId()).put("p_actor_id", actorId)), event.getId());
    }

    @Override
    public void delete(int eventId) {
        final Event event = get(eventId);
        if (event == null) {
            throw new DataAccessException("Event no longer exists.");
        }
        cancel(event, event.getAuthorID());
    }

    @Override
    public List<Event> leaveAndReturnCancelled(int calendarId, int userId) {
        final JSONArray rows = client.callFunction("leave_calendar_with_events", new JSONObject()
                .put("p_calendar_id", calendarId).put("p_user_id", userId));
        final List<Event> cancelled = new ArrayList<>();
        try {
            for (int row = 0; row < rows.length(); row++) {
                cancelled.add(toEvent(rows.getJSONObject(row).getJSONObject("event_data")));
            }
        }
        catch (JSONException exception) {
            throw new DataAccessException("Cancelled events could not be read.", exception);
        }
        return cancelled;
    }

    private JSONObject eventDetails(Event event) {
        return new JSONObject().put("p_name", event.getEventName())
                .put("p_description", event.getEventDescription())
                .put("p_starts_at", event.getTime().getStart().atZone(zone).toOffsetDateTime().toString())
                .put("p_ends_at", event.getTime().getEnd().atZone(zone).toOffsetDateTime().toString());
    }

    private Event confirmedEvent(JSONArray rows, Integer expectedId) {
        try {
            if (rows.length() != 1) {
                throw new DataAccessException("The event operation did not return one confirmed event.");
            }
            final Event event = toEvent(rows.getJSONObject(0).getJSONObject("event_data"));
            if (event.getId() <= 0 || (expectedId != null && event.getId() != expectedId)) {
                throw new DataAccessException("The event operation returned an invalid ID.");
            }
            return event;
        }
        catch (JSONException exception) {
            throw new DataAccessException("The event operation returned an invalid response.", exception);
        }
    }

    private static SharedCalendar toCalendar(JSONObject row) {
        final Set<Integer> memberIds = new HashSet<>();
        final JSONArray memberships = row.optJSONArray(MEMBERSHIPS);
        if (memberships != null) {
            for (int i = 0; i < memberships.length(); i++) {
                memberIds.add(memberships.getJSONObject(i).getInt(USER_ID));
            }
        }
        final List<Integer> eventIds = new ArrayList<>();
        final JSONArray events = row.optJSONArray(EVENTS);
        if (events != null) {
            for (int i = 0; i < events.length(); i++) {
                eventIds.add(events.getJSONObject(i).getInt(ID));
            }
        }
        return new SharedCalendar(row.getInt(ID), row.getString(NAME), "", memberIds, eventIds);
    }

    private Event toEvent(JSONObject row) {
        try {
            final TimeSlot time = new TimeSlot(toLocal(row.getString(STARTS_AT)),
                    toLocal(row.getString(ENDS_AT)));
            final Event event = new Event(row.getInt(ID), row.getString(NAME),
                    row.optString(DESCRIPTION, ""), time, row.getInt("author_id"));
            final JSONArray attendees = row.optJSONArray("event_attendees");
            if (attendees != null) {
                final Set<Integer> attendeeIds = new HashSet<>();
                for (int i = 0; i < attendees.length(); i++) {
                    attendeeIds.add(attendees.getJSONObject(i).getInt(USER_ID));
                }
                event.replaceAttendees(attendeeIds);
            }
            return event;
        }
        catch (JSONException | DateTimeParseException | IllegalArgumentException exception) {
            throw new DataAccessException("Supabase returned an event that could not be read.", exception);
        }
    }

    private LocalDateTime toLocal(String instant) {
        return OffsetDateTime.parse(instant).atZoneSameInstant(zone).toLocalDateTime();
    }
}
