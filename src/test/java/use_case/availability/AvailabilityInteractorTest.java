package use_case.availability;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import entity.TimeSlot;
import entity.User;
import interface_adapter.availability.AvailabilityPresenter;
import interface_adapter.availability.AvailabilityViewModel;
import support.SchedulingFixture;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AvailabilityInteractorTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 23);
    private final SchedulingFixture data = new SchedulingFixture();
    private final AvailabilityViewModel model = new AvailabilityViewModel();
    private final AvailabilityInteractor interactor = new AvailabilityInteractor(data, data,
            new AvailabilityPresenter(model));
    private final User user = new User(1, "ishaan", "pw", "i@example.com", new ArrayList<>());

    @BeforeEach
    void setup() {
        data.putUser(user);
        data.setCurrent(user);
    }
    @Test
    void loadsExistingSlotsAndEventWarnings() {
        data.saveAvailability(1, List.of(AvailabilityWeek.slot(DAY, 0)));
        data.setBusy(1, List.of(AvailabilityWeek.slot(DAY, 0)));
        interactor.load(DAY);
        assertTrue(model.getState().getSelected()[0]);
        assertTrue(model.getState().getOccupied()[0]);
    }
    @Test
    void savesMergedSlotsAndUpdatesSessionOnlyAfterSuccess() {
        final boolean[] selected = selected(0, 1, 2, 335);
        interactor.save(new AvailabilityInputData(DAY, selected, false));
        assertEquals(2, data.getAvailability(1).size());
        assertEquals(data.getAvailability(1), user.getAvailability());
        assertEquals("Availability saved.", model.getState().getMessage());
    }
    @Test
    void editsOnlyDisplayedWeekAndKeepsCrossingIntervals() {
        final TimeSlot spanning = new TimeSlot(DAY.minusDays(1).atStartOfDay(), DAY.plusDays(8).atStartOfDay());
        data.saveAvailability(1, List.of(spanning));
        interactor.save(new AvailabilityInputData(DAY, selected(), false));
        assertEquals(List.of(new TimeSlot(spanning.getStart(), DAY.atStartOfDay()),
                new TimeSlot(DAY.plusDays(7).atStartOfDay(), spanning.getEnd())), data.getAvailability(1));
    }
    @Test
    void failedSaveLeavesStoredAndSessionAvailabilityUnchangedAndPreservesDraftModel() {
        final List<TimeSlot> old = List.of(AvailabilityWeek.slot(DAY, 4));
        data.saveAvailability(1, old);
        user.setAvailability(old);
        interactor.load(DAY);
        data.setFailSave(true);
        interactor.save(new AvailabilityInputData(DAY, selected(7), false));
        assertEquals(old, data.getAvailability(1));
        assertEquals(old, user.getAvailability());
        assertTrue(model.getState().getSelected()[4]);
        assertTrue(model.getState().getMessage().contains("not saved"));
        assertEquals(1, model.getState().getRevision());
    }
    @Test
    void conflictRequiresConfirmationAndNeverChangesEvents() {
        final List<TimeSlot> event = List.of(AvailabilityWeek.slot(DAY, 3));
        data.setBusy(1, event);
        interactor.save(new AvailabilityInputData(DAY, selected(3), false));
        assertTrue(model.getState().isConfirmationRequired());
        assertTrue(data.getAvailability(1).isEmpty());
        interactor.save(new AvailabilityInputData(DAY, selected(3), true));
        assertEquals(event, data.getAvailability(1));
        assertEquals(event, data.getAttendingTimes(1));
    }
    @Test
    void clearingAnOccupiedSlotAlsoRequiresConfirmation() {
        data.saveAvailability(1, List.of(AvailabilityWeek.slot(DAY, 3)));
        data.setBusy(1, List.of(AvailabilityWeek.slot(DAY, 3)));
        interactor.save(new AvailabilityInputData(DAY, selected(), false));
        assertTrue(model.getState().isConfirmationRequired());
        assertEquals(1, data.getAvailability(1).size());
    }
    @Test
    void rejectsAnInvalidGridBeforeWriting() {
        interactor.save(new AvailabilityInputData(DAY, new boolean[2], true));
        assertTrue(data.getAvailability(1).isEmpty());
        assertTrue(model.getState().getMessage().contains("not saved"));
    }
    @Test
    void noSessionCannotReadOrSaveAnotherUsersAvailability() {
        data.setCurrent(null);
        interactor.load(DAY);
        assertTrue(model.getState().getMessage().contains("Log in"));
        interactor.save(new AvailabilityInputData(DAY, selected(1), true));
        assertTrue(data.getAvailability(1).isEmpty());
    }
    @Test
    void loadFailureIsReportedWithoutReplacingViewData() {
        data.setFailRead(true);
        interactor.load(DAY);
        assertTrue(model.getState().getMessage().contains("could not be loaded"));
        assertEquals(0, model.getState().getRevision());
    }
    @Test
    void intervalCoverageMergesDuplicatesAndTouchingPartialRanges() {
        final TimeSlot cell = AvailabilityWeek.slot(DAY, 0);
        final List<TimeSlot> partials = List.of(new TimeSlot(cell.getStart(), cell.getStart().plusMinutes(15)),
                new TimeSlot(cell.getStart().plusMinutes(15), cell.getEnd()), cell);
        assertTrue(AvailabilityWeek.selected(DAY, partials)[0]);
        assertFalse(AvailabilityWeek.selected(DAY, partials)[1]);
        assertEquals(1, AvailabilityWeek.merge(partials).size());
        assertFalse(cell.overlaps(AvailabilityWeek.slot(DAY, 1)));
        assertThrows(IllegalArgumentException.class, () -> AvailabilityWeek.slot(DAY, -1));
        assertThrows(IllegalArgumentException.class, () -> AvailabilityWeek.slot(DAY, 336));
    }
    @Test
    void inputAndOutputArraysCannotBeMutatedByCallers() {
        final boolean[] draft = selected(2);
        final AvailabilityInputData request = new AvailabilityInputData(DAY, draft, false);
        draft[2] = false;
        interactor.save(request);
        assertArrayEquals(selected(2), model.getState().getSelected());
        model.getState().getSelected()[2] = false;
        assertTrue(model.getState().getSelected()[2]);
    }
    private static boolean[] selected(int... indexes) {
        final boolean[] result = new boolean[AvailabilityWeek.SLOT_COUNT];
        for (int index : indexes) {
            result[index] = true;
        }
        return result;
    }
}
