package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.notify_event.NotifyEventInputData;

/** Persistence tests for UC4, UC15, and UC16 data access objects. */
class AvailabilityPersistenceTest {

    @TempDir
    private Path tempDir;

    @Test
    void localFileStorePersistsAcrossInstancesAndDelegatesCalendarAndEvents() {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User alice = users.save(new User(0, "alice", "pw", "alice@example.com", new ArrayList<>()));
        final User bob = users.save(new User(0, "bob", "pw", "bob@example.com", new ArrayList<>()));
        users.setCurrentUser(alice);

        final InMemoryCalendarDataAccessObject calendars = new InMemoryCalendarDataAccessObject();
        final TimeSlot eventSlot = new TimeSlot(
                LocalDateTime.of(2026, 12, 7, 13, 0), LocalDateTime.of(2026, 12, 7, 14, 0));
        calendars.saveCalendar(new SharedCalendar(1, "Study", "pw", Set.of(alice.getId(), bob.getId()), List.of()));
        calendars.save(new Event(0, "Review", "", eventSlot, alice.getId()), 1);

        final Path file = tempDir.resolve("availability.json");
        final FileAvailabilityDataAccessObject first =
                new FileAvailabilityDataAccessObject(file, users, users, calendars);
        final List<TimeSlot> freeSlots = List.of(new TimeSlot(
                LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 11, 0)));
        first.saveAvailability(alice.getId(), freeSlots);

        final FileAvailabilityDataAccessObject reopened =
                new FileAvailabilityDataAccessObject(file, users, users, calendars);
        assertEquals(freeSlots, reopened.getAvailability(alice.getId()));
        assertTrue(reopened.getAvailability(bob.getId()).isEmpty());
        assertEquals(List.of(eventSlot), reopened.getAttendingEventTimes(alice.getId()));
        assertEquals("Study", reopened.getCalendar(1).getCalendarName());
    }

    @Test
    void corruptLocalFileThrowsWithoutOverwriting() throws Exception {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        final User alice = users.save(new User(0, "alice", "pw", "alice@example.com", new ArrayList<>()));
        users.setCurrentUser(alice);
        final Path file = tempDir.resolve("bad.json");
        Files.writeString(file, "not valid json");

        final FileAvailabilityDataAccessObject store =
                new FileAvailabilityDataAccessObject(file, users, users, new InMemoryCalendarDataAccessObject());
        assertThrows(DataAccessException.class, () -> store.getAvailability(alice.getId()));
        assertThrows(DataAccessException.class, () -> store.saveAvailability(alice.getId(), List.of()));
        assertEquals("not valid json", Files.readString(file));
    }

    @Test
    void supabaseAvailabilityUpdatesOnlyAvailabilityColumnAndReadsAttendingTimes() {
        final FakeSupabaseClient client = new FakeSupabaseClient();
        final SupabaseCalendarDataAccessObject calendarDao = new SupabaseCalendarDataAccessObject(client);
        final SupabaseAvailabilityDataAccessObject dao =
                new SupabaseAvailabilityDataAccessObject(client, calendarDao);

        final List<TimeSlot> free = List.of(new TimeSlot(
                LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 0)));
        dao.saveAvailability(1, free);
        assertEquals(1, client.updateCount);
        assertEquals(Set.of("availability"), client.storedUserRow.keySet());
        assertEquals(free, dao.getAvailability(1));

        assertThrows(DataAccessException.class, () -> dao.saveAvailability(0, free));
        client.failUpdate = true;
        assertThrows(DataAccessException.class, () -> dao.saveAvailability(1, free));
    }

    @Test
    void notificationFailureLogPersistsJsonLinesAndUnconfiguredEmailFails() throws Exception {
        final Path logFile = tempDir.resolve("failures.jsonl");
        final FileNotificationFailureLog log = new FileNotificationFailureLog(logFile);
        final NotifyEventInputData request = new NotifyEventInputData(
                12, "Standup", 1, Set.of(1, 2), NotifyEventInputData.ChangeType.CANCELLED);
        log.recordFailure(request, 2, "No email recorded.");

        final List<String> lines = Files.readAllLines(logFile);
        assertEquals(1, lines.size());
        final JSONObject parsed = new JSONObject(lines.get(0));
        assertEquals(12, parsed.getInt("eventId"));
        assertEquals(2, parsed.getInt("attendeeId"));

        assertThrows(DataAccessException.class, () -> new ResendEmailService("", "")
                .sendEmail("test@example.com", "Subject", "Body"));
    }

    private static final class FakeSupabaseClient extends SupabaseClient {
        private JSONObject storedUserRow = new JSONObject();
        private int updateCount;
        private boolean failUpdate;

        private FakeSupabaseClient() {
            super("https://example.supabase.co", "test-key");
        }

        @Override
        public JSONArray selectWhereEquals(String table, String column, String value, String columns) {
            return new JSONArray().put(storedUserRow);
        }

        @Override
        public JSONArray updateWhereEqualsReturning(String table, String column, String value, JSONObject changes) {
            if (failUpdate) {
                throw new DataAccessException("Supabase unreachable");
            }
            assertEquals("users", table);
            assertEquals("id", column);
            assertEquals("1", value);
            updateCount++;
            storedUserRow = changes;
            return new JSONArray().put(storedUserRow);
        }
    }
}
