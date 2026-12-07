package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import entity.Event;
import entity.TimeSlot;
import use_case.DataAccessException;

/** Checks the Java adapter's contracts with Supabase calendar and event storage. */
class SupabaseCalendarDataAccessObjectTest {

    @Test
    void savesEventAndAttendeesUsingTheAssignedEventId() {
        final RecordingClient client = new RecordingClient(new JSONArray("[{id: 81}]"));
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);
        final Event event = new Event(Event.UNSAVED_ID, "Review", "Project review",
                new TimeSlot(LocalDateTime.of(2026, 12, 8, 10, 0),
                        LocalDateTime.of(2026, 12, 8, 11, 0)), 7);
        event.replaceAttendees(Set.of(7, 8, 9));

        final Event stored = calendars.save(event, 42);

        assertEquals(81, stored.getId());
        assertEquals("events", client.insertTable);
        assertEquals(42, client.insertedRow.getInt("calendar_id"));
        assertEquals("Review", client.insertedRow.getString("name"));
        assertEquals("Project review", client.insertedRow.getString("description"));
        assertEquals(7, client.insertedRow.getInt("author_id"));
        assertFalse(client.insertedRow.has("id"));
        assertEquals("set_event_attendees", client.noContentFunction);
        assertEquals(81, client.noContentArguments.getInt("p_event_id"));
        final JSONArray attendeeIds = client.noContentArguments.getJSONArray("p_user_ids");
        final Set<Integer> savedAttendeeIds = new HashSet<>();
        for (int i = 0; i < attendeeIds.length(); i++) {
            savedAttendeeIds.add(attendeeIds.getInt(i));
        }
        assertEquals(Set.of(7, 8, 9), savedAttendeeIds);
        assertEquals(Set.of(7, 8, 9), stored.getAttendeeIDs());
    }

    @Test
    void rejectsAnInvalidEventInsertResponseBeforeSavingAttendees() {
        final RecordingClient client = new RecordingClient(new JSONArray("[{}]"));
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);
        final Event event = new Event(Event.UNSAVED_ID, "Review", "",
                new TimeSlot(LocalDateTime.of(2026, 12, 8, 10, 0),
                        LocalDateTime.of(2026, 12, 8, 11, 0)), 7);

        assertThrows(DataAccessException.class, () -> calendars.save(event, 42));
        assertEquals(0, client.noContentCalls);
    }

    @Test
    void loadsAttendeeIdsFromTheEventAttendeesRelation() {
        final JSONArray rows = new JSONArray().put(new JSONObject()
                .put("id", 81)
                .put("name", "Review")
                .put("description", "Project review")
                .put("starts_at", "2026-12-08T10:00:00Z")
                .put("ends_at", "2026-12-08T11:00:00Z")
                .put("author_id", 7)
                .put("event_attendees", new JSONArray()
                        .put(new JSONObject().put("user_id", 7))
                        .put(new JSONObject().put("user_id", 9))));
        final RecordingClient client = new RecordingClient(new JSONArray());
        client.selectResponse = rows;
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(
                client, ZoneOffset.UTC);

        final Event event = calendars.get(81);

        assertEquals(Set.of(7, 9), event.getAttendeeIDs());
    }

    @Test
    void getEventReturnsTheEventWithItsAttendeesForAKnownId() {
        final RecordingClient client = new RecordingClient(new JSONArray());
        client.selectResponse = new JSONArray().put(eventRow());
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(
                client, ZoneOffset.UTC);

        final Event event = calendars.getEvent(81);

        assertEquals(81, event.getId());
        assertEquals("Review", event.getEventName());
        assertEquals(7, event.getAuthorID());
        assertEquals(Set.of(7, 9), event.getAttendeeIDs());
        assertEquals(LocalDateTime.of(2026, 12, 8, 10, 0), event.getTime().getStart());
    }

    @Test
    void getEventReturnsNullForAnUnknownId() {
        final RecordingClient client = new RecordingClient(new JSONArray());
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(
                client, ZoneOffset.UTC);

        assertNull(calendars.getEvent(404));
    }

    @Test
    void getEventReportsAFailureToReachSupabase() {
        final RecordingClient client = new RecordingClient(new JSONArray());
        client.selectFailure = new DataAccessException("offline");
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);

        assertThrows(DataAccessException.class, () -> calendars.getEvent(81));
    }

    @Test
    void sendsCalendarAndCreatorInOneCallAndReturnsTheAssignedId() {
        final RecordingClient client = new RecordingClient(new JSONArray("[{calendar_id: 42}]"));
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);

        assertEquals(42, calendars.createWithFirstMember("Study group", "calendar-password", 7));

        assertEquals(1, client.calls);
        assertEquals("create_shared_calendar", client.function);
        assertEquals("Study group", client.arguments.getString("p_name"));
        assertEquals("calendar-password", client.arguments.getString("p_password"));
        assertEquals(7, client.arguments.getInt("p_creator_id"));
    }

    @Test
    void rejectsAResponseWithoutACalendarId() {
        final RecordingClient client = new RecordingClient(new JSONArray().put(new JSONObject()));
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);

        assertThrows(DataAccessException.class,
                () -> calendars.createWithFirstMember("Study group", "calendar-password", 7));
    }

    @Test
    void rejectsAnUnsavedCreatorBeforeCallingSupabase() {
        final RecordingClient client = new RecordingClient(new JSONArray());
        final SupabaseCalendarDataAccessObject calendars = new SupabaseCalendarDataAccessObject(client);

        assertThrows(DataAccessException.class,
                () -> calendars.createWithFirstMember("Study group", "calendar-password", 0));
        assertEquals(0, client.calls);
    }

    private static JSONObject eventRow() {
        return new JSONObject()
                .put("id", 81)
                .put("name", "Review")
                .put("description", "Project review")
                .put("starts_at", "2026-12-08T10:00:00Z")
                .put("ends_at", "2026-12-08T11:00:00Z")
                .put("author_id", 7)
                .put("event_attendees", new JSONArray()
                        .put(new JSONObject().put("user_id", 7))
                        .put(new JSONObject().put("user_id", 9)));
    }

    /** Records database calls and supplies responses without making network requests. */
    private static final class RecordingClient extends SupabaseClient {
        private final JSONArray response;
        private int calls;
        private String function;
        private JSONObject arguments;
        private String insertTable;
        private JSONObject insertedRow;
        private String noContentFunction;
        private JSONObject noContentArguments;
        private int noContentCalls;
        private JSONArray selectResponse = new JSONArray();
        private DataAccessException selectFailure;

        private RecordingClient(JSONArray response) {
            super("https://example.invalid", "test-key");
            this.response = response;
        }

        @Override
        public JSONArray callFunction(String function, JSONObject arguments) {
            calls++;
            this.function = function;
            this.arguments = arguments;
            return response;
        }

        @Override
        public JSONArray insert(String table, JSONObject row) {
            insertTable = table;
            insertedRow = row;
            return response;
        }

        @Override
        public void callFunctionNoContent(String function, JSONObject arguments) {
            noContentCalls++;
            noContentFunction = function;
            noContentArguments = arguments;
        }

        @Override
        public JSONArray selectWhereEquals(String table, String column, String value, String columns) {
            if (selectFailure != null) {
                throw selectFailure;
            }
            return selectResponse;
        }
    }
}
