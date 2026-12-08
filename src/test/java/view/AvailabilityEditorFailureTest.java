package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.TimeSlot;
import entity.User;
import interface_adapter.set_availability.SetAvailabilityController;
import interface_adapter.set_availability.SetAvailabilityPresenter;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import use_case.DataAccessException;
import use_case.set_availability.SetAvailabilityDataAccessInterface;
import use_case.set_availability.SetAvailabilityInteractor;

/** Checks retry behaviour and prevents stale data from being saved after a failed load. */
class AvailabilityEditorFailureTest {
    @Test
    void saveFailureKeepsDraftAndRetryCommitsIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Store store = new Store();
            final EditAvailabilityView editor = editor(store);
            editor.openPeriod(LocalDate.of(2026, 12, 7));
            editor.toggleSlotForTest(18);
            store.failSave = true;
            editor.pressSaveForTest();
            assertTrue(editor.getDraftSlots()[18]);
            assertTrue(store.saved.isEmpty());
            assertTrue(editor.getStatusText().contains("could not be saved"));
            store.failSave = false;
            editor.pressSaveForTest();
            assertEquals(1, store.saved.size());
            assertTrue(editor.getStatusText().contains("saved"));
        });
    }

    @Test
    void failedNavigationDisablesSaveUntilTheRequestedWeekLoads() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Store store = new Store();
            final EditAvailabilityView editor = editor(store);
            editor.openPeriod(LocalDate.of(2026, 12, 7));
            editor.toggleSlotForTest(18);
            store.failRead = true;
            editor.openPeriod(LocalDate.of(2026, 12, 14));
            editor.pressSaveForTest();
            assertEquals(0, store.writes);
            assertTrue(editor.getDraftSlots()[18]);
            store.failRead = false;
            editor.openPeriod(LocalDate.of(2026, 12, 14));
            assertFalse(editor.getDraftSlots()[18]);
            editor.toggleSlotForTest(20);
            editor.pressSaveForTest();
            assertEquals(LocalDate.of(2026, 12, 14), store.saved.get(0).getStart().toLocalDate());
            editor.reset();
            editor.pressSaveForTest();
            assertEquals(1, store.writes);
            assertFalse(editor.getDraftSlots()[20]);
        });
    }

    private static EditAvailabilityView editor(Store store) {
        final SetAvailabilityViewModel model = new SetAvailabilityViewModel();
        final User user = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        return new EditAvailabilityView(model, new SetAvailabilityController(
                new SetAvailabilityInteractor(() -> user, store, new SetAvailabilityPresenter(model))));
    }

    private static final class Store implements SetAvailabilityDataAccessInterface {
        private boolean failRead;
        private boolean failSave;
        private int writes;
        private List<TimeSlot> saved = List.of();

        @Override
        public List<TimeSlot> getAvailability(int userId) {
            if (failRead) {
                throw new DataAccessException("offline");
            }
            return saved;
        }

        @Override
        public void saveAvailability(int userId, List<TimeSlot> slots) {
            if (failSave) {
                throw new DataAccessException("offline");
            }
            writes++;
            saved = List.copyOf(slots);
        }

        @Override
        public List<TimeSlot> getAttendingEventTimes(int userId) {
            return List.of();
        }
    }
}
