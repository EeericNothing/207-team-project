package interface_adapter.join_calendar;

import interface_adapter.view_calendar.ViewCalendarController;
import use_case.join_calendar.JoinCalendarOutputBoundary;
import use_case.join_calendar.JoinCalendarOutputData;

/**
 * Opens the joined calendar and publishes feedback to the join form.
 */
public final class JoinCalendarPresenter implements JoinCalendarOutputBoundary {

    private final ViewCalendarController viewCalendarController;
    private final JoinCalendarViewModel joinCalendarViewModel;

    /**
     * Creates a presenter for the two join outcomes.
     *
     * @param viewCalendarController opens the shared calendar with the given ID
     * @param joinCalendarViewModel holds the join form feedback
     */
    public JoinCalendarPresenter(ViewCalendarController viewCalendarController,
                                 JoinCalendarViewModel joinCalendarViewModel) {
        this.viewCalendarController = viewCalendarController;
        this.joinCalendarViewModel = joinCalendarViewModel;
    }

    @Override
    public void prepareSuccessView(JoinCalendarOutputData output) {
        viewCalendarController.execute(output.getCalendarId());
        joinCalendarViewModel.getState().setErrorMessage(null);
        joinCalendarViewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String message) {
        joinCalendarViewModel.getState().setErrorMessage(message);
        joinCalendarViewModel.firePropertyChanged();
    }
}
