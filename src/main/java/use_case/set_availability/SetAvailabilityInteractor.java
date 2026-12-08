package use_case.set_availability;

import java.time.LocalDate;
import java.util.List;

import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * Interactor for Use Case 4 (Set Up Own Availability).
 *
 * <p>Validates session state, merges edited slots into non-overlapping intervals without
 * duplicating free time, warns on changes affecting slots with attended events (without
 * modifying any event), and preserves previously saved availability if storage fails.</p>
 */
public final class SetAvailabilityInteractor implements SetAvailabilityInputBoundary {

    private static final String NOT_LOGGED_IN = "Log in to manage your availability.";
    private static final String INVALID_PERIOD = "Choose a valid start date.";
    private static final String LOAD_FAILED = "Your availability could not be loaded. Please try again.";
    private static final String SAVE_FAILED =
            "Your availability could not be saved. Your selections are still on screen; please try again.";
    private static final String LOADED_MESSAGE =
            "Click or drag across slots to mark when you are free, then click Save.";
    private static final String SAVED_MESSAGE = "Availability saved.";

    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final SetAvailabilityDataAccessInterface availabilityDataAccess;
    private final SetAvailabilityOutputBoundary presenter;

    /**
     * Creates the Set Up Own Availability interactor.
     *
     * @param currentUserDataAccess  supplies the logged-in user
     * @param availabilityDataAccess persists and loads availability and attended event times
     * @param presenter              receives the outcome
     */
    public SetAvailabilityInteractor(CurrentUserDataAccessInterface currentUserDataAccess,
                                     SetAvailabilityDataAccessInterface availabilityDataAccess,
                                     SetAvailabilityOutputBoundary presenter) {
        this.currentUserDataAccess = currentUserDataAccess;
        this.availabilityDataAccess = availabilityDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void load(LocalDate periodStart) {
        final User user = currentUserDataAccess.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
            return;
        }
        if (periodStart == null) {
            presenter.prepareFailView(INVALID_PERIOD);
            return;
        }
        try {
            final List<TimeSlot> stored = availabilityDataAccess.getAvailability(user.getId());
            final List<TimeSlot> attended = availabilityDataAccess.getAttendingEventTimes(user.getId());
            final boolean[] selected = AvailabilitySlotGrid.toSelectedFlags(periodStart, stored);
            final boolean[] occupied = AvailabilitySlotGrid.toOccupiedFlags(periodStart, attended);
            presenter.prepareLoadedView(new SetAvailabilityOutputData(
                    periodStart, selected, occupied, false, LOADED_MESSAGE));
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(LOAD_FAILED);
        }
    }

    @Override
    public void save(SetAvailabilityInputData inputData) {
        final User user = currentUserDataAccess.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
            return;
        }
        if (inputData == null || inputData.getPeriodStart() == null
                || inputData.getSelectedSlots() == null
                || inputData.getSelectedSlots().length != AvailabilitySlotGrid.TOTAL_SLOTS) {
            presenter.prepareFailView(INVALID_PERIOD);
            return;
        }
        try {
            final LocalDate periodStart = inputData.getPeriodStart();
            final boolean[] edited = inputData.getSelectedSlots();
            final List<TimeSlot> existing = availabilityDataAccess.getAvailability(user.getId());
            final List<TimeSlot> attended = availabilityDataAccess.getAttendingEventTimes(user.getId());
            final boolean[] previous = AvailabilitySlotGrid.toSelectedFlags(periodStart, existing);
            final boolean[] occupied = AvailabilitySlotGrid.toOccupiedFlags(periodStart, attended);

            if (!inputData.isConfirmEventConflicts()) {
                final String warning = detectEventConflictWarning(previous, edited, occupied);
                if (warning != null) {
                    presenter.prepareConflictWarning(warning);
                    return;
                }
            }

            final List<TimeSlot> updated = AvailabilitySlotGrid.replacePeriod(periodStart, edited, existing);
            availabilityDataAccess.saveAvailability(user.getId(), updated);
            user.setAvailability(updated);
            presenter.prepareSavedView(new SetAvailabilityOutputData(
                    periodStart, edited, occupied, true, SAVED_MESSAGE));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            presenter.prepareFailView(SAVE_FAILED);
        }
    }

    private static String detectEventConflictWarning(boolean[] previous, boolean[] edited, boolean[] occupied) {
        boolean markedFreeDuringEvent = false;
        boolean unmarkedDuringEvent = false;
        for (int i = 0; i < edited.length; i++) {
            if (occupied[i] && previous[i] != edited[i]) {
                if (edited[i]) {
                    markedFreeDuringEvent = true;
                }
                else {
                    unmarkedDuringEvent = true;
                }
            }
        }
        if (markedFreeDuringEvent && unmarkedDuringEvent) {
            return "Some changed slots overlap events you are attending. "
                    + "Keep your availability changes? Your events will remain unchanged.";
        }
        if (markedFreeDuringEvent) {
            return "You are marking yourself free during an event you joined. "
                    + "Keep this selection? Your event will remain unchanged.";
        }
        if (unmarkedDuringEvent) {
            return "An event you are attending now falls outside your availability. "
                    + "Save anyway? The event itself will remain unchanged.";
        }
        return null;
    }
}
