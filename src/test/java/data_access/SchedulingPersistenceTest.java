package data_access;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import entity.User;
import entity.TimeSlot;
import support.SchedulingFixture;
import use_case.DataAccessException;
import use_case.availability.AvailabilityWeek;
import use_case.notify_event.EventNotificationInputData;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingPersistenceTest {
    @TempDir
    private Path directory;

    @Test
    void availabilitySurvivesNewDaoInstanceAndOtherUsersArePreserved() {
        final SchedulingFixture accounts = accounts();
        final Path file = directory.resolve("availability.json");
        final LocalSchedulingDataAccessObject first = new LocalSchedulingDataAccessObject(file, accounts, accounts);
        final List<TimeSlot> slots = List.of(AvailabilityWeek.slot(LocalDate.of(2026, 11, 23), 0));
        first.saveAvailability(1, slots);
        first.saveAvailability(2, List.of());
        final LocalSchedulingDataAccessObject reopened = new LocalSchedulingDataAccessObject(file, accounts, accounts);
        assertEquals(slots, reopened.getAvailability(1));
        assertTrue(reopened.getAvailability(2).isEmpty());
    }
    @Test
    void corruptStorageIsReportedAndNeverOverwrittenWithAnEmptyRecord() throws Exception {
        final SchedulingFixture accounts = accounts();
        final Path file = directory.resolve("availability.json");
        Files.writeString(file, "broken json");
        final LocalSchedulingDataAccessObject data = new LocalSchedulingDataAccessObject(file, accounts, accounts);
        assertThrows(DataAccessException.class, () -> data.getAvailability(1));
        assertThrows(DataAccessException.class, () -> data.saveAvailability(1, List.of()));
        assertEquals("broken json", Files.readString(file));
    }
    @Test
    void writeFailureDoesNotReplaceStoredFile() throws Exception {
        final SchedulingFixture accounts = accounts();
        final Path parentFile = directory.resolve("file-instead-of-directory");
        Files.writeString(parentFile, "untouched");
        final LocalSchedulingDataAccessObject data = new LocalSchedulingDataAccessObject(
                parentFile.resolve("availability.json"), accounts, accounts);
        assertThrows(DataAccessException.class, () -> data.saveAvailability(1, List.of()));
        assertEquals("untouched", Files.readString(parentFile));
    }
    @Test
    void notificationFailuresAreDurableAndContainAttendeeAndEventIds() throws Exception {
        final Path file = directory.resolve("failures.jsonl");
        final EventNotificationInputData event = new EventNotificationInputData(8, "Meeting", 1, Set.of(2),
                EventNotificationInputData.Change.CANCELLED);
        new FileNotificationFailureDataAccessObject(file).record(event, 2, "No address.");
        new FileNotificationFailureDataAccessObject(file).record(event, 3, "Delivery failed.");
        final List<String> rows = Files.readAllLines(file);
        assertEquals(2, rows.size());
        assertEquals(8, new JSONObject(rows.get(0)).getInt("eventId"));
        assertEquals(2, new JSONObject(rows.get(0)).getInt("attendeeId"));
    }
    @Test
    void supabaseUsesOneAtomicPatchAndDoesNotOverwriteAccountFields() {
        final FakeClient client = new FakeClient();
        final SupabaseSchedulingDataAccessObject data = new SupabaseSchedulingDataAccessObject(client, accounts());
        final List<TimeSlot> slots = List.of(AvailabilityWeek.slot(LocalDate.of(2026, 11, 23), 335));
        data.saveAvailability(1, slots);
        assertEquals(1, client.getWrites());
        assertEquals(Set.of("availability"), client.getRow().keySet());
        assertEquals(slots, data.getAvailability(1));
    }
    @Test
    void absentSupabaseColumnAndFailedPatchAreReported() {
        final FakeClient client = new FakeClient();
        final SupabaseSchedulingDataAccessObject data = new SupabaseSchedulingDataAccessObject(client, accounts());
        assertThrows(DataAccessException.class, () -> data.getAvailability(1));
        client.setFail(true);
        assertThrows(DataAccessException.class, () -> data.saveAvailability(1, List.of()));
        assertThrows(DataAccessException.class, () -> data.saveAvailability(0, List.of()));
    }
    @Test
    void unconfiguredEmailServiceCannotClaimSuccess() {
        assertThrows(DataAccessException.class, () -> new ResendEmailGateway(null, null)
                .send("person@example.com", "Changed", "Check the app."));
    }
    private static SchedulingFixture accounts() {
        final SchedulingFixture data = new SchedulingFixture();
        data.putUser(new User(1, "one", "pw", "one@example.com", new ArrayList<>()));
        data.putUser(new User(2, "two", "pw", "two@example.com", new ArrayList<>()));
        return data;
    }
    private static final class FakeClient extends SupabaseClient {
        private JSONObject row = new JSONObject();
        private int writes;
        private boolean fail;

        private FakeClient() {
            super("https://example.supabase.co", "test-key");
        }
        @Override
        public JSONArray selectWhereEquals(String table, String column, String value) {
            return new JSONArray().put(row);
        }
        @Override
        public JSONArray updateWhereEqualsReturning(String table, String column, String value, JSONObject update) {
            if (fail) {
                throw new DataAccessException("Service unavailable.");
            }
            assertEquals("users", table);
            assertEquals("id", column);
            assertEquals("1", value);
            writes++;
            row = update;
            return new JSONArray().put(row);
        }
        private JSONObject getRow() {
            return row;
        }
        private int getWrites() {
            return writes;
        }
        private void setFail(boolean fail) {
            this.fail = fail;
        }
    }
}
