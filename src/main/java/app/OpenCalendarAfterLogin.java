package app;

import interface_adapter.view_calendar.ViewCalendarController;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * Takes a user to the calendar as soon as they have logged in.
 *
 * <p>This wraps the log-in presenter without changing it. The presenter does everything it
 * did before, including remembering who logged in and showing the logged-in screen, and
 * then this class asks for the calendar to be opened, which moves to the calendar screen.
 * If the calendar cannot be opened, the user stays on the logged-in screen, from where
 * they can still log out.</p>
 */
class OpenCalendarAfterLogin implements LoginOutputBoundary {

    private final LoginOutputBoundary loginPresenter;
    private final ViewCalendarController viewCalendarController;
    private final int calendarId;

    /**
     * Creates the wrapper.
     *
     * @param loginPresenter         the presenter that handles the log-in outcome
     * @param viewCalendarController opens a calendar
     * @param calendarId             the calendar to open after a successful log-in
     */
    OpenCalendarAfterLogin(LoginOutputBoundary loginPresenter, ViewCalendarController viewCalendarController,
                           int calendarId) {
        this.loginPresenter = loginPresenter;
        this.viewCalendarController = viewCalendarController;
        this.calendarId = calendarId;
    }

    @Override
    public void prepareSuccessView(LoginOutputData response) {
        loginPresenter.prepareSuccessView(response);
        viewCalendarController.execute(calendarId);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        loginPresenter.prepareFailView(errorMessage);
    }

    @Override
    public void switchToSignupView() {
        loginPresenter.switchToSignupView();
    }
}
