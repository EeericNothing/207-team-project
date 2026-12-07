package interface_adapter.filter_availability;

import use_case.filter_availability.FilterAvailabilityOutputBoundary;
import use_case.filter_availability.FilterAvailabilityOutputData;

/**
 * Presenter for Use Case 15 (Filter Calendars to see user availability).
 */
public final class FilterAvailabilityPresenter implements FilterAvailabilityOutputBoundary {

    private final FilterAvailabilityViewModel viewModel;

    /**
     * Creates a presenter updating the filter availability view model.
     *
     * @param viewModel the view model observed by the calendar screen
     */
    public FilterAvailabilityPresenter(FilterAvailabilityViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(FilterAvailabilityOutputData outputData) {
        final FilterAvailabilityState state = new FilterAvailabilityState();
        state.setCalendarId(outputData.getCalendarId());
        state.setWeekStart(outputData.getWeekStart());
        state.setMembers(outputData.getMembers());
        state.setSelectedMemberIds(outputData.getSelectedMemberIds());
        state.setOnlyAllSelectedFree(outputData.isOnlyAllSelectedFree());
        state.setFreeCounts(outputData.getFreeCounts());
        state.setFreeMembersBySlot(outputData.getFreeMembersBySlot());
        state.setActive(true);
        state.setErrorMessage(null);
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final FilterAvailabilityState state = new FilterAvailabilityState();
        state.setActive(false);
        state.setErrorMessage(errorMessage);
        viewModel.setState(state);
        viewModel.firePropertyChanged();
    }
}
