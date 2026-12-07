package interface_adapter.filter_availability;

import interface_adapter.ViewModel;

public class FilterAvailabilityViewModel extends ViewModel<FilterAvailabilityState> {
    public FilterAvailabilityViewModel() {
        super("filtered availability");
        setState(new FilterAvailabilityState());
    }
}
