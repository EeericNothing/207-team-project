package use_case.join_calendar;

import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.PasswordHasher;

/**
 * Validates join requests and reports whether the current user can open the calendar.
 */
public final class JoinCalendarInteractor implements JoinCalendarInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final JoinCalendarDataAccessInterface calendars;
    private final PasswordHasher passwordHasher;
    private final JoinCalendarOutputBoundary presenter;

    /**
     * Creates the interactor with its session, storage, password, and presentation dependencies.
     *
     * @param session supplies the logged-in user
     * @param calendars checks credentials and saves membership
     * @param passwordHasher converts the submitted password to the stored form
     * @param presenter reports the result
     */
    public JoinCalendarInteractor(CurrentUserDataAccessInterface session,
                                  JoinCalendarDataAccessInterface calendars,
                                  PasswordHasher passwordHasher,
                                  JoinCalendarOutputBoundary presenter) {
        this.session = session;
        this.calendars = calendars;
        this.passwordHasher = passwordHasher;
        this.presenter = presenter;
    }

    @Override
    public void execute(JoinCalendarInputData input) {
        final User user = session.getCurrentUser();
        final String calendarId = input.getCalendarId();
        final String password = input.getPassword();

        if (user == null) {
            presenter.prepareFailView("Log in to join a calendar.");
        }
        else if (calendarId == null || calendarId.isBlank()) {
            presenter.prepareFailView("Enter a calendar ID.");
        }
        else if (password == null || password.isBlank()) {
            presenter.prepareFailView("Enter a calendar password.");
        }
        else {
            final int parsedId;
            try {
                parsedId = Integer.parseInt(calendarId.strip());
            }
            catch (NumberFormatException exception) {
                presenter.prepareFailView("Enter a valid numeric calendar ID.");
                return;
            }
            join(parsedId, password, user.getId());
        }
    }

    private void join(int calendarId, String password, int userId) {
        final String passwordHash = passwordHasher.hash(password);
        final boolean joined;
        try {
            joined = calendars.joinIfCredentialsMatch(calendarId, passwordHash, userId);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView("Could not confirm the join. Please try again.");
            return;
        }
        if (joined) {
            presenter.prepareSuccessView(new JoinCalendarOutputData(calendarId));
        }
        else {
            presenter.prepareFailView("Check the calendar ID and password and try again.");
        }
    }
}
