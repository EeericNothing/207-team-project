package use_case.join_event;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * The join-event use case (Use Case 12): the rules for becoming an attendee.
 */
public class JoinEventInteractor implements JoinEventInputBoundary {

    private static final String NOT_LOGGED_IN = "You must be logged in to join an event.";
    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String ALREADY_ATTENDING = "You are already attending this event.";
    private static final String UNAVAILABLE = "You could not be added to the event. Nothing was changed.";

    private final JoinEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final JoinEventOutputBoundary presenter;

    /**
     * Creates the use case.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     */
    public JoinEventInteractor(JoinEventDataAccessInterface eventDataAccess,
                               CurrentUserDataAccessInterface currentUserDataAccess,
                               JoinEventOutputBoundary presenter) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(JoinEventInputData inputData) {
        final User user = currentUserDataAccess.getCurrentUser();

        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
        }
        else {
            try {
                join(user, inputData.getEventId());
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView(UNAVAILABLE);
            }
        }
    }

    /**
     * Adds the user to the event, and puts the event back as it was if that cannot be stored.
     */
    private void join(User user, int eventId) {
        final Event event = eventDataAccess.get(eventId);

        if (event == null) {
            presenter.prepareFailView(NOT_FOUND);
        }
        else if (event.isAttending(user)) {
            presenter.prepareFailView(ALREADY_ATTENDING);
        }
        else {
            event.joinEvent(user);
            try {
                eventDataAccess.addAttendee(event, user.getId());
            }
            catch (DataAccessException exception) {
                event.leaveEvent(user);
                throw exception;
            }
            presenter.prepareSuccessView(new JoinEventOutputData(event.getId(), event.getEventName()));
        }
    }
}
