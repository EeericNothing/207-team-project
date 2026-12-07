package use_case.set_availability;

import java.time.LocalDate;

/**
 * Input data for saving a user's availability for a 7-day period (Use Case 4).
 */
public final class SetAvailabilityInputData {

    private final LocalDate periodStart;
    private final boolean[] selectedSlots;
    private final boolean confirmEventConflicts;

    /**
     * Creates a save request for the displayed 7-day period.
     *
     * @param periodStart           first day of the 7-day period
     * @param selectedSlots         336 half-hour free/busy flags
     * @param confirmEventConflicts whether the user has confirmed keeping changes that overlap attended events
     */
    public SetAvailabilityInputData(LocalDate periodStart, boolean[] selectedSlots, boolean confirmEventConflicts) {
        this.periodStart = periodStart;
        this.selectedSlots = selectedSlots == null ? null : selectedSlots.clone();
        this.confirmEventConflicts = confirmEventConflicts;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public boolean[] getSelectedSlots() {
        return selectedSlots == null ? null : selectedSlots.clone();
    }

    public boolean isConfirmEventConflicts() {
        return confirmEventConflicts;
    }
}
