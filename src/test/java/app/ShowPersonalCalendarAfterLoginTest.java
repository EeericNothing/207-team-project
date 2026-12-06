package app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

/** Tests that logging in shows the personal calendar after the log-in presenter, and only then. */
class ShowPersonalCalendarAfterLoginTest {

    private final List<String> events = new ArrayList<>();
    private ShowPersonalCalendarAfterLogin wrapper;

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
        wrapper = new ShowPersonalCalendarAfterLogin(presenter, () -> events.add("show personal"));
    }

    @Test
    void aSuccessfulLoginShowsThePersonalCalendarAfterThePresenter() {
        wrapper.prepareSuccessView(new LoginOutputData("alice"));

        assertEquals(List.of("presenter success alice", "show personal"), events);
    }

    @Test
    void aFailedLoginDoesNotShowTheCalendar() {
        wrapper.prepareFailView("Wrong password.");

        assertEquals(List.of("presenter fail Wrong password."), events);
    }

    @Test
    void switchingToSignupIsPassedThrough() {
        wrapper.switchToSignupView();

        assertEquals(List.of("presenter signup"), events);
    }
}
