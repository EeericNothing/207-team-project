package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;

/** Prevents malformed JSON from being interpreted as an empty availability schedule. */
class AvailabilityStorageRegressionTest {
    @TempDir
    private Path directory;

    @Test
    void wrongTypedLocalScheduleCannotBeReadOrOverwritten() throws Exception {
        final Path file = directory.resolve("availability.json");
        final String corrupt = "{\"alice\":{\"start\":\"invalid\"},\"bob\":[]}";
        Files.writeString(file, corrupt);
        final FileAvailabilityDataAccessObject store = local(file);
        assertThrows(DataAccessException.class, () -> store.getAvailability(1));
        assertThrows(DataAccessException.class, () -> store.saveAvailability(1, List.of()));
        assertEquals(corrupt, Files.readString(file));
    }

    @Test
    void invalidTimeInLocalScheduleIsPreservedForRecovery() throws Exception {
        final Path file = directory.resolve("availability.json");
        final String corrupt = "{\"alice\":[{\"start\":\"tomorrow\",\"end\":\"later\"}]}";
        Files.writeString(file, corrupt);
        assertThrows(DataAccessException.class, () -> local(file).saveAvailability(1, List.of()));
        assertEquals(corrupt, Files.readString(file));
    }

    @Test
    void otherUsersSurviveReplacementAndNoTemporaryFilesRemain() throws Exception {
        final Path file = directory.resolve("availability.json");
        Files.writeString(file, "{\"bob\":[]}");
        final TimeSlot free = new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0),
                LocalDateTime.of(2026, 12, 7, 10, 0));
        local(file).saveAvailability(1, List.of(free, free));
        assertEquals(List.of(free), local(file).getAvailability(1));
        assertTrue(new JSONObject(Files.readString(file)).has("bob"));
        try (java.util.stream.Stream<Path> files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void supabaseRejectsMissingNullAndWrongTypedAvailability() {
        for (String row : List.of("{}", "{availability:null}", "{availability:{}}")) {
            final SupabaseClient client = new ReadClient(new JSONArray().put(new JSONObject(row)));
            final SupabaseAvailabilityDataAccessObject store =
                    new SupabaseAvailabilityDataAccessObject(client, null);
            assertThrows(DataAccessException.class, () -> store.getAvailability(1));
        }
        assertThrows(DataAccessException.class,
                () -> new SupabaseAvailabilityDataAccessObject(
                        new ReadClient(new JSONArray()), null).getAvailability(1));
    }

    @Test
    void zeroUpdatedRowsCannotBeReportedAsSaved() {
        final SupabaseClient client = new ReadClient(new JSONArray()) {
            @Override
            public JSONArray updateWhereEqualsReturning(String table, String column, String value, JSONObject changes) {
                return new JSONArray();
            }
        };
        assertThrows(DataAccessException.class,
                () -> new SupabaseAvailabilityDataAccessObject(client, null).saveAvailability(1, List.of()));
    }

    private static FileAvailabilityDataAccessObject local(Path file) {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        users.save(new User(0, "alice", "pw", "alice@example.com", new ArrayList<>()));
        return new FileAvailabilityDataAccessObject(file, users, users, null);
    }

    private static class ReadClient extends SupabaseClient {
        private final JSONArray rows;

        ReadClient(JSONArray rows) {
            super("https://example.supabase.co", "test-key");
            this.rows = rows;
        }

        @Override
        public JSONArray selectWhereEquals(String table, String column, String value, String columns) {
            return rows;
        }
    }
}
