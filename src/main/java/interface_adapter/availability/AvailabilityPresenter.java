package interface_adapter.availability;

import use_case.availability.AvailabilityOutputBoundary;
import use_case.availability.AvailabilityOutputData;

public class AvailabilityPresenter implements AvailabilityOutputBoundary {
    private final AvailabilityViewModel model;

    public AvailabilityPresenter(AvailabilityViewModel model) {
        this.model = model;
    }
    @Override
    public void prepareSuccessView(AvailabilityOutputData response) {
        final AvailabilityState state = model.getState();
        state.setFirstDay(response.getFirstDay().toString());
        state.setSelected(response.getSelected());
        state.setOccupied(response.getOccupied());
        state.setMessage(response.isSaved() ? "Availability saved." : "Availability loaded.");
        state.setConfirmationRequired(false);
        state.advanceRevision();
        model.firePropertyChanged();
    }
    @Override
    public void prepareFailView(String message) {
        model.getState().setMessage(message);
        model.getState().setConfirmationRequired(false);
        model.firePropertyChanged();
    }
    @Override
    public void prepareConflictView(String message) {
        model.getState().setMessage(message);
        model.getState().setConfirmationRequired(true);
        model.firePropertyChanged();
    }
}
