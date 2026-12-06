package app;

import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * Takes a user to their own calendar screen as soon as they have logged in.
 *
 * <p>Like {@link OpenCalendarAfterLogin}, it wraps the log-in presenter without changing
 * it. It is used when accounts and calendars live in Supabase: there is no fixed calendar
 * to open, so the user lands on the personal view and picks one of their real calendars
 * from the sidebar.</p>
 */
class ShowPersonalCalendarAfterLogin implements LoginOutputBoundary {

    private final LoginOutputBoundary loginPresenter;
    private final Runnable showPersonalCalendar;

    /**
     * Creates the wrapper.
     *
     * @param loginPresenter       the presenter that handles the log-in outcome
     * @param showPersonalCalendar shows the calendar screen in its personal state
     */
    ShowPersonalCalendarAfterLogin(LoginOutputBoundary loginPresenter, Runnable showPersonalCalendar) {
        this.loginPresenter = loginPresenter;
        this.showPersonalCalendar = showPersonalCalendar;
    }

    @Override
    public void prepareSuccessView(LoginOutputData response) {
        loginPresenter.prepareSuccessView(response);
        showPersonalCalendar.run();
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
