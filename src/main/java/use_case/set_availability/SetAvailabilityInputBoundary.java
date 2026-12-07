package use_case.set_availability;

import java.time.LocalDate;

/**
 * Input boundary for Use Case 4 (Set Up Own Availability).
 */
public interface SetAvailabilityInputBoundary {

    /**
     * Loads the logged-in user's saved availability and attended events for a 7-day period.
     *
     * @param periodStart first day of the period
     */
    void load(LocalDate periodStart);

    /**
     * Saves the logged-in user's edited availability for a 7-day period.
     *
     * @param inputData the edited slots and conflict-confirmation flag
     */
    void save(SetAvailabilityInputData inputData);
}
