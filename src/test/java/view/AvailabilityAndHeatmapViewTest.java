package view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.set_availability.SetAvailabilityController;
import interface_adapter.set_availability.SetAvailabilityPresenter;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.filter_availability.FilterAvailabilityInteractor;
import use_case.set_availability.SetAvailabilityDataAccessInterface;
import use_case.set_availability.SetAvailabilityInteractor;

/** Swing tests for EditAvailabilityView (UC4) and CalendarView heatmap overlay (UC15). */
class AvailabilityAndHeatmapViewTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    @Test
    void editAvailabilityViewDiscardsAndSavesDraftsCleanly() {
        final User user = new User(1, "ishaan", "pw", "ishaan@example.com", new ArrayList<>());
        final List<TimeSlot> stored = new ArrayList<>();
        final SetAvailabilityDataAccessInterface dao = new SetAvailabilityDataAccessInterface() {
            @Override
            public List<TimeSlot> getAvailability(int userId) {
                return new ArrayList<>(stored);
            }

            @Override
            public void saveAvailability(int userId, List<TimeSlot> slots) {
                stored.clear();
                stored.addAll(slots);
            }

            @Override
            public List<TimeSlot> getAttendingEventTimes(int userId) {
                return List.of();
            }
        };

        final SetAvailabilityViewModel viewModel = new SetAvailabilityViewModel();
        final SetAvailabilityController controller = new SetAvailabilityController(
                new SetAvailabilityInteractor(() -> user, dao, new SetAvailabilityPresenter(viewModel)));
        final EditAvailabilityView view = new EditAvailabilityView(viewModel, controller);

        view.openPeriod(MONDAY);
        view.toggleSlotForTest(18);
        assertTrue(view.getDraftSlots()[18]);

        // Cancel discards draft without writing to storage.
        view.discardChanges();
        assertFalse(view.getDraftSlots()[18]);
        assertTrue(stored.isEmpty());

        // Toggling and saving writes to storage and confirms.
        view.toggleSlotForTest(18);
        view.pressSaveForTest();
        assertFalse(stored.isEmpty());
        assertTrue(view.getStatusText().contains("saved"));
    }

    @Test
    void calendarViewDisplaysAndClearsAvailabilityHeatmap() {
        final Clock clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
        final CalendarViewModel calendarViewModel = new CalendarViewModel();
        final CalendarView calendarView = new CalendarView(calendarViewModel, clock);

        final User alice = new User(1, "alice", "pw", "alice@example.com", new ArrayList<>());
        final SharedCalendar calendar = new SharedCalendar(5, "Team", "pw", Set.of(1), List.of());
        final FilterAvailabilityDataAccessInterface dao = new FilterAvailabilityDataAccessInterface() {
            @Override
            public SharedCalendar getCalendar(int calendarId) {
                return calendar;
            }

            @Override
            public Map<Integer, String> getUsernames(Set<Integer> userIds) {
                return Map.of(1, "alice");
            }

            @Override
            public List<TimeSlot> getAvailability(int userId) {
                return List.of(new TimeSlot(
                        LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 10, 0)));
            }

            @Override
            public List<TimeSlot> getAttendingEventTimes(int userId) {
                return List.of();
            }
        };

        final FilterAvailabilityViewModel filterViewModel = new FilterAvailabilityViewModel();
        final FilterAvailabilityController filterController = new FilterAvailabilityController(
                new FilterAvailabilityInteractor(() -> alice, dao, new FilterAvailabilityPresenter(filterViewModel)));
        calendarView.setAvailabilityFilter(filterController, filterViewModel);

        final CalendarState state = new CalendarState();
        state.setCalendarId(5);
        state.setCalendarName("Team");
        state.setMemberNames(List.of("alice"));
        calendarViewModel.setState(state);
        calendarViewModel.firePropertyChanged();

        assertFalse(calendarView.isHeatmapVisible());
        filterController.execute(5, MONDAY, Set.of(1), false);
        assertTrue(calendarView.isHeatmapVisible());

        filterViewModel.clear();
        assertFalse(calendarView.isHeatmapVisible());
    }
}
