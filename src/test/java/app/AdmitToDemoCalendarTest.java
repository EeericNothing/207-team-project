package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import entity.User;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * Tests that a real account can see the sample calendar after logging in.
 *
 * <p>The sample calendar is seeded with three invented members. Nobody who actually signs
 * up is one of them, so without this step opening the calendar refuses every real user and
 * leaves them looking at a screen that promises a calendar which never arrives.</p>
 */
class AdmitToDemoCalendarTest {

    private static final int REAL_ACCOUNT_ID = 5;

    private InMemoryCalendarDataAccessObject calendarStore;
    private InMemoryUserDataAccessObject users;
    private boolean reachedNext;

    @BeforeEach
    void setUp() {
        calendarStore = DemoCalendarData.seed(LocalDate.now());
        users = new InMemoryUserDataAccessObject();
        reachedNext = false;
    }

    private LoginOutputBoundary admitting() {
        final LoginOutputBoundary next = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData response) {
                reachedNext = true;
            }

            @Override
            public void prepareFailView(String errorMessage) {
                reachedNext = true;
            }

            @Override
            public void switchToSignupView() {
                reachedNext = true;
            }
        };
        return new AdmitToDemoCalendar(next, calendarStore, users);
    }

    /**
     * Logs in a real account, with an identifier past the ones the sample data invented.
     *
     * <p>That is what the database gives out: the sample calendar's members are numbered
     * from one, and a real account that happened to be numbered the same would be let in
     * as one of them without this step ever running.</p>
     *
     * @param username who logs in
     * @return the account now logged in
     */
    private User logIn(String username) {
        final User stored = new CommonUserFactory().createStored(
                REAL_ACCOUNT_ID, username, username + "@example.com", "pw");
        users.setCurrentUser(stored);
        return stored;
    }

    @Test
    void someoneWhoLogsInBecomesAMemberOfTheSampleCalendar() {
        final User berk = logIn("berk");
        assertFalse(calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).hasMember(berk.getId()),
                "the sample calendar should not already know this account");

        admitting().prepareSuccessView(new LoginOutputData("berk"));

        assertTrue(calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).hasMember(berk.getId()),
                "logging in should let the user into the sample calendar");
        assertTrue(reachedNext, "opening the calendar should still be asked for");
    }

    @Test
    void theNewMemberIsListedByName() {
        final User berk = logIn("berk");

        admitting().prepareSuccessView(new LoginOutputData("berk"));

        assertEquals("berk", calendarStore.getUsernames(
                calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).getMemberIds()).get(berk.getId()));
    }

    @Test
    void loggingInTwiceAddsTheMemberOnce() {
        final User berk = logIn("berk");
        final int before = calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).getMemberIds().size();

        admitting().prepareSuccessView(new LoginOutputData("berk"));
        admitting().prepareSuccessView(new LoginOutputData("berk"));

        assertEquals(before + 1,
                calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).getMemberIds().size());
        assertTrue(calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).hasMember(berk.getId()));
    }

    @Test
    void aFailedLogInLetsNobodyIn() {
        final int before = calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).getMemberIds().size();

        admitting().prepareFailView("Incorrect username or password.");

        assertEquals(before,
                calendarStore.getCalendar(DemoCalendarData.CALENDAR_ID).getMemberIds().size());
        assertTrue(reachedNext, "the message still has to reach the screen");
    }
}
