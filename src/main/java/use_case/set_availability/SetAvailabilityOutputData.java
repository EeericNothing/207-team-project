package use_case.set_availability;

import java.time.LocalDate;

/**
 * Output data for Use Case 4 (Set Up Own Availability).
 */
public final class SetAvailabilityOutputData {

    private final LocalDate periodStart;
    private final boolean[] selectedSlots;
    private final boolean[] occupiedSlots;
    private final boolean saved;
    private final String message;

    /**
     * Creates the view-facing result for a loaded or saved availability period.
     *
     * @param periodStart   first day of the 7-day period
     * @param selectedSlots free flags for the period
     * @param occupiedSlots attended-event flags for the period
     * @param saved         true when this output confirms a save
     * @param message       user-facing status message
     */
    public SetAvailabilityOutputData(LocalDate periodStart, boolean[] selectedSlots,
                                     boolean[] occupiedSlots, boolean saved, String message) {
        this.periodStart = periodStart;
        this.selectedSlots = selectedSlots.clone();
        this.occupiedSlots = occupiedSlots.clone();
        this.saved = saved;
        this.message = message;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public boolean[] getSelectedSlots() {
        return selectedSlots.clone();
    }

    public boolean[] getOccupiedSlots() {
        return occupiedSlots.clone();
    }

    public boolean isSaved() {
        return saved;
    }

    public String getMessage() {
        return message;
    }
}
