package interface_adapter.set_availability;

import java.time.LocalDate;

import use_case.set_availability.SetAvailabilityInputBoundary;
import use_case.set_availability.SetAvailabilityInputData;

/**
 * Controller for Use Case 4 (Set Up Own Availability).
 */
public final class SetAvailabilityController {

    private final SetAvailabilityInputBoundary interactor;

    /**
     * Creates a controller forwarding availability load and save actions to the interactor.
     *
     * @param interactor the input boundary
     */
    public SetAvailabilityController(SetAvailabilityInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Loads availability for the 7-day period starting on {@code periodStart}.
     *
     * @param periodStart first day of the period
     */
    public void load(LocalDate periodStart) {
        interactor.load(periodStart);
    }

    /**
     * Saves the edited availability slots for the displayed period.
     *
     * @param periodStart           first day of the period
     * @param selectedSlots         336 half-hour free flags
     * @param confirmEventConflicts true if the user already confirmed event overlap warnings
     */
    public void save(LocalDate periodStart, boolean[] selectedSlots, boolean confirmEventConflicts) {
        interactor.save(new SetAvailabilityInputData(periodStart, selectedSlots, confirmEventConflicts));
    }
}
