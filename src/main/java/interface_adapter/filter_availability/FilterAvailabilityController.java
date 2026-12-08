package interface_adapter.filter_availability;

import java.time.LocalDate;
import java.util.Set;

import use_case.filter_availability.FilterAvailabilityInputBoundary;
import use_case.filter_availability.FilterAvailabilityInputData;

/**
 * Controller for Use Case 15 (Filter Calendars to see user availability).
 */
public final class FilterAvailabilityController {

    private final FilterAvailabilityInputBoundary interactor;

    /**
     * Creates a controller for filtering shared calendar availability.
     *
     * @param interactor the filter availability interactor
     */
    public FilterAvailabilityController(FilterAvailabilityInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Applies a member and additional-option availability filter to a calendar week.
     *
     * @param calendarId          the shared calendar ID
     * @param weekStart           first day of the shown 7-day week
     * @param selectedMemberIds   chosen member IDs, or null to include all members
     * @param onlyAllSelectedFree true to highlight only slots where all selected members are free
     */
    public void execute(int calendarId, LocalDate weekStart,
                        Set<Integer> selectedMemberIds, boolean onlyAllSelectedFree) {
        interactor.execute(new FilterAvailabilityInputData(
                calendarId, weekStart, selectedMemberIds, onlyAllSelectedFree));
    }
}
