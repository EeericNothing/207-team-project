package use_case.filter_availability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/** Unit tests for Use Case 15 (Filter Calendars to see user availability). */
class FilterAvailabilityInteractorTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void computesHeatmapCountsExcludesAttendedEventsAndSupportsAdditionalAllFreeFilter() {
        final FakeHarness harness = seededHarness();

        // Default (null selection): both Alice (1) and Bob (2) included.
        // Slot 18 (09:00-09:30): Alice free (no event), Bob free (no event) -> 2
        // Slot 19 (09:30-10:00): Alice free, Bob free BUT attending event -> 1 (Alice only)
        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, null, false));

        assertNotNull(harness.output);
        assertNull(harness.error);
        assertEquals(Set.of(1, 2), harness.output.getSelectedMemberIds());
        assertEquals(2, harness.output.getFreeCounts()[18]);
        assertEquals(List.of("alice", "bob"), harness.output.getFreeMembersBySlot().get(18));
        assertEquals(1, harness.output.getFreeCounts()[19]);
        assertEquals(List.of("alice"), harness.output.getFreeMembersBySlot().get(19));

        // Extension 2a: "onlyAllSelectedFree" keeps slot 18 (2/2) and masks slot 19 (1/2 -> 0).
        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, Set.of(1, 2), true));
        assertEquals(2, harness.output.getFreeCounts()[18]);
        assertEquals(0, harness.output.getFreeCounts()[19]);
        assertTrue(harness.output.getFreeMembersBySlot().get(19).isEmpty());
    }

    @Test
    void subsetAndEmptySelectionFilterCorrectly() {
        final FakeHarness harness = seededHarness();

        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, Set.of(2), false));
        assertEquals(1, harness.output.getFreeCounts()[18]);
        assertEquals(0, harness.output.getFreeCounts()[19]);

        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, Set.of(), false));
        assertEquals(0, harness.output.getFreeCounts()[18]);
        assertTrue(harness.output.getSelectedMemberIds().isEmpty());
    }

    @Test
    void rejectsNonMembersOutsiderIdsAndStorageErrors() {
        final FakeHarness harness = seededHarness();

        // Non-member ID requested in filter
        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, Set.of(1, 99), false));
        assertNotNull(harness.error);
        assertNull(harness.output);

        // Current user not in calendar
        harness.error = null;
        harness.currentUser = new User(99, "outsider", "pw", "out@example.com", new ArrayList<>());
        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, null, false));
        assertNotNull(harness.error);

        // Storage exception
        harness.error = null;
        harness.currentUser = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        harness.failReads = true;
        harness.interactor().execute(new FilterAvailabilityInputData(10, MONDAY, null, false));
        assertNotNull(harness.error);
    }

    private static FakeHarness seededHarness() {
        final FakeHarness harness = new FakeHarness();
        harness.currentUser = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        harness.calendars.put(10, new SharedCalendar(10, "CSC207", "pw", Set.of(1, 2), List.of()));
        harness.usernames.put(1, "alice");
        harness.usernames.put(2, "bob");
        // Overlapping intervals for Alice should still count Alice only once per slot.
        harness.availability.put(1, List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 0)),
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 9, 30))));
        harness.availability.put(2, List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 0))));
        harness.events.put(2, List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 30), LocalDateTime.of(2026, 12, 7, 10, 0))));
        return harness;
    }

    private static final class FakeHarness implements CurrentUserDataAccessInterface,
            FilterAvailabilityDataAccessInterface, FilterAvailabilityOutputBoundary {
        private User currentUser;
        private final Map<Integer, SharedCalendar> calendars = new HashMap<>();
        private final Map<Integer, String> usernames = new HashMap<>();
        private final Map<Integer, List<TimeSlot>> availability = new HashMap<>();
        private final Map<Integer, List<TimeSlot>> events = new HashMap<>();
        private boolean failReads;
        private FilterAvailabilityOutputData output;
        private String error;

        private FilterAvailabilityInteractor interactor() {
            return new FilterAvailabilityInteractor(this, this, this);
        }

        @Override
        public User getCurrentUser() {
            return currentUser;
        }

        @Override
        public SharedCalendar getCalendar(int calendarId) {
            if (failReads) {
                throw new DataAccessException("Storage failure");
            }
            return calendars.get(calendarId);
        }

        @Override
        public Map<Integer, String> getUsernames(Set<Integer> userIds) {
            final Map<Integer, String> result = new HashMap<>();
            for (int id : userIds) {
                if (usernames.containsKey(id)) {
                    result.put(id, usernames.get(id));
                }
            }
            return result;
        }

        @Override
        public List<TimeSlot> getAvailability(int userId) {
            return availability.getOrDefault(userId, List.of());
        }

        @Override
        public List<TimeSlot> getAttendingEventTimes(int userId) {
            return events.getOrDefault(userId, List.of());
        }

        @Override
        public void prepareSuccessView(FilterAvailabilityOutputData outputData) {
            this.output = outputData;
            this.error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
            this.output = null;
        }
    }
}
