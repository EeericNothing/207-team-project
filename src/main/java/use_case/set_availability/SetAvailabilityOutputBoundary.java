package use_case.set_availability;

/**
 * Output boundary for Use Case 4 (Set Up Own Availability).
 */
public interface SetAvailabilityOutputBoundary {

    /**
     * Presents loaded availability for a 7-day period.
     *
     * @param outputData the loaded slots and attended event markers
     */
    void prepareLoadedView(SetAvailabilityOutputData outputData);

    /**
     * Confirms that availability changes were persisted.
     *
     * @param outputData the saved slots and confirmation message
     */
    void prepareSavedView(SetAvailabilityOutputData outputData);

    /**
     * Warns the user that edited slots conflict with an attended event and asks to keep or undo.
     *
     * @param warningMessage details of the conflict
     */
    void prepareConflictWarning(String warningMessage);

    /**
     * Reports a load or save failure while keeping any unsaved draft intact.
     *
     * @param errorMessage the error to display
     */
    void prepareFailView(String errorMessage);
}
