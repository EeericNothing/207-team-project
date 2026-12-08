package use_case.leave_calendar;

import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * Processes a request for the current user to leave a shared calendar.
 */
public final class LeaveCalendarInteractor implements LeaveCalendarInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final LeaveCalendarDataAccessInterface calendars;
    private final LeaveCalendarOutputBoundary presenter;

    public LeaveCalendarInteractor(CurrentUserDataAccessInterface session,
                                   LeaveCalendarDataAccessInterface calendars,
                                   LeaveCalendarOutputBoundary presenter) {
        this.session = session;
        this.calendars = calendars;
        this.presenter = presenter;
    }

    @Override
    public void execute(LeaveCalendarInputData input) {
        final User user = session.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView("Log in to leave a calendar.");
            return;
        }

        try {
            calendars.leaveCalendar(input.getCalendarId(), user.getId());
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not confirm that you left the calendar. Please try again.");
            return;
        }
        presenter.prepareSuccessView();
    }
}
