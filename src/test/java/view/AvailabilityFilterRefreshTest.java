package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.DataAccessException;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.filter_availability.FilterAvailabilityInteractor;

/** Integration tests for stale heatmaps when schedules, events, or calendars change. */
class AvailabilityFilterRefreshTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void eventRefreshRecomputesOccupancyAndWeekNavigationKeepsTheSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Harness harness = new Harness();
            harness.controller.execute(5, MONDAY, Set.of(1), false);
            assertEquals(1, harness.filter.getState().getFreeCounts()[18]);
            harness.busy = true;
            harness.calendar.firePropertyChanged();
            assertEquals(0, harness.filter.getState().getFreeCounts()[18]);
            harness.view.showNextWeek();
            assertEquals(MONDAY.plusWeeks(1), harness.filter.getState().getWeekStart());
            assertEquals(Set.of(1), harness.filter.getState().getSelectedMemberIds());
            final CalendarState personal = new CalendarState();
            harness.calendar.setState(personal);
            harness.calendar.firePropertyChanged();
            assertFalse(harness.view.isHeatmapVisible());
            assertFalse(harness.filter.getState().isActive());
        });
    }

    @Test
    void explicitRefreshLoadsNewAvailabilityAndFailureClearsTheOverlay() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final Harness harness = new Harness();
            harness.controller.execute(5, MONDAY, Set.of(1), false);
            assertTrue(harness.view.isHeatmapVisible());
            harness.free = false;
            harness.view.refreshAvailabilityFilter();
            assertEquals(0, harness.filter.getState().getFreeCounts()[18]);
            harness.fail = true;
            harness.view.refreshAvailabilityFilter();
            assertFalse(harness.view.isHeatmapVisible());
            assertTrue(harness.view.getStatusText().contains("could not be loaded"));
        });
    }

    private static final class Harness implements FilterAvailabilityDataAccessInterface {
        private final CalendarViewModel calendar = new CalendarViewModel();
        private final FilterAvailabilityViewModel filter = new FilterAvailabilityViewModel();
        private final CalendarView view = new CalendarView(calendar,
                Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC));
        private final User user = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        private final FilterAvailabilityController controller = new FilterAvailabilityController(
                new FilterAvailabilityInteractor(() -> user, this, new FilterAvailabilityPresenter(filter)));
        private boolean busy;
        private boolean free = true;
        private boolean fail;

        private Harness() {
            view.setAvailabilityFilter(controller, filter);
            final CalendarState state = new CalendarState();
            state.setCalendarId(5);
            state.setCalendarName("Team");
            calendar.setState(state);
            calendar.firePropertyChanged();
        }

        @Override
        public SharedCalendar getCalendar(int id) {
            if (fail) {
                throw new DataAccessException("offline");
            }
            return new SharedCalendar(5, "Team", "pw", Set.of(1), List.of());
        }

        @Override
        public Map<Integer, String> getUsernames(Set<Integer> ids) {
            return Map.of(1, "alice");
        }

        @Override
        public List<TimeSlot> getAvailability(int id) {
            return free ? List.of(slot()) : List.of();
        }

        @Override
        public List<TimeSlot> getAttendingEventTimes(int id) {
            return busy ? List.of(slot()) : List.of();
        }

        private TimeSlot slot() {
            return new TimeSlot(MONDAY.atTime(9, 0), MONDAY.atTime(10, 0));
        }
    }
}
