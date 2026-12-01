package interface_adapter.join_calendar;

import interface_adapter.view_calendar.ViewCalendarController;
import use_case.join_calendar.JoinCalendarOutputBoundary;
import use_case.join_calendar.JoinCalendarOutputData;

/**
 * Opens the joined calendar or records an error for the join form.
 */
public final class JoinCalendarPresenter implements JoinCalendarOutputBoundary {

    private final ViewCalendarController viewCalendarController;
    private String errorMessage;

    /**
     * Creates a presenter for the two join outcomes.
     *
     * @param viewCalendarController opens the shared calendar with the given ID
     */
    public JoinCalendarPresenter(ViewCalendarController viewCalendarController) {
        this.viewCalendarController = viewCalendarController;
    }

    @Override
    public void prepareSuccessView(JoinCalendarOutputData output) {
        errorMessage = null;
        viewCalendarController.execute(output.getCalendarId());
    }

    @Override
    public void prepareFailView(String message) {
        errorMessage = message;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
