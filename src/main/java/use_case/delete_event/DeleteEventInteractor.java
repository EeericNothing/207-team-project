package use_case.delete_event;

import java.util.HashSet;
import java.util.Set;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.notify_event.EventNotificationInputBoundary;
import use_case.notify_event.EventNotificationInputData;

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
    private final EventNotificationInputBoundary eventNotifier;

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
        this(eventDataAccess, currentUserDataAccess, presenter, notification -> { });
    }

    /**
     * Creates the use case with an event notification boundary (Use Case 16).
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     * @param eventNotifier         notifies attendees after a confirmed cancellation
     */
    public DeleteEventInteractor(DeleteEventDataAccessInterface eventDataAccess,
                                 CurrentUserDataAccessInterface currentUserDataAccess,
                                 DeleteEventOutputBoundary presenter,
                                 EventNotificationInputBoundary eventNotifier) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
        this.eventNotifier = eventNotifier == null ? notification -> { } : eventNotifier;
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
            final String eventName = event.getEventName();
            final Set<Integer> attendees = new HashSet<>(event.getAttendeeIDs());
            eventDataAccess.delete(eventId);
            notifyCancelled(eventId, eventName, user, attendees);
            presenter.prepareSuccessView(new DeleteEventOutputData(eventId, eventName));
        }
    }

    private void notifyCancelled(int eventId, String eventName, User actor, Set<Integer> attendees) {
        try {
            eventNotifier.execute(new EventNotificationInputData(
                    eventId,
                    eventName,
                    actor.getId(),
                    attendees,
                    EventNotificationInputData.Change.CANCELLED));
        }
        catch (RuntimeException ignored) {
            // Notification failures never undo a confirmed cancellation.
        }
    }
}
