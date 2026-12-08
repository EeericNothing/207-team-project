package use_case.filter_availability;

/**
 * Output boundary for Use Case 15 (Filter Calendars to see user availability).
 */
public interface FilterAvailabilityOutputBoundary {

    /**
     * Updates the view with the computed heatmap and member list.
     *
     * @param outputData the filtered heatmap data
     */
    void prepareSuccessView(FilterAvailabilityOutputData outputData);

    /**
     * Reports an error and clears any stale heatmap.
     *
     * @param errorMessage the message to display
     */
    void prepareFailView(String errorMessage);
}
