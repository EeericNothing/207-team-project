package interface_adapter.set_availability;

import use_case.set_availability.SetAvailabilityOutputBoundary;
import use_case.set_availability.SetAvailabilityOutputData;

/**
 * Presenter for Use Case 4 (Set Up Own Availability).
 */
public final class SetAvailabilityPresenter implements SetAvailabilityOutputBoundary {

    private final SetAvailabilityViewModel viewModel;

    /**
     * Creates a presenter updating the given view model.
     *
     * @param viewModel the availability view model
     */
    public SetAvailabilityPresenter(SetAvailabilityViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareLoadedView(SetAvailabilityOutputData outputData) {
        final SetAvailabilityState state = viewModel.getState();
        state.setPeriodStart(outputData.getPeriodStart());
        state.setSelectedSlots(outputData.getSelectedSlots());
        state.setOccupiedSlots(outputData.getOccupiedSlots());
        state.setStatusMessage(outputData.getMessage());
        state.setError(false);
        state.setSaved(false);
        state.setConflictWarning(null);
        state.incrementRevision();
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareSavedView(SetAvailabilityOutputData outputData) {
        final SetAvailabilityState state = viewModel.getState();
        state.setPeriodStart(outputData.getPeriodStart());
        state.setSelectedSlots(outputData.getSelectedSlots());
        state.setOccupiedSlots(outputData.getOccupiedSlots());
        state.setStatusMessage(outputData.getMessage());
        state.setError(false);
        state.setSaved(true);
        state.setConflictWarning(null);
        state.incrementRevision();
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareConflictWarning(String warningMessage) {
        final SetAvailabilityState state = viewModel.getState();
        state.setConflictWarning(warningMessage);
        state.setStatusMessage(warningMessage);
        state.setError(false);
        state.setSaved(false);
        viewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final SetAvailabilityState state = viewModel.getState();
        state.setConflictWarning(null);
        state.setStatusMessage(errorMessage);
        state.setError(true);
        state.setSaved(false);
        viewModel.firePropertyChanged();
    }
}
