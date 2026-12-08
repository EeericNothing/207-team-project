package use_case.modify_event;

import java.time.LocalDateTime;
import java.util.HashSet;

import entity.Event;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.notify_event.NotifyEventInputBoundary;
import use_case.notify_event.NotifyEventInputData;

/**
 * The modify-event use case (Use Case 10): the rules for changing an event.
 *
 * <p>Cancelling an edit never reaches this use case: the screen simply discards what the
 * user typed, so the stored event is untouched.</p>
 */
public class ModifyEventInteractor implements ModifyEventInputBoundary {

    private static final String NOT_LOGGED_IN = "You must be logged in to edit an event.";
    private static final String NOT_FOUND = "This event no longer exists.";
    private static final String NOT_AUTHOR = "Only the author of an event can edit it.";
    private static final String INVALID_TIME = "Invalid Time Selected";
    private static final String NAME_REQUIRED = "Please give the event a name.";
    private static final String UNAVAILABLE = "The changes could not be saved. The event is unchanged.";

    private final ModifyEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final ModifyEventOutputBoundary presenter;
    private final NotifyEventInputBoundary eventNotifier;

    /**
     * Creates the use case.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     */
    public ModifyEventInteractor(ModifyEventDataAccessInterface eventDataAccess,
                                 CurrentUserDataAccessInterface currentUserDataAccess,
                                 ModifyEventOutputBoundary presenter) {
        this(eventDataAccess, currentUserDataAccess, presenter, input -> { });
    }

    /**
     * Creates the use case with a Use Case 16 notification boundary.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     * @param eventNotifier         notifies attendees after the edit is saved
     */
    public ModifyEventInteractor(ModifyEventDataAccessInterface eventDataAccess,
                                 CurrentUserDataAccessInterface currentUserDataAccess,
                                 ModifyEventOutputBoundary presenter,
                                 NotifyEventInputBoundary eventNotifier) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
        this.eventNotifier = eventNotifier == null ? input -> { } : eventNotifier;
    }

    @Override
    public void execute(ModifyEventInputData inputData) {
        final User user = currentUserDataAccess.getCurrentUser();

        if (user == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
        }
        else if (!isValidTime(inputData.getStart(), inputData.getEnd())) {
            presenter.prepareFailView(INVALID_TIME);
        }
        else if (inputData.getName() == null || inputData.getName().trim().isEmpty()) {
            presenter.prepareFailView(NAME_REQUIRED);
        }
        else {
            try {
                modify(user, inputData);
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView(UNAVAILABLE);
            }
        }
    }

    /**
     * Applies the changes, and puts the old details back if they cannot be stored.
     */
    private void modify(User user, ModifyEventInputData inputData) {
        final Event event = eventDataAccess.get(inputData.getEventId());

        if (event == null) {
            presenter.prepareFailView(NOT_FOUND);
        }
        else if (!event.isAuthor(user)) {
            presenter.prepareFailView(NOT_AUTHOR);
        }
        else {
            final String oldName = event.getEventName();
            final String oldDescription = event.getEventDescription();
            final TimeSlot oldTime = event.getTime();

            String description = inputData.getDescription();
            if (description == null) {
                description = "";
            }
            event.modifyEvent(inputData.getName().trim(), description,
                    new TimeSlot(inputData.getStart(), inputData.getEnd()));
            final Event saved;
            try {
                saved = eventDataAccess.updateDetails(event, user.getId());
            }
            catch (DataAccessException exception) {
                event.modifyEvent(oldName, oldDescription, oldTime);
                throw exception;
            }
            notifyEventChanged(saved, user);
            presenter.prepareSuccessView(new ModifyEventOutputData(saved.getId(), saved.getEventName()));
        }
    }

    private void notifyEventChanged(Event event, User actor) {
        try {
            eventNotifier.execute(new NotifyEventInputData(
                    event.getId(), event.getEventName(), actor.getId(),
                    new HashSet<>(event.getAttendeeIDs()), NotifyEventInputData.ChangeType.DETAILS_CHANGED));
        }
        catch (RuntimeException ignored) {
            // A notification failure never undoes a saved event change.
        }
    }

    private static boolean isValidTime(LocalDateTime start, LocalDateTime end) {
        return start != null && end != null && end.isAfter(start);
    }
}
