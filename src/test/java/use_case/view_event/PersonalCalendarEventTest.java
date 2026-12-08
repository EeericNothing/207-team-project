package use_case.view_event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_event.ViewEventPresenter;
import interface_adapter.view_event.ViewEventViewModel;

/** Personal event summaries use calendar ID zero, which is not a stored shared calendar. */
class PersonalCalendarEventTest {
    @Test
    void anAttendeeCanOpenAnEventFromMyCalendar() {
        final Harness harness = new Harness();
        harness.event.joinEvent(harness.viewer);
        harness.open();
        assertTrue(harness.eventModel.getState().isOpen());
        assertEquals("Review", harness.eventModel.getState().getName());
        assertTrue(harness.eventModel.getState().isAttending());
    }

    @Test
    void aNonAttendeeCannotUseThePersonalViewToOpenAnArbitraryEvent() {
        final Harness harness = new Harness();
        harness.open();
        assertFalse(harness.eventModel.getState().isOpen());
        assertTrue(harness.calendarModel.getState().isRefreshRequested());
    }

    @Test
    void anEventRemovedSinceThePersonalCalendarLoadedRequestsARefresh() {
        final Harness harness = new Harness();
        harness.store.delete(harness.event.getId());
        harness.open();
        assertFalse(harness.eventModel.getState().isOpen());
        assertTrue(harness.calendarModel.getState().isRefreshRequested());
    }

    private static final class Harness {
        private final User viewer = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        private final InMemoryCalendarDataAccessObject store = new InMemoryCalendarDataAccessObject();
        private final CalendarViewModel calendarModel = new CalendarViewModel();
        private final ViewEventViewModel eventModel = new ViewEventViewModel();
        private final Event event;

        private Harness() {
            store.saveCalendar(new SharedCalendar(55, "Team", "pw", Set.of(1, 2), List.of()));
            store.saveUsername(1, "alice");
            store.saveUsername(2, "bob");
            final LocalDateTime start = LocalDateTime.of(2026, 12, 7, 10, 0);
            event = store.save(new Event(0, "Review", "", new TimeSlot(start, start.plusHours(1)), 2), 55);
        }

        private void open() {
            new ViewEventInteractor(store, () -> viewer, new ViewEventPresenter(eventModel, calendarModel))
                    .execute(new ViewEventInputData(event.getId(), 0));
        }
    }
}
