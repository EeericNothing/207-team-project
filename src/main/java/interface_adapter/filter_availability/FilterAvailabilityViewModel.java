package interface_adapter.filter_availability;

import interface_adapter.ViewModel;

/**
 * View model for Use Case 15 (Filter Calendars to see user availability).
 */
public final class FilterAvailabilityViewModel extends ViewModel<FilterAvailabilityState> {

    public static final String VIEW_NAME = "filter availability";
    public static final String FILTER_BUTTON_LABEL = "Filter";
    public static final String ALL_FREE_OPTION_LABEL = "Only show when everyone selected is free";
    public static final String CLEAR_FILTER_LABEL = "Clear availability filter";

    /**
     * Creates the view model with no active filter.
     */
    public FilterAvailabilityViewModel() {
        super(VIEW_NAME);
        setState(new FilterAvailabilityState());
    }

    /**
     * Clears any active heatmap overlay and error message.
     */
    public void clear() {
        setState(new FilterAvailabilityState());
        firePropertyChanged();
    }
}
