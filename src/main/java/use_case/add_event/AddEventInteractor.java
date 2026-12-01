package use_case.add_event;

import java.time.LocalDateTime;

import entity.Event;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/**
 * The add-event use case (Use Case 9): the rules for creating an event.
 */
public class AddEventInteractor implements AddEventInputBoundary {

    private static final String NOT_LOGGED_IN = "You must be logged in to add an event.";
    private static final String INVALID_TIME = "Invalid Time Selected";
    private static final String NAME_REQUIRED = "Please give the event a name.";
    private static final String UNAVAILABLE = "The event could not be saved. Please try again.";

    private final AddEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final AddEventOutputBoundary presenter;

    /**
     * Creates the use case.
     *
     * @param eventDataAccess       where events are stored
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the outcome is reported
     */
    public AddEventInteractor(AddEventDataAccessInterface eventDataAccess,
                              CurrentUserDataAccessInterface currentUserDataAccess,
                              AddEventOutputBoundary presenter) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(AddEventInputData inputData) {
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
                add(user, inputData);
            }
            catch (DataAccessException exception) {
                presenter.prepareFailView(UNAVAILABLE);
            }
        }
    }

    private void add(User author, AddEventInputData inputData) {
        String description = inputData.getDescription();
        if (description == null) {
            description = "";
        }
        final Event event;
        event = new Event(Event.UNSAVED_ID, inputData.getName().trim(), description,
                new TimeSlot(inputData.getStart(), inputData.getEnd()), author.getId());

        final Event saved = eventDataAccess.save(event, inputData.getCalendarId());
        presenter.prepareSuccessView(new AddEventOutputData(saved.getId(), saved.getEventName()));
    }

    private static boolean isValidTime(LocalDateTime start, LocalDateTime end) {
        return start != null && end != null && end.isAfter(start);
    }
}
