package interface_adapter.filter_availability;

import use_case.filter_availability.FilterAvailabilityOutputBoundary;
import use_case.filter_availability.FilterAvailabilityOutputData;

public class FilterAvailabilityPresenter implements FilterAvailabilityOutputBoundary {
    private final FilterAvailabilityViewModel model;

    public FilterAvailabilityPresenter(FilterAvailabilityViewModel model) {
        this.model = model;
    }
    @Override
    public void prepareSuccessView(FilterAvailabilityOutputData response) {
        final FilterAvailabilityState state = model.getState();
        state.setFirstDay(response.getFirstDay().toString());
        state.setMembers(response.getMembers());
        state.setSelectedIds(response.getSelectedIds());
        state.setCounts(response.getFreeCounts());
        state.setValid(true);
        state.setMessage(response.getSelectedIds().isEmpty() ? "No members selected."
                : "Each cell shows free members / selected members. Darker green means more people are free.");
        state.advanceRevision();
        model.firePropertyChanged();
    }
    @Override
    public void prepareFailView(String message) {
        model.getState().setMessage(message);
        model.getState().setValid(false);
        model.firePropertyChanged();
    }
}
