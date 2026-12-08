package use_case.view_event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import entity.Event;
import entity.SharedCalendar;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.NoCurrentUserException;

/**
 * Opens one event for the logged-in user (Use Case 13, Event View).
 *
 * <p>Checks that the calendar exists and the user is a member, then that the event is
 * still on that calendar, and builds what the dialog shows. It never writes, and it
 * depends only on interfaces.</p>
 */
public class ViewEventInteractor implements ViewEventInputBoundary {

    static final String CALENDAR_NOT_FOUND_MESSAGE = "That calendar does not exist.";
    static final String NOT_A_MEMBER_MESSAGE = "You are not a member of this calendar.";
    static final String EVENT_NOT_FOUND_MESSAGE = "That event no longer exists. The calendar will refresh.";
    static final String COULD_NOT_LOAD_MESSAGE = "Could not load the event. Please try again.";
    static final String UNKNOWN_USER_NAME = "Unknown user";

    private final ViewEventDataAccessInterface eventDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final ViewEventOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param eventDataAccess       where events, calendars and usernames are read from
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the result goes
     */
    public ViewEventInteractor(ViewEventDataAccessInterface eventDataAccess,
                               CurrentUserDataAccessInterface currentUserDataAccess,
                               ViewEventOutputBoundary presenter) {
        this.eventDataAccess = eventDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    /**
     * Opens the event.
     *
     * @param inputData which event to open
     * @throws NoCurrentUserException if nobody is logged in, which means the screens were wired wrongly
     */
    @Override
    public void execute(ViewEventInputData inputData) {
        final User currentUser = currentUserDataAccess.getCurrentUser();
        if (currentUser == null) {
            throw new NoCurrentUserException();
        }

        try {
            if (inputData.getCalendarId() == use_case.view_calendar.ViewMyCalendarInteractor.MY_CALENDAR_ID) {
                final Event event = eventDataAccess.getEvent(inputData.getEventId());
                if (event == null || !event.isAttending(currentUser)) {
                    presenter.prepareEventNotFoundView(inputData.getCalendarId(), EVENT_NOT_FOUND_MESSAGE);
                }
                else {
                    presenter.prepareSuccessView(buildOutput(event, currentUser));
                }
                return;
            }
            final SharedCalendar calendar = eventDataAccess.getCalendar(inputData.getCalendarId());
            if (calendar == null) {
                presenter.prepareFailView(CALENDAR_NOT_FOUND_MESSAGE);
            }
            else if (!calendar.hasMember(currentUser.getId())) {
                presenter.prepareFailView(NOT_A_MEMBER_MESSAGE);
            }
            else {
                openEvent(inputData, calendar, currentUser);
            }
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(COULD_NOT_LOAD_MESSAGE);
        }
    }

    private void openEvent(ViewEventInputData inputData, SharedCalendar calendar, User currentUser) {
        final Event event = eventDataAccess.getEvent(inputData.getEventId());
        if (event == null || !calendar.hasEvent(event.getId())) {
            presenter.prepareEventNotFoundView(calendar.getCalendarId(), EVENT_NOT_FOUND_MESSAGE);
        }
        else {
            presenter.prepareSuccessView(buildOutput(event, currentUser));
        }
    }

    private ViewEventOutputData buildOutput(Event event, User currentUser) {
        final Set<Integer> userIds = new HashSet<>(event.getAttendeeIDs());
        userIds.add(event.getAuthorID());
        final Map<Integer, String> usernames = eventDataAccess.getUsernames(userIds);

        final List<String> attendeeNames = new ArrayList<>();
        for (Integer attendeeId : event.getAttendeeIDs()) {
            final String username = usernames.get(attendeeId);
            if (username != null) {
                attendeeNames.add(username);
            }
        }
        attendeeNames.sort(String.CASE_INSENSITIVE_ORDER);

        final String description = event.getEventDescription();
        return new ViewEventOutputData(event.getId(), event.getEventName(),
                description == null ? "" : description,
                event.getTime().getStart(), event.getTime().getEnd(),
                usernames.getOrDefault(event.getAuthorID(), UNKNOWN_USER_NAME),
                attendeeNames, event.isAttending(currentUser), event.isAuthor(currentUser));
    }
}
