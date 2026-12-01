package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import use_case.DataAccessException;

/** Checks the Java adapter's contract with the create calendar database function. */
class SupabaseCalendarDataAccessObjectTest {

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

    /** Records function calls and supplies a response without making a network request. */
    private static final class RecordingClient extends SupabaseClient {
        private final JSONArray response;
        private int calls;
        private String function;
        private JSONObject arguments;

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
    }
}
