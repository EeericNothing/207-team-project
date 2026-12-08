package use_case.leave_event;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * The leave-event use case (Use Case 14): the rules for no longer attending.
 *
 * <p>An event cannot exist without its author, so when the author leaves, the event is
 * deleted instead.</p>
 */
public class LeaveEventInteractor implements LeaveEventInputBoundary {

    private static final String NOT_LOGGED_IN = "You must be logged in to leave an event.";
    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String NOT_ATTENDING = "You are not attending this event.";
    private static final String UNAVAILABLE = "You could not be removed from the event. Nothing was changed.";

    private final LeaveEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final LeaveEventOutputBoundary presenter;

    /**
     * Creates the use case.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     */
    public LeaveEventInteractor(LeaveEventDataAccessInterface eventDataAccess,
                                CurrentUserDataAccessInterface currentUserDataAccess,
                                LeaveEventOutputBoundary presenter) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(LeaveEventInputData inputData) {
        final User user = currentUserDataAccess.getCurrentUser();

        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
        }
        else {
            try {
                leave(user, inputData.getEventId());
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView(UNAVAILABLE);
            }
        }
    }

    private void leave(User user, int eventId) {
        final Event event = eventDataAccess.get(eventId);

        if (event == null) {
            presenter.prepareFailView(NOT_FOUND);
        }
        else if (!event.isAttending(user)) {
            presenter.prepareFailView(NOT_ATTENDING);
        }
        else if (event.isAuthor(user)) {
            final Event cancelled = eventDataAccess.cancel(event, user.getId());
            final String eventName = cancelled.getEventName();
            presenter.prepareSuccessView(new LeaveEventOutputData(eventId, eventName, true));
        }
        else {
            event.leaveEvent(user);
            try {
                eventDataAccess.removeAttendee(event, user.getId());
            }
            catch (DataAccessException exception) {
                event.joinEvent(user);
                throw exception;
            }
            presenter.prepareSuccessView(new LeaveEventOutputData(eventId, event.getEventName(), false));
        }
    }

}
