package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_calendar.ViewCalendarController;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/**
 * Tests that logging in opens the calendar after the log-in presenter has done its own work,
 * and that nothing else about the presenter changes.
 */
class OpenCalendarAfterLoginTest {

    private static final int CALENDAR_ID = 7;

    private final List<String> events = new ArrayList<>();
    private OpenCalendarAfterLogin wrapper;

    @BeforeEach
    void setUp() {
        final LoginOutputBoundary presenter = new LoginOutputBoundary() {
            @Override
            public void prepareSuccessView(LoginOutputData response) {
                events.add("presenter success " + response.getUsername());
            }

            @Override
            public void prepareFailView(String errorMessage) {
                events.add("presenter fail " + errorMessage);
            }

            @Override
            public void switchToSignupView() {
                events.add("presenter signup");
            }
        };
        final ViewCalendarController controller = new ViewCalendarController(
                inputData -> events.add("open calendar " + inputData.getCalendarId()));
        wrapper = new OpenCalendarAfterLogin(presenter, controller, CALENDAR_ID);
    }

    @Test
    void aSuccessfulLoginShowsTheLoggedInStateThenOpensTheCalendar() {
        wrapper.prepareSuccessView(new LoginOutputData("alice"));

        assertEquals(List.of("presenter success alice", "open calendar 7"), events);
    }

    @Test
    void aFailedLoginDoesNotOpenTheCalendar() {
        wrapper.prepareFailView("Wrong password.");

        assertEquals(List.of("presenter fail Wrong password."), events);
    }

    @Test
    void goingToSignupDoesNotOpenTheCalendar() {
        wrapper.switchToSignupView();

        assertEquals(List.of("presenter signup"), events);
    }
}
