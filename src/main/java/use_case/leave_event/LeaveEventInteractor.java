package use_case.leave_event;

import java.util.HashSet;
import java.util.Set;

import entity.Event;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.notify_event.EventNotificationInputBoundary;
import use_case.notify_event.EventNotificationInputData;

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
    private final EventNotificationInputBoundary eventNotifier;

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
        this(eventDataAccess, currentUserDataAccess, presenter, notification -> { });
    }

    /**
     * Creates the use case with an event notification boundary (Use Case 16).
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     * @param eventNotifier         notifies attendees when the author leaves and cancels the event
     */
    public LeaveEventInteractor(LeaveEventDataAccessInterface eventDataAccess,
                                CurrentUserDataAccessInterface currentUserDataAccess,
                                LeaveEventOutputBoundary presenter,
                                EventNotificationInputBoundary eventNotifier) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
        this.eventNotifier = eventNotifier == null ? notification -> { } : eventNotifier;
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
            final String eventName = event.getEventName();
            final Set<Integer> attendees = new HashSet<>(event.getAttendeeIDs());
            eventDataAccess.delete(eventId);
            notifyCancelled(eventId, eventName, user, attendees);
            presenter.prepareSuccessView(new LeaveEventOutputData(eventId, eventName, true));
        }
        else {
            event.leaveEvent(user);
            try {
                eventDataAccess.update(event);
            }
            catch (DataAccessException exception) {
                event.joinEvent(user);
                throw exception;
            }
            presenter.prepareSuccessView(new LeaveEventOutputData(eventId, event.getEventName(), false));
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
