package interface_adapter.create_calendar;

import use_case.create_calendar.CreateCalendarOutputBoundary;
import use_case.create_calendar.CreateCalendarOutputData;

/**
 * Presents create calendar outcomes through the dialog's view model.
 */
public final class CreateCalendarPresenter implements CreateCalendarOutputBoundary {

    private final CreateCalendarViewModel viewModel;

    /**
     * Creates a presenter for the create calendar dialog.
     *
     * @param viewModel holds the outcome displayed by the dialog
     */
    public CreateCalendarPresenter(CreateCalendarViewModel viewModel) {
        this.viewModel = viewModel;
    }

    /** {@inheritDoc} */
    @Override
    public void prepareSuccessView(CreateCalendarOutputData output) {
        viewModel.getState().setSuccess(output.getCalendarId(), output.getCalendarName());
        viewModel.firePropertyChanged();
    }

    /** {@inheritDoc} */
    @Override
    public void prepareFailView(String message) {
        viewModel.getState().setFailure(message);
        viewModel.firePropertyChanged();
    }
}
