package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.CommonUserFactory;
import entity.Event;
import entity.TimeSlot;
import entity.User;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.set_availability.SetAvailabilityPresenter;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarPresenter;
import interface_adapter.view_event.ViewEventPresenter;
import interface_adapter.view_event.ViewEventViewModel;
import interface_adapter.ViewManagerModel;
import use_case.DataAccessException;
import use_case.set_availability.SetAvailabilityInputData;
import use_case.set_availability.SetAvailabilityInteractor;
import use_case.filter_availability.FilterAvailabilityInputData;
import use_case.filter_availability.FilterAvailabilityInteractor;
import use_case.add_event.AddEventInputData;
import use_case.add_event.AddEventInteractor;
import use_case.add_event.AddEventOutputBoundary;
import use_case.add_event.AddEventOutputData;
import use_case.create_calendar.CreateCalendarInputData;
import use_case.create_calendar.CreateCalendarInteractor;
import use_case.create_calendar.CreateCalendarOutputBoundary;
import use_case.create_calendar.CreateCalendarOutputData;
import use_case.delete_event.DeleteEventInputData;
import use_case.delete_event.DeleteEventInteractor;
import use_case.delete_event.DeleteEventOutputBoundary;
import use_case.delete_event.DeleteEventOutputData;
import use_case.join_calendar.JoinCalendarInputData;
import use_case.join_calendar.JoinCalendarInteractor;
import use_case.join_calendar.JoinCalendarOutputBoundary;
import use_case.join_calendar.JoinCalendarOutputData;
import use_case.join_event.JoinEventInputData;
import use_case.join_event.JoinEventInteractor;
import use_case.join_event.JoinEventOutputBoundary;
import use_case.join_event.JoinEventOutputData;
import use_case.leave_calendar.LeaveCalendarInputData;
import use_case.leave_calendar.LeaveCalendarInteractor;
import use_case.leave_calendar.LeaveCalendarOutputBoundary;
import use_case.leave_event.LeaveEventInputData;
import use_case.leave_event.LeaveEventInteractor;
import use_case.leave_event.LeaveEventOutputBoundary;
import use_case.leave_event.LeaveEventOutputData;
import use_case.login.LoginInputData;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;
import use_case.logout.LogoutInputData;
import use_case.logout.LogoutInteractor;
import use_case.logout.LogoutOutputBoundary;
import use_case.logout.LogoutOutputData;
import use_case.modify_event.ModifyEventInputData;
import use_case.modify_event.ModifyEventInteractor;
import use_case.modify_event.ModifyEventOutputBoundary;
import use_case.modify_event.ModifyEventOutputData;
import use_case.notify_event.NotifyEventInteractor;
import use_case.signup.SignupInputData;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.signup.SignupOutputData;
import use_case.view_calendar.ViewCalendarInputData;
import use_case.view_calendar.ViewCalendarInteractor;
import use_case.view_calendar.ViewMyCalendarInteractor;
import use_case.view_event.ViewEventInputData;
import use_case.view_event.ViewEventInteractor;

/**
 * Black-box journeys through the real Java adapters, HTTP API, SQL functions and constraints.
 * Explicitly run only against the disposable localhost database started by CI.
 */
class ProjectJourneyIT {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDateTime START = MONDAY.atTime(10, 0);
    private SupabaseClient client;
    private SupabaseUserDataAccessObject users;
    private SupabaseCalendarDataAccessObject calendars;
    private Capture output;

    @BeforeEach
    void connect() {
        final String url = System.getProperty("overlap.integration.url");
        assertNotNull(url, "Set overlap.integration.url to the disposable local PostgREST server.");
        assertTrue(Set.of("localhost", "127.0.0.1").contains(URI.create(url).getHost()),
                "Integration journeys must never run against a hosted/live database.");
        client = new SupabaseClient(url, "disposable-test-key", "");
        users = new SupabaseUserDataAccessObject(client, new CommonUserFactory());
        calendars = new SupabaseCalendarDataAccessObject(client, ZoneOffset.UTC);
        output = new Capture();
    }

    @Test
    void allSixteenUseCasesComposeAcrossTwoAccounts() {
        final String suffix = UUID.randomUUID().toString();
        final SignupInteractor signup = new SignupInteractor(users, output, new CommonUserFactory(),
                new PlainTextPasswordHasher());
        signup.execute(new SignupInputData("alice-" + suffix, "alice-" + suffix + "@example.com", "pw", "pw"));
        output.ok();
        signup.execute(new SignupInputData("bob-" + suffix, "bob-" + suffix + "@example.com", "pw", "pw"));
        output.ok();
        final User alice = users.get("alice-" + suffix);
        final User bob = users.get("bob-" + suffix);
        final LoginInteractor login = new LoginInteractor(users, output, new PlainTextPasswordHasher());
        login.execute(new LoginInputData(alice.getUsername(), "pw"));
        output.ok();
        assertEquals(alice.getId(), users.getCurrentUser().getId());
        new CreateCalendarInteractor(users, calendars, new PlainTextPasswordHasher(), output)
                .execute(new CreateCalendarInputData("Team", "calendar-password"));
        output.ok();
        final int calendarId = ((CreateCalendarOutputData) output.last).getCalendarId();
        users.setCurrentUser(bob);
        new JoinCalendarInteractor(users, calendars, new PlainTextPasswordHasher(), output)
                .execute(new JoinCalendarInputData(Integer.toString(calendarId), "calendar-password"));
        output.ok();
        assertEquals(Set.of(alice.getId(), bob.getId()), calendars.getCalendar(calendarId).getMemberIds());

        final SupabaseAvailabilityDataAccessObject availability =
                new SupabaseAvailabilityDataAccessObject(client, calendars);
        final SetAvailabilityViewModel availabilityModel = new SetAvailabilityViewModel();
        final SetAvailabilityInteractor setAvailability = new SetAvailabilityInteractor(users, availability,
                new SetAvailabilityPresenter(availabilityModel));
        final boolean[] free = new boolean[336];
        Arrays.fill(free, 18, 26, true);
        for (User person : List.of(alice, bob)) {
            users.setCurrentUser(person);
            setAvailability.load(MONDAY);
            assertFalse(availabilityModel.getState().isError());
            setAvailability.save(new SetAvailabilityInputData(MONDAY, free, false));
            assertTrue(availabilityModel.getState().isSaved());
        }
        assertEquals(1, new SupabaseAvailabilityDataAccessObject(client, calendars)
                .getAvailability(alice.getId()).size());

        users.setCurrentUser(alice);
        new AddEventInteractor(calendars, users, output).execute(new AddEventInputData(
                calendarId, "Review", "Project review", START, START.plusHours(1)));
        output.ok();
        final int eventId = ((AddEventOutputData) output.last).getEventId();
        users.setCurrentUser(bob);
        new JoinEventInteractor(calendars, users, output).execute(new JoinEventInputData(eventId));
        output.ok();
        assertEquals(Set.of(alice.getId(), bob.getId()), calendars.get(eventId).getAttendeeIDs());

        final CalendarViewModel calendarModel = new CalendarViewModel();
        final ViewCalendarPresenter calendarPresenter =
                new ViewCalendarPresenter(calendarModel, new ViewManagerModel());
        new ViewCalendarInteractor(calendars, users, calendarPresenter).execute(new ViewCalendarInputData(calendarId));
        assertEquals(1, calendarModel.getState().getEvents().size());
        new ViewMyCalendarInteractor(calendars, users, calendarPresenter).execute();
        assertEquals(1, calendarModel.getState().getEvents().size());
        final ViewEventViewModel eventModel = new ViewEventViewModel();
        new ViewEventInteractor(calendars, users, new ViewEventPresenter(eventModel, calendarModel))
                .execute(new ViewEventInputData(eventId, 0));
        assertTrue(eventModel.getState().isOpen());
        assertTrue(eventModel.getState().isAttending());

        final FilterAvailabilityViewModel filterModel = new FilterAvailabilityViewModel();
        new FilterAvailabilityInteractor(users, availability, new FilterAvailabilityPresenter(filterModel))
                .execute(new FilterAvailabilityInputData(
                        calendarId, MONDAY, null, false));
        assertEquals(2, filterModel.getState().getFreeCounts()[18]);
        assertEquals(0, filterModel.getState().getFreeCounts()[20]);

        final List<String> mail = new ArrayList<>();
        final NotifyEventInteractor notifier = new NotifyEventInteractor(users,
                (to, subject, body) -> mail.add(to + "|" + subject), (change, attendee, reason) -> fail(reason),
                summary -> assertTrue(summary.getFailedAttendees().isEmpty()));
        users.setCurrentUser(alice);
        new ModifyEventInteractor(calendars, users, output, notifier).execute(
                new ModifyEventInputData(eventId, "Renamed", "Changed", START.plusHours(1), START.plusHours(2)));
        output.ok();
        assertEquals(List.of(bob.getEmail() + "|\"Renamed\" details have been changed"), mail);
        users.setCurrentUser(bob);
        new LeaveEventInteractor(calendars, users, output, notifier).execute(new LeaveEventInputData(eventId));
        output.ok();
        assertEquals(1, mail.size());
        new JoinEventInteractor(calendars, users, output).execute(new JoinEventInputData(eventId));
        output.ok();
        users.setCurrentUser(alice);
        new DeleteEventInteractor(calendars, users, output, notifier).execute(new DeleteEventInputData(eventId));
        output.ok();
        assertNull(calendars.get(eventId));
        assertTrue(mail.get(1).contains("has been cancelled"));

        final Event second = calendars.save(new Event(0, "Owner departure", "",
                new TimeSlot(START, START.plusHours(1)), alice.getId()), calendarId);
        calendars.addAttendee(second, bob.getId());
        new LeaveEventInteractor(calendars, users, output, notifier).execute(new LeaveEventInputData(second.getId()));
        output.ok();
        assertNull(calendars.get(second.getId()));
        final Event third = calendars.save(new Event(0, "Leaving calendar", "",
                new TimeSlot(START, START.plusHours(1)), alice.getId()), calendarId);
        calendars.addAttendee(third, bob.getId());
        new LeaveCalendarInteractor(users, calendars, output, notifier).execute(new LeaveCalendarInputData(calendarId));
        output.ok();
        assertNull(calendars.get(third.getId()));
        assertEquals(Set.of(bob.getId()), calendars.getCalendar(calendarId).getMemberIds());
        assertTrue(mail.get(mail.size() - 1).contains("Leaving calendar"));
        users.setCurrentUser(bob);
        new LeaveCalendarInteractor(users, calendars, output).execute(new LeaveCalendarInputData(calendarId));
        output.ok();
        assertNull(calendars.getCalendar(calendarId));
        new LogoutInteractor(users, output).execute(new LogoutInputData(bob.getUsername()));
        assertNull(users.getCurrentUser());
    }

    @Test
    void concurrentJoinsAndAStaleEditPreserveEachOthersChanges() throws Exception {
        final User author = account("author");
        final int calendarId = calendars.createWithFirstMember("Concurrent", "pw", author.getId());
        final Event event = calendars.save(new Event(0, "Original", "",
                new TimeSlot(START, START.plusHours(1)), author.getId()), calendarId);
        final Event stale = calendars.get(event.getId());
        final List<User> guests = List.of(account("guest1"), account("guest2"), account("guest3"));
        final var workers = Executors.newFixedThreadPool(3);
        final CyclicBarrier barrier = new CyclicBarrier(3);
        try {
            final List<Future<?>> requests = new ArrayList<>();
            for (User guest : guests) {
                calendars.joinIfCredentialsMatch(calendarId, "pw", guest.getId());
                requests.add(workers.submit(() -> {
                    try {
                        barrier.await();
                    }
                    catch (Exception exception) {
                        throw new AssertionError(exception);
                    }
                    calendars.addAttendee(stale, guest.getId());
                }));
            }
            for (Future<?> request : requests) {
                request.get();
            }
        }
        finally {
            workers.shutdownNow();
        }
        stale.modifyEvent("Renamed without losing attendees", "", stale.getTime());
        final Event saved = calendars.updateDetails(stale, author.getId());
        assertEquals(4, saved.getAttendeeIDs().size());
        final User outsider = account("outsider");
        assertThrows(DataAccessException.class, () -> calendars.addAttendee(stale, outsider.getId()));
        final Event cancelled = calendars.cancel(stale, author.getId());
        assertEquals(4, cancelled.getAttendeeIDs().size());
        assertNull(calendars.get(event.getId()));
    }

    @Test
    void failedAttendanceInsertRollsBackTheNewEventAndAvailabilityCannotChangePasswords() {
        final User author = account("rollback-author");
        final User rejected = users.save(new CommonUserFactory().create("reject-attendee", "reject@example.com", "pw"));
        final int calendarId = calendars.createWithFirstMember("Rollback", "pw", author.getId());
        calendars.joinIfCredentialsMatch(calendarId, "pw", rejected.getId());
        final Event event = new Event(0, "Must roll back", "", new TimeSlot(START, START.plusHours(1)), author.getId());
        event.replaceAttendees(Set.of(author.getId(), rejected.getId()));
        assertThrows(DataAccessException.class, () -> calendars.save(event, calendarId));
        assertTrue(calendars.getCalendar(calendarId).getEventIDs().isEmpty());
        assertTrue(calendars.getEventsForAttendee(author.getId()).isEmpty());
        assertThrows(DataAccessException.class, () -> client.updateWhereEqualsReturning(
                "users", "id", Integer.toString(author.getId()), new JSONObject().put("password", "changed")));
        assertEquals("pw", users.get(author.getUsername()).getPassword());
    }

    private User account(String prefix) {
        final String name = prefix + "-" + UUID.randomUUID();
        return users.save(new CommonUserFactory().create(name, name + "@example.com", "pw"));
    }

    private static final class Capture implements SignupOutputBoundary, LoginOutputBoundary, LogoutOutputBoundary,
            CreateCalendarOutputBoundary, JoinCalendarOutputBoundary, AddEventOutputBoundary, JoinEventOutputBoundary,
            LeaveEventOutputBoundary, DeleteEventOutputBoundary, ModifyEventOutputBoundary,
            LeaveCalendarOutputBoundary {
        private Object last;
        private String error;

        private void success(Object value) {
            last = value;
            error = null;
        }
        private void ok() {
            assertNull(error, error);
        }
        @Override
        public void prepareFailView(String value) {
            error = value;
        }
        @Override
        public void prepareSuccessView(SignupOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(LoginOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(LogoutOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(CreateCalendarOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(JoinCalendarOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(AddEventOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(JoinEventOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(LeaveEventOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(DeleteEventOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView(ModifyEventOutputData value) {
            success(value);
        }
        @Override
        public void prepareSuccessView() {
            success(null);
        }
        @Override
        public void switchToLoginView() {
            // No navigation is needed in the HTTP journey.
        }
        @Override
        public void switchToSignupView() {
            // No navigation is needed in the HTTP journey.
        }
    }
}
