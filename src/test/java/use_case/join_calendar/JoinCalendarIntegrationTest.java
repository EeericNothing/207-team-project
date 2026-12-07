package use_case.join_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.PlainTextPasswordHasher;
import entity.CommonUserFactory;
import entity.User;
import interface_adapter.ViewManagerModel;
import interface_adapter.join_calendar.JoinCalendarController;
import interface_adapter.join_calendar.JoinCalendarPresenter;
import interface_adapter.join_calendar.JoinCalendarViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import interface_adapter.view_calendar.ViewCalendarPresenter;
import use_case.view_calendar.ViewCalendarInteractor;

/** Verifies that joining updates membership and opens the calendar through the view use case. */
class JoinCalendarIntegrationTest {
    private static final int CREATOR_ID = 1;
    private static final int GUEST_ID = 2;
    private static final String CALENDAR_NAME = "Study group";
    private static final String PASSWORD = "study-group-password";

    private final InMemoryCalendarDataAccessObject calendars = new InMemoryCalendarDataAccessObject();
    private final PlainTextPasswordHasher passwordHasher = new PlainTextPasswordHasher();
    private final CalendarViewModel calendarViewModel = new CalendarViewModel();
    private final JoinCalendarViewModel joinViewModel = new JoinCalendarViewModel();
    private JoinCalendarController joinController;
    private int calendarId;

    @BeforeEach
    void setUp() {
        calendarId = calendars.createWithFirstMember(CALENDAR_NAME, passwordHasher.hash(PASSWORD), CREATOR_ID);
        final User guest = new CommonUserFactory().createStored(GUEST_ID, "guest", "guest@example.com", "account-pass");
        final ViewCalendarPresenter viewPresenter = new ViewCalendarPresenter(calendarViewModel, new ViewManagerModel());
        final ViewCalendarController viewController =
                new ViewCalendarController(new ViewCalendarInteractor(calendars, () -> guest, viewPresenter));
        final JoinCalendarPresenter presenter = new JoinCalendarPresenter(viewController, joinViewModel);
        joinController = new JoinCalendarController(
                new JoinCalendarInteractor(() -> guest, calendars, passwordHasher, presenter));
    }

    @Test
    void validCredentialsAddTheGuestAndOpenTheCalendar() {
        joinController.execute(Integer.toString(calendarId), PASSWORD);

        assertNull(joinViewModel.getState().getErrorMessage());
        assertEquals(calendarId, calendarViewModel.getState().getCalendarId());
        assertEquals(Map.of(calendarId, CALENDAR_NAME), calendars.getCalendarsForMember(GUEST_ID));
        assertEquals(Set.of(CREATOR_ID, GUEST_ID), calendars.findById(calendarId).orElseThrow().getMemberIds());
    }

    @Test
    void wrongPasswordLeavesMembershipUnchangedAndAllowsRetry() {
        final int initialCalendarId = calendarViewModel.getState().getCalendarId();
        joinController.execute(Integer.toString(calendarId), "wrong-password");

        assertNotNull(joinViewModel.getState().getErrorMessage());
        assertEquals(initialCalendarId, calendarViewModel.getState().getCalendarId());
        assertEquals(Set.of(CREATOR_ID), calendars.findById(calendarId).orElseThrow().getMemberIds());

        joinController.execute(Integer.toString(calendarId), PASSWORD);

        assertNull(joinViewModel.getState().getErrorMessage());
        assertEquals(calendarId, calendarViewModel.getState().getCalendarId());
        assertEquals(Set.of(CREATOR_ID, GUEST_ID), calendars.findById(calendarId).orElseThrow().getMemberIds());
    }

    @Test
    void joiningAgainReopensTheCalendarWithoutDuplicatingMembership() {
        joinController.execute(Integer.toString(calendarId), PASSWORD);
        calendarViewModel.setState(new CalendarState());

        joinController.execute(Integer.toString(calendarId), PASSWORD);

        assertNull(joinViewModel.getState().getErrorMessage());
        assertEquals(calendarId, calendarViewModel.getState().getCalendarId());
        assertEquals(Set.of(CREATOR_ID, GUEST_ID), calendars.findById(calendarId).orElseThrow().getMemberIds());
    }
}
