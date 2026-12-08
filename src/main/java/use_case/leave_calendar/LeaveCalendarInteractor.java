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
    private final use_case.notify_event.NotifyEventInputBoundary notifier;

    public LeaveCalendarInteractor(CurrentUserDataAccessInterface session,
                                   LeaveCalendarDataAccessInterface calendars,
                                   LeaveCalendarOutputBoundary presenter) {
        this(session, calendars, presenter, input -> { });
    }

    public LeaveCalendarInteractor(CurrentUserDataAccessInterface session,
                                   LeaveCalendarDataAccessInterface calendars,
                                   LeaveCalendarOutputBoundary presenter,
                                   use_case.notify_event.NotifyEventInputBoundary notifier) {
        this.session = session;
        this.calendars = calendars;
        this.presenter = presenter;
        this.notifier = notifier;
    }

    @Override
    public void execute(LeaveCalendarInputData input) {
        final User user = session.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView("Log in to leave a calendar.");
            return;
        }

        final java.util.List<entity.Event> cancelled;
        try {
            cancelled = calendars.leaveAndReturnCancelled(input.getCalendarId(), user.getId());
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not confirm that you left the calendar. Please try again.");
            return;
        }
        for (entity.Event event : cancelled) {
            try {
                notifier.execute(new use_case.notify_event.NotifyEventInputData(event.getId(), event.getEventName(),
                        user.getId(), event.getAttendeeIDs(),
                        use_case.notify_event.NotifyEventInputData.ChangeType.CANCELLED));
            }
            catch (RuntimeException exception) {
                // The completed departure must not be undone by notification failures.
            }
        }
        presenter.prepareSuccessView();
    }
}
