package use_case.leave_calendar;

import java.util.List;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.notify_event.NotifyEventInputBoundary;
import use_case.notify_event.NotifyEventInputData;

/**
 * Processes a request for the current user to leave a shared calendar.
 */
public final class LeaveCalendarInteractor implements LeaveCalendarInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final LeaveCalendarDataAccessInterface calendars;
    private final LeaveCalendarOutputBoundary presenter;
    private final NotifyEventInputBoundary notifier;

    public LeaveCalendarInteractor(CurrentUserDataAccessInterface session,
                                   LeaveCalendarDataAccessInterface calendars,
                                   LeaveCalendarOutputBoundary presenter) {
        this(session, calendars, presenter, input -> { });
    }

    public LeaveCalendarInteractor(CurrentUserDataAccessInterface session,
                                   LeaveCalendarDataAccessInterface calendars,
                                   LeaveCalendarOutputBoundary presenter,
                                   NotifyEventInputBoundary notifier) {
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

        final List<Event> cancelled;
        try {
            cancelled = calendars.leaveAndReturnCancelled(input.getCalendarId(), user.getId());
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not confirm that you left the calendar. Please try again.");
            return;
        }
        for (Event event : cancelled) {
            try {
                notifier.execute(new NotifyEventInputData(event.getId(), event.getEventName(),
                        user.getId(), event.getAttendeeIDs(),
                        NotifyEventInputData.ChangeType.CANCELLED));
            }
            catch (RuntimeException exception) {
                // The completed departure must not be undone by notification failures.
            }
        }
        presenter.prepareSuccessView();
    }
}
