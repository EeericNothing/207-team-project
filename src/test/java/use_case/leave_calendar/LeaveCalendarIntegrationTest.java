package use_case.leave_calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import interface_adapter.leave_calendar.LeaveCalendarController;
import interface_adapter.leave_calendar.LeaveCalendarPresenter;
import interface_adapter.view_calendar.CalendarViewModel;

class LeaveCalendarIntegrationTest {
    private static final int OWNER_ID = 1;
    private static final int GUEST_ID = 2;
    private static final String CALENDAR_NAME = "Study group";
    private static final String PASSWORD = "calendar-password";

    private final InMemoryCalendarDataAccessObject calendars = new InMemoryCalendarDataAccessObject();
    private final CalendarViewModel viewModel = new CalendarViewModel();
    private int calendarId;

    @BeforeEach
    void setUp() {
        calendarId = calendars.createWithFirstMember(CALENDAR_NAME, PASSWORD, OWNER_ID);
        viewModel.getState().setCalendarId(calendarId);
        viewModel.getState().setCalendarName(CALENDAR_NAME);
    }

    @Test
    void leavingRemovesMembershipAndAttendanceAndDeletesAuthoredEvents() {
        final User guest = storedUser(GUEST_ID, "guest");
        assertTrue(calendars.joinIfCredentialsMatch(calendarId, PASSWORD, GUEST_ID));
        final Event ownerEvent = saveEvent(OWNER_ID);
        ownerEvent.joinEvent(guest);
        final Event guestEvent = saveEvent(GUEST_ID);

        controllerFor(guest).execute(calendarId);

        assertFalse(calendars.getCalendarsForMember(GUEST_ID).containsKey(calendarId));
        assertEquals(Set.of(OWNER_ID), calendars.getCalendar(calendarId).getMemberIds());
        assertEquals(List.of(ownerEvent.getId()), calendars.getCalendar(calendarId).getEventIDs());
        assertEquals(List.of(ownerEvent), calendars.getEvents(List.of(ownerEvent.getId(), guestEvent.getId())));
        assertEquals(Set.of(OWNER_ID), ownerEvent.getAttendeeIDs());
        assertTrue(viewModel.getState().getCalendarName().isEmpty());
        assertNull(viewModel.getState().getErrorMessage());
    }

    @Test
    void lastMemberLeavingDeletesTheCalendarAndItsEventsAndAllowsRetry() {
        final Event event = saveEvent(OWNER_ID);
        final LeaveCalendarController controller = controllerFor(storedUser(OWNER_ID, "owner"));

        controller.execute(calendarId);

        assertNull(calendars.getCalendar(calendarId));
        assertTrue(calendars.getEvents(List.of(event.getId())).isEmpty());

        controller.execute(calendarId);

        assertNull(calendars.getCalendar(calendarId));
        assertNull(viewModel.getState().getErrorMessage());
    }

    private LeaveCalendarController controllerFor(User user) {
        return new LeaveCalendarController(new LeaveCalendarInteractor(
                () -> user, calendars, new LeaveCalendarPresenter(viewModel)));
    }

    private Event saveEvent(int authorId) {
        final LocalDateTime start = LocalDateTime.of(2026, 12, 7, 12, 0);
        final TimeSlot time = new TimeSlot(start, start.plusHours(1));
        return calendars.save(new Event(Event.UNSAVED_ID, "Study session", "", time, authorId), calendarId);
    }

    private static User storedUser(int id, String username) {
        return new CommonUserFactory().createStored(id, username, username + "@example.com", "account-password");
    }
}
