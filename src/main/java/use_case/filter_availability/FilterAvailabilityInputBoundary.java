package use_case.filter_availability;

/**
 * Input boundary for Use Case 15 (Filter Calendars to see user availability).
 */
public interface FilterAvailabilityInputBoundary {

    /**
     * Computes the availability heatmap for the requested calendar, week, and member filters.
     *
     * @param inputData the calendar, week, selected members, and additional filter options
     */
    void execute(FilterAvailabilityInputData inputData);
}
