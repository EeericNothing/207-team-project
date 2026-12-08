package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import interface_adapter.ViewManagerModel;
import interface_adapter.view_calendar.CalendarEventItem;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import interface_adapter.view_calendar.ViewCalendarPresenter;
import use_case.view_calendar.ViewCalendarInteractor;

/**
 * Runs the sample data through the real use case, presenter and view model, so the demo
 * calendar is known to show what it is meant to show.
 */
class DemoCalendarDataTest {

    private static final LocalDate A_WEDNESDAY = LocalDate.of(2026, 11, 25);

    private final CalendarViewModel calendarViewModel = new CalendarViewModel();
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final InMemoryUserDataAccessObject session = new InMemoryUserDataAccessObject();

    private ViewCalendarController controllerOver(InMemoryCalendarDataAccessObject store) {
        final ViewCalendarPresenter presenter = new ViewCalendarPresenter(calendarViewModel, viewManagerModel);
        return new ViewCalendarController(new ViewCalendarInteractor(store, session, presenter));
    }

    @Test
    void aMemberOpensTheSampleCalendar() {
        session.setCurrentUser(new CommonUserFactory().createStored(
                DemoCalendarData.BOB_ID, "bob", "bob@example.com", "pw"));

        controllerOver(DemoCalendarData.seed(A_WEDNESDAY)).execute(DemoCalendarData.CALENDAR_ID);

        final CalendarState state = calendarViewModel.getState();
        assertEquals(DemoCalendarData.CALENDAR_NAME, state.getCalendarName());
        assertEquals(List.of("alice", "bob", "carol"), state.getMemberNames());
        assertEquals("calendar", viewManagerModel.getState());
    }

    @Test
    void theEventsAreOnTheWeekOfTheGivenDayAndInOrder() {
        session.setCurrentUser(new CommonUserFactory().createStored(
                DemoCalendarData.ALICE_ID, "alice", "alice@example.com", "pw"));

        controllerOver(DemoCalendarData.seed(A_WEDNESDAY)).execute(DemoCalendarData.CALENDAR_ID);

        final List<String> names = new ArrayList<>();
        for (CalendarEventItem item : calendarViewModel.getState().getEvents()) {
            names.add(item.getName());
        }
        assertEquals(List.of("Standup", "Design review", "Late deploy", "Team lunch"), names);
        assertEquals("Mon Nov 23, 09:00 - 09:30", calendarViewModel.getState().getEvents().get(0).getTimeLabel());
    }

    @Test
    void oneSampleEventRunsAcrossMidnight() {
        session.setCurrentUser(new CommonUserFactory().createStored(
                DemoCalendarData.CAROL_ID, "carol", "carol@example.com", "pw"));

        controllerOver(DemoCalendarData.seed(A_WEDNESDAY)).execute(DemoCalendarData.CALENDAR_ID);

        final CalendarEventItem lateDeploy = calendarViewModel.getState().getEvents().get(2);
        assertEquals("Wed Nov 25, 23:00 - Thu Nov 26, 01:00", lateDeploy.getTimeLabel());
    }

    @Test
    void aFourthAccountIsNotAMemberAndSeesAnErrorInstead() {
        session.setCurrentUser(new CommonUserFactory().createStored(4, "dave", "dave@example.com", "pw"));

        controllerOver(DemoCalendarData.seed(A_WEDNESDAY)).execute(DemoCalendarData.CALENDAR_ID);

        assertNotNull(calendarViewModel.getState().getErrorMessage());
        assertEquals(null, viewManagerModel.getState());
    }
}
