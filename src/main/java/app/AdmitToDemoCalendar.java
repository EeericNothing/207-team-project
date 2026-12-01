package app;

import data_access.InMemoryCalendarDataAccessObject;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * Lets whoever has just logged in into the sample calendar, before anything tries to
 * open it.
 *
 * <p>Opening a calendar refuses anyone who is not a member of it, which is right. The
 * sample calendar is seeded with three invented members, though, so a real account is
 * never one of them and every log-in was refused. Until there are screens for creating
 * and joining a calendar, this stands in for them.</p>
 *
 * <p>It wraps the boundary that opens the calendar rather than changing it, so when
 * those screens arrive this class is deleted and the wiring loses one line.</p>
 */
class AdmitToDemoCalendar implements LoginOutputBoundary {

    private final LoginOutputBoundary next;
    private final InMemoryCalendarDataAccessObject calendarStore;
    private final CurrentUserDataAccessInterface currentUserDataAccess;

    /**
     * Creates the wrapper.
     *
     * @param next                  what to do once the user is a member
     * @param calendarStore         where the sample calendar lives
     * @param currentUserDataAccess who is logged in
     */
    AdmitToDemoCalendar(LoginOutputBoundary next, InMemoryCalendarDataAccessObject calendarStore,
                        CurrentUserDataAccessInterface currentUserDataAccess) {
        this.next = next;
        this.calendarStore = calendarStore;
        this.currentUserDataAccess = currentUserDataAccess;
    }

    @Override
    public void prepareSuccessView(LoginOutputData response) {
        final User user = currentUserDataAccess.getCurrentUser();
        if (user != null) {
            DemoCalendarData.admit(calendarStore, user);
        }
        next.prepareSuccessView(response);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        next.prepareFailView(errorMessage);
    }

    @Override
    public void switchToSignupView() {
        next.switchToSignupView();
    }
}
