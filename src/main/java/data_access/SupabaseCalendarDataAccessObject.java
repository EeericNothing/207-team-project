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
import use_case.create_calendar.CreateCalendarDataAccessInterface;
import use_case.join_calendar.JoinCalendarDataAccessInterface;
import use_case.view_calendar.MemberCalendarsDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;

/**
 * Keeps shared calendars and their events in the project's Supabase database.
 *
 * <p>It implements what the create-calendar, join-calendar, view-calendar and add-event use cases each
 * declare, plus the sidebar's list of a member's calendars, so the app can swap it in for
 * the in-memory version directly. Only the viewing methods (and the sidebar's list) are
 * C5's work here; {@code createWithFirstMember} is the existing calendar-creation
 * method, and {@link #save(Event, int)} is a stub until Shawn implements the add-event
 * insert.</p>
 *
 * <p>For viewing it is an adapter: the use case asks in its own terms (a calendar, some
 * events, some usernames) and this class turns each question into one request and each
 * row back into an entity.</p>
 *
 * <p>Reading never selects a password column: usernames are read as id and username
 * only, and a calendar's joining password is not read at all, so the loaded
 * {@link SharedCalendar} carries an empty one.</p>
 *
 * <p>Known limit: the database has no attendee table, so a loaded event has its author
 * as its only attendee, which is what the {@link Event} constructor gives.</p>
 */
public final class SupabaseCalendarDataAccessObject implements CreateCalendarDataAccessInterface,
        JoinCalendarDataAccessInterface, ViewCalendarDataAccessInterface,
        AddEventDataAccessInterface, MemberCalendarsDataAccessInterface {

    private static final String CALENDARS = "shared_calendars";
    private static final String MEMBERSHIPS = "calendar_memberships";
    private static final String EVENTS = "events";
    private static final String USERS = "users";

    private static final String ID = "id";
    private static final String NAME = "name";
    private static final String USER_ID = "user_id";
    private static final String CALENDAR_ID = "calendar_id";
    private static final String USERNAME = "username";

    private static final String CALENDAR_COLUMNS = "id,name,calendar_memberships(user_id),events(id)";
    private static final String MEMBER_CALENDAR_COLUMNS = "shared_calendars(" + CALENDAR_COLUMNS + ")";
    private static final String EVENT_COLUMNS = "id,name,description,starts_at,ends_at,author_id";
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
     * Not implemented yet: always fails without contacting Supabase.
     *
     * <p>The add-event insert is owned by Shawn and is not part of C5. Until it
     * exists, this throws, so the add-event interactor reports its normal could-not-save
     * message.</p>
     *
     * @param event      the event that would be saved
     * @param calendarId the calendar it would be saved to
     * @return never returns normally
     * @throws DataAccessException always
     */
    @Override
    public Event save(Event event, int calendarId) {
        throw new DataAccessException("Saving events to Supabase is not implemented yet");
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
            final TimeSlot time = new TimeSlot(toLocal(row.getString("starts_at")),
                    toLocal(row.getString("ends_at")));
            return new Event(row.getInt(ID), row.getString(NAME), row.optString("description", ""), time,
                    row.getInt("author_id"));
        }
        catch (JSONException | DateTimeParseException | IllegalArgumentException exception) {
            throw new DataAccessException("Supabase returned an event that could not be read.", exception);
        }
    }

    private LocalDateTime toLocal(String instant) {
        return OffsetDateTime.parse(instant).atZoneSameInstant(zone).toLocalDateTime();
    }
}
