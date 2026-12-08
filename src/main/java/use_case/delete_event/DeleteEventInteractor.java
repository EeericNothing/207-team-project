package use_case.delete_event;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * The delete-event use case (Use Case 11): the rules for removing an event.
 */
public class DeleteEventInteractor implements DeleteEventInputBoundary {

    private static final String NOT_LOGGED_IN = "You must be logged in to delete an event.";
    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String NOT_AUTHOR = "Only the author of an event can delete it.";
    private static final String UNAVAILABLE = "The event could not be deleted. Nothing was changed.";

    private final DeleteEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final DeleteEventOutputBoundary presenter;

    /**
     * Creates the use case.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     */
    public DeleteEventInteractor(DeleteEventDataAccessInterface eventDataAccess,
                                 CurrentUserDataAccessInterface currentUserDataAccess,
                                 DeleteEventOutputBoundary presenter) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(DeleteEventInputData inputData) {
        final User user = currentUserDataAccess.getCurrentUser();

        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
        }
        else {
            try {
                delete(user, inputData.getEventId());
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView(UNAVAILABLE);
            }
        }
    }

    private void delete(User user, int eventId) {
        final Event event = eventDataAccess.get(eventId);

        if (event == null) {
            presenter.prepareFailView(NOT_FOUND);
        }
        else if (!event.isAuthor(user)) {
            presenter.prepareFailView(NOT_AUTHOR);
        }
        else {
            final Event cancelled = eventDataAccess.cancel(event, user.getId());
            final String eventName = cancelled.getEventName();
            presenter.prepareSuccessView(new DeleteEventOutputData(eventId, eventName));
        }
    }

}
