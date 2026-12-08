package use_case.view_calendar;

import java.util.List;

import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.NoCurrentUserException;

/**
 * Opens My Calendar for the logged-in user (Use Case 8, Calendar View).
 *
 * <p>My Calendar is not a stored calendar. It gathers every event the user created or joined,
 * and lists the user as its only member.</p>
 */
public class ViewMyCalendarInteractor implements ViewMyCalendarInputBoundary {

    /** The id My Calendar carries, because it is not a stored calendar. */
    public static final int MY_CALENDAR_ID = 0;

    static final String COULD_NOT_LOAD_MESSAGE = "Could not load your events. Please try again.";

    private final ViewMyCalendarDataAccessInterface myCalendarDataAccess;
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final ViewCalendarOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param myCalendarDataAccess  where the user's events are read from
     * @param currentUserDataAccess who is logged in
     * @param presenter             where the result goes
     */
    public ViewMyCalendarInteractor(ViewMyCalendarDataAccessInterface myCalendarDataAccess,
                                    CurrentUserDataAccessInterface currentUserDataAccess,
                                    ViewCalendarOutputBoundary presenter) {
        this.myCalendarDataAccess = myCalendarDataAccess;
        this.currentUserDataAccess = currentUserDataAccess;
        this.presenter = presenter;
    }

    /**
     * Opens My Calendar.
     *
     * @throws NoCurrentUserException if nobody is logged in, which means the screens were wired wrongly
     */
    @Override
    public void execute() {
        final User currentUser = currentUserDataAccess.getCurrentUser();
        if (currentUser == null) {
            throw new NoCurrentUserException();
        }

        try {
            final List<EventSummary> events = EventSummaries.sortedSummariesOf(
                    myCalendarDataAccess.getEventsForAttendee(currentUser.getId()));
            presenter.prepareSuccessView(new ViewCalendarOutputData(MY_CALENDAR_ID, "", events,
                    List.of(currentUser.getUsername())));
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(COULD_NOT_LOAD_MESSAGE);
        }
    }
}
