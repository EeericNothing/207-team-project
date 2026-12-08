package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import app.RefreshEventDialogAfterAction;
import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import interface_adapter.event.EventViewModel;
import interface_adapter.event.ModifyEventController;
import interface_adapter.event.ModifyEventPresenter;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_event.ViewEventController;
import interface_adapter.view_event.ViewEventPresenter;
import interface_adapter.view_event.ViewEventViewModel;
import use_case.modify_event.ModifyEventInteractor;
import use_case.view_event.ViewEventInteractor;

/**
 * Tests the Edit button in the event dialog wired the way the app wires it: the real Modify Event
 * and Event View use cases over in-memory storage, with only the window itself replaced.
 */
class EditEventFromDialogTest {

    private static final int CALENDAR_ID = 10;
    private static final int EVENT_ID = 100;
    private static final int ALICE_ID = 1;
    private static final int BOB_ID = 2;
    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2026, 11, 23, 9, 0);

    private final CommonUserFactory userFactory = new CommonUserFactory();
    private InMemoryCalendarDataAccessObject store;
    private InMemoryUserDataAccessObject session;
    private ViewEventViewModel viewEventViewModel;
    private EventView view;
    private ViewEventController viewEventController;
    private List<String> calendarReloads;

    @BeforeEach
    void setUp() {
        store = new InMemoryCalendarDataAccessObject();
        session = new InMemoryUserDataAccessObject();
        store.saveUsername(ALICE_ID, "alice");
        store.saveUsername(BOB_ID, "Bob");
        store.saveCalendar(new SharedCalendar(CALENDAR_ID, "CSC207 team", "secret",
                Set.of(ALICE_ID, BOB_ID), List.of(EVENT_ID)));
        store.saveEvent(new Event(EVENT_ID, "Standup", "Daily sync",
                new TimeSlot(MONDAY_9AM, MONDAY_9AM.plusHours(1)), ALICE_ID));

        viewEventViewModel = new ViewEventViewModel();
        view = new EventView(viewEventViewModel);
        viewEventController = new ViewEventController(new ViewEventInteractor(store, session,
                new ViewEventPresenter(viewEventViewModel, new CalendarViewModel())));

        final EventViewModel eventViewModel = new EventViewModel();
        calendarReloads = new ArrayList<>();
        eventViewModel.addPropertyChangeListener(new RefreshEventDialogAfterAction(eventViewModel,
                viewEventViewModel, () -> { }, id -> viewEventController.execute(id, CALENDAR_ID),
                message -> calendarReloads.add(String.valueOf(message))));
        final ModifyEventController modifyEventController = new ModifyEventController(
                new ModifyEventInteractor(store, session, new ModifyEventPresenter(eventViewModel)));
        view.setEditAction(modifyEventController::execute);
    }

    @Test
    void theAuthorsEditIsStoredAndTheDialogShowsTheNewDetails() {
        logInAndOpen(ALICE_ID, "alice");
        view.setEditPrompt(form -> {
            form.setEventName("Planning");
            form.setDescription("Sprint planning");
            form.setStart(MONDAY_9AM.plusDays(1));
            form.setEnd(MONDAY_9AM.plusDays(1).plusHours(2));
            return true;
        });

        view.pressEdit();

        final Event stored = store.get(EVENT_ID);
        assertEquals("Planning", stored.getEventName());
        assertEquals("Sprint planning", stored.getEventDescription());
        assertEquals(MONDAY_9AM.plusDays(1), stored.getTime().getStart());
        assertEquals("Planning", view.getTitleText());
        assertEquals("Sprint planning", view.getDescriptionText());
        assertEquals("Tue Nov 24, 09:00", view.getStartText());
        assertEquals("Tue Nov 24, 11:00", view.getEndText());
        assertEquals(" ", view.getErrorText());
        assertEquals(List.of("null"), calendarReloads);
    }

    @Test
    void anEndBeforeTheStartIsShownInTheFormAndNothingIsStored() {
        logInAndOpen(ALICE_ID, "alice");
        final List<String> errorsShown = new ArrayList<>();
        final int[] round = {0};
        view.setEditPrompt(form -> {
            errorsShown.add(form.getErrorText());
            form.setEnd(MONDAY_9AM.minusHours(1));
            return round[0]++ == 0;
        });

        view.pressEdit();

        assertEquals(List.of(" ", "Invalid Time Selected"), errorsShown);
        assertEquals(MONDAY_9AM.plusHours(1), store.get(EVENT_ID).getTime().getEnd());
        assertEquals(" ", view.getErrorText());
        assertTrue(calendarReloads.isEmpty());
    }

    @Test
    void someoneWhoIsNotTheAuthorDoesNotSeeEdit() {
        logInAndOpen(BOB_ID, "Bob");

        assertFalse(view.isEditShown());
    }

    private void logInAndOpen(int userId, String username) {
        session.setCurrentUser(userFactory.createStored(userId, username, username + "@example.com", "pw"));
        viewEventController.execute(EVENT_ID, CALENDAR_ID);
    }
}