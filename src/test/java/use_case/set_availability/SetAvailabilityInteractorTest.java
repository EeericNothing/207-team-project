package use_case.set_availability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/** Unit tests for Use Case 4 (Set Up Own Availability). */
class SetAvailabilityInteractorTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void loadReflectsSavedAvailabilityAndAttendedEvents() {
        final InMemoryHarness harness = new InMemoryHarness();
        harness.setUser(new User(1, "ishaan", "pw", "ishaan@example.com", new ArrayList<>()));
        harness.availability.put(1, List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 0))));
        harness.events.put(1, List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 14, 15), LocalDateTime.of(2026, 12, 7, 14, 45))));

        harness.interactor().load(MONDAY);

        assertNotNull(harness.loaded);
        assertTrue(harness.loaded.getSelectedSlots()[18]);
        assertTrue(harness.loaded.getSelectedSlots()[19]);
        assertFalse(harness.loaded.getSelectedSlots()[20]);
        assertTrue(harness.loaded.getOccupiedSlots()[28]);
        assertTrue(harness.loaded.getOccupiedSlots()[29]);
        assertNull(harness.error);
    }

    @Test
    void saveMergesAdjacentSlotsWithoutDuplicatesAndPreservesOutsidePeriods() {
        final InMemoryHarness harness = new InMemoryHarness();
        harness.setUser(new User(1, "ishaan", "pw", "ishaan@example.com", new ArrayList<>()));
        final TimeSlot earlierWeek = new TimeSlot(
                LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 1, 11, 0));
        final TimeSlot crossesBoundary = new TimeSlot(
                LocalDateTime.of(2026, 12, 13, 23, 0), LocalDateTime.of(2026, 12, 14, 2, 0));
        harness.availability.put(1, List.of(earlierWeek, crossesBoundary));

        final boolean[] selected = new boolean[AvailabilitySlotGrid.TOTAL_SLOTS];
        selected[18] = true;
        selected[19] = true;
        selected[20] = true;

        harness.interactor().save(new SetAvailabilityInputData(MONDAY, selected, false));

        assertNotNull(harness.saved);
        assertTrue(harness.saved.isSaved());
        assertEquals(List.of(
                earlierWeek,
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 30)),
                new TimeSlot(LocalDateTime.of(2026, 12, 14, 0, 0), LocalDateTime.of(2026, 12, 14, 2, 0))),
                harness.availability.get(1));
    }

    @Test
    void markingOrUnmarkingSlotWithAttendedEventWarnsUnlessConfirmed() {
        final InMemoryHarness harness = new InMemoryHarness();
        harness.setUser(new User(1, "ishaan", "pw", "ishaan@example.com", new ArrayList<>()));
        final TimeSlot attended = new TimeSlot(
                LocalDateTime.of(2026, 12, 7, 10, 0), LocalDateTime.of(2026, 12, 7, 10, 30));
        harness.events.put(1, List.of(attended));
        harness.availability.put(1, List.of());

        final boolean[] selected = new boolean[AvailabilitySlotGrid.TOTAL_SLOTS];
        selected[20] = true;

        // Extension 3c: selecting an attended-event slot warns first.
        harness.interactor().save(new SetAvailabilityInputData(MONDAY, selected, false));
        assertNotNull(harness.conflictWarning);
        assertTrue(harness.conflictWarning.contains("marking yourself free"));
        assertTrue(harness.availability.get(1).isEmpty());

        // Confirming saves availability while leaving attended events untouched.
        harness.conflictWarning = null;
        harness.interactor().save(new SetAvailabilityInputData(MONDAY, selected, true));
        assertNotNull(harness.saved);
        assertEquals(List.of(attended), harness.events.get(1));

        // Extension 5a: unselecting an attended-event slot warns first.
        harness.saved = null;
        final boolean[] cleared = new boolean[AvailabilitySlotGrid.TOTAL_SLOTS];
        harness.interactor().save(new SetAvailabilityInputData(MONDAY, cleared, false));
        assertNotNull(harness.conflictWarning);
        assertTrue(harness.conflictWarning.contains("outside your availability"));
        assertEquals(List.of(attended), harness.availability.get(1));
    }

    @Test
    void storageFailureReportsErrorAndLeavesPreviouslySavedAvailabilityIntact() {
        final InMemoryHarness harness = new InMemoryHarness();
        harness.setUser(new User(1, "ishaan", "pw", "ishaan@example.com", new ArrayList<>()));
        final List<TimeSlot> original = List.of(
                new TimeSlot(LocalDateTime.of(2026, 12, 7, 8, 0), LocalDateTime.of(2026, 12, 7, 9, 0)));
        harness.availability.put(1, original);
        harness.failOnSave = true;

        final boolean[] edited = new boolean[AvailabilitySlotGrid.TOTAL_SLOTS];
        edited[20] = true;
        harness.interactor().save(new SetAvailabilityInputData(MONDAY, edited, false));

        assertNotNull(harness.error);
        assertNull(harness.saved);
        assertEquals(original, harness.availability.get(1));
    }

    @Test
    void loggedOutUserReceivesError() {
        final InMemoryHarness harness = new InMemoryHarness();
        harness.interactor().load(MONDAY);
        assertNotNull(harness.error);
        harness.error = null;
        harness.interactor().save(new SetAvailabilityInputData(
                MONDAY, new boolean[AvailabilitySlotGrid.TOTAL_SLOTS], false));
        assertNotNull(harness.error);
    }

    private static final class InMemoryHarness implements CurrentUserDataAccessInterface,
            SetAvailabilityDataAccessInterface, SetAvailabilityOutputBoundary {
        private User currentUser;
        private final Map<Integer, List<TimeSlot>> availability = new HashMap<>();
        private final Map<Integer, List<TimeSlot>> events = new HashMap<>();
        private boolean failOnSave;
        private SetAvailabilityOutputData loaded;
        private SetAvailabilityOutputData saved;
        private String conflictWarning;
        private String error;

        private void setUser(User user) {
            this.currentUser = user;
        }

        private SetAvailabilityInteractor interactor() {
            return new SetAvailabilityInteractor(this, this, this);
        }

        @Override
        public User getCurrentUser() {
            return currentUser;
        }

        @Override
        public List<TimeSlot> getAvailability(int userId) {
            return availability.getOrDefault(userId, List.of());
        }

        @Override
        public void saveAvailability(int userId, List<TimeSlot> slots) {
            if (failOnSave) {
                throw new DataAccessException("Storage unavailable");
            }
            availability.put(userId, new ArrayList<>(slots));
        }

        @Override
        public List<TimeSlot> getAttendingEventTimes(int userId) {
            return events.getOrDefault(userId, List.of());
        }

        @Override
        public void prepareLoadedView(SetAvailabilityOutputData outputData) {
            this.loaded = outputData;
        }

        @Override
        public void prepareSavedView(SetAvailabilityOutputData outputData) {
            this.saved = outputData;
        }

        @Override
        public void prepareConflictWarning(String warningMessage) {
            this.conflictWarning = warningMessage;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
        }
    }
}
