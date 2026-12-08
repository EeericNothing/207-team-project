package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.junit.jupiter.api.Test;

import entity.Event;
import entity.SharedCalendar;

/** Checks the adapter that lets the view-calendar, add-event and sidebar code read Supabase rows. */
class SupabaseCalendarViewDataAccessTest {

    private static final ZoneId ZONE = ZoneId.of("America/Toronto");

    @Test
    void getCalendarEmbedsMembersAndEventsInOneRequest() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{id: 4, name: 'Study group', calendar_memberships: [{user_id: 7}, {user_id: 9}],"
                        + " events: [{id: 11}, {id: 12}]}]"));

        final SharedCalendar calendar = dao(client).getCalendar(4);

        assertEquals("shared_calendars", client.table);
        assertEquals("id", client.column);
        assertEquals("4", client.value);
        assertEquals("id,name,calendar_memberships(user_id),events(id)", client.columns);
        assertEquals(1, client.calls);
        assertEquals("Study group", calendar.getCalendarName());
        assertEquals(Set.of(7, 9), calendar.getMemberIds());
        assertEquals(List.of(11, 12), calendar.getEventIDs());
        assertEquals("", calendar.getCalendarPassword());
    }

    @Test
    void getCalendarIsNullWhenNoRowMatches() {
        assertNull(dao(new RecordingClient(new JSONArray())).getCalendar(99));
    }

    @Test
    void getEventsUsesOneInQueryAndConvertsInstantsToTheZone() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{id: 11, name: 'Lecture', description: 'Room 1', starts_at: '2026-12-04T15:00:00+00:00',"
                        + " ends_at: '2026-12-04T16:30:00+00:00', author_id: 7}]"));

        final List<Event> events = dao(client).getEvents(List.of(11, 12));

        assertEquals("events", client.table);
        assertEquals("id", client.column);
        assertEquals(List.of(11, 12), List.copyOf(client.values));
        assertEquals("id,name,description,starts_at,ends_at,author_id,event_attendees(user_id)", client.columns);
        assertEquals(1, client.calls);
        assertEquals(1, events.size());
        final Event event = events.get(0);
        assertEquals(11, event.getId());
        assertEquals("Lecture", event.getEventName());
        assertEquals("Room 1", event.getEventDescription());
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 0), event.getTime().getStart());
        assertEquals(LocalDateTime.of(2026, 12, 4, 11, 30), event.getTime().getEnd());
        assertEquals(7, event.getAuthorID());
        assertEquals(Set.of(7), event.getAttendeeIDs());
    }

    @Test
    void getEventsForAttendeeReadsAttendanceRowsThenTheEventsTheyName() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{event_id: 11, id: 11, name: 'Lecture', starts_at: '2026-12-04T15:00:00+00:00',"
                        + " ends_at: '2026-12-04T16:30:00+00:00', author_id: 7}]"));

        final List<Event> events = dao(client).getEventsForAttendee(7);

        assertEquals("events", client.table);
        assertEquals(List.of(11), List.copyOf(client.values));
        assertEquals(2, client.calls);
        assertEquals(List.of(11), events.stream().map(Event::getId).collect(java.util.stream.Collectors.toList()));
    }

    @Test
    void getEventsForAttendeeWithNoAttendanceDoesNotQueryEvents() {
        final RecordingClient client = new RecordingClient(new JSONArray());

        assertTrue(dao(client).getEventsForAttendee(7).isEmpty());
        assertEquals(1, client.calls);
    }

    @Test
    void getEventsWithNoIdsDoesNotCallSupabase() {
        final RecordingClient client = new RecordingClient(new JSONArray());

        assertTrue(dao(client).getEvents(List.of()).isEmpty());
        assertEquals(0, client.calls);
    }

    @Test
    void getUsernamesAsksOnlyForIdAndUsername() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{id: 7, username: 'alice'}, {id: 9, username: 'bob'}]"));

        final Map<Integer, String> names = dao(client).getUsernames(Set.of(7, 9));

        assertEquals("users", client.table);
        assertEquals("id,username", client.columns);
        assertFalse(client.columns.contains("password"));
        assertEquals(1, client.calls);
        assertEquals(Map.of(7, "alice", 9, "bob"), names);
    }

    @Test
    void getUsernamesWithNoIdsDoesNotCallSupabase() {
        final RecordingClient client = new RecordingClient(new JSONArray());

        assertTrue(dao(client).getUsernames(Set.of()).isEmpty());
        assertEquals(0, client.calls);
    }

    @Test
    void getCalendarsForMemberReadsTheUsersMembershipsWithCalendarsEmbedded() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{shared_calendars: {id: 6, name: 'Zed', calendar_memberships: [{user_id: 7}], events: []}},"
                        + " {shared_calendars: {id: 2, name: 'Alpha', calendar_memberships: [{user_id: 7},"
                        + " {user_id: 8}], events: [{id: 1}]}}]"));

        final List<SharedCalendar> calendars = dao(client).getCalendarsForMember(7);

        assertEquals("calendar_memberships", client.table);
        assertEquals("user_id", client.column);
        assertEquals("7", client.value);
        assertEquals("shared_calendars(id,name,calendar_memberships(user_id),events(id))", client.columns);
        assertEquals(1, client.calls);
        assertEquals(2, calendars.size());
        assertEquals(2, calendars.get(0).getCalendarId());
        assertEquals("Alpha", calendars.get(0).getCalendarName());
        assertEquals(Set.of(7, 8), calendars.get(0).getMemberIds());
        assertEquals(6, calendars.get(1).getCalendarId());
    }

    @Test
    void loadedEventsUseStoredAttendeesWhenPresent() {
        final RecordingClient client = new RecordingClient(new JSONArray(
                "[{id: 11, name: 'Lecture', description: '', starts_at: '2026-12-04T15:00:00+00:00',"
                        + " ends_at: '2026-12-04T16:00:00+00:00', author_id: 7,"
                        + " event_attendees: [{user_id: 9}]}]"));

        final Event event = dao(client).getEvents(List.of(11)).get(0);

        assertEquals(Set.of(9), event.getAttendeeIDs());
    }

    private static SupabaseCalendarDataAccessObject dao(SupabaseClient client) {
        return new SupabaseCalendarDataAccessObject(client, ZONE);
    }

    /** Records reads and supplies a response without making a network request. */
    private static final class RecordingClient extends SupabaseClient {
        private final JSONArray response;
        private int calls;
        private String table;
        private String column;
        private String value;
        private Collection<?> values;
        private String columns;

        private RecordingClient(JSONArray response) {
            super("https://example.invalid", "test-key");
            this.response = response;
        }

        @Override
        public JSONArray selectWhereEquals(String table, String column, String value, String columns) {
            calls++;
            this.table = table;
            this.column = column;
            this.value = value;
            this.columns = columns;
            return response;
        }

        @Override
        public JSONArray selectWhereIn(String table, String column, Collection<?> values, String columns) {
            calls++;
            this.table = table;
            this.column = column;
            this.values = values;
            this.columns = columns;
            return response;
        }
    }
}
