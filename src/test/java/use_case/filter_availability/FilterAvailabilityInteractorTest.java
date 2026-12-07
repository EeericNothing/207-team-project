package use_case.filter_availability;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import entity.SharedCalendar;
import entity.User;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import support.SchedulingFixture;
import use_case.availability.AvailabilityWeek;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class FilterAvailabilityInteractorTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 23);
    private final SchedulingFixture data = new SchedulingFixture();
    private final FilterAvailabilityViewModel model = new FilterAvailabilityViewModel();
    private final FilterAvailabilityInteractor interactor = new FilterAvailabilityInteractor(data, data,
            new FilterAvailabilityPresenter(model));

    @BeforeEach
    void setup() {
        final User first = new User(1, "one", "pw", "1@example.com", new ArrayList<>());
        data.putUser(first);
        data.putUser(new User(2, "two", "pw", "2@example.com", new ArrayList<>()));
        data.setCurrent(first);
        data.putCalendar(new SharedCalendar(7, "group", "pw", Set.of(1, 2), new ArrayList<>()));
        data.saveAvailability(1, List.of(AvailabilityWeek.slot(DAY, 0), AvailabilityWeek.slot(DAY, 0)));
        data.saveAvailability(2, List.of(AvailabilityWeek.slot(DAY, 0), AvailabilityWeek.slot(DAY, 1)));
    }
    @Test
    void allMembersAreShownInitiallyAndNoMemberCountsTwice() {
        run(null);
        assertEquals(2, model.getState().getCounts()[0]);
        assertEquals(1, model.getState().getCounts()[1]);
        assertEquals(0, model.getState().getCounts()[2]);
        assertEquals(Set.of(1, 2), model.getState().getSelectedIds());
    }
    @Test
    void selectingOneMemberChangesOnlyTheHeatMap() {
        run(Set.of(1));
        assertEquals(1, model.getState().getCounts()[0]);
        assertEquals(0, model.getState().getCounts()[1]);
        assertEquals(2, data.getAvailability(1).size());
    }
    @Test
    void emptySelectionMeansNobodyAndHasNoDivisionByZero() {
        run(Set.of());
        assertTrue(model.getState().getSelectedIds().isEmpty());
        for (int count : model.getState().getCounts()) {
            assertEquals(0, count);
        }
    }
    @Test
    void attendedEventsOverrideRecordedFreeTime() {
        data.setBusy(2, List.of(AvailabilityWeek.slot(DAY, 0)));
        run(Set.of(1, 2));
        assertEquals(1, model.getState().getCounts()[0]);
        assertEquals(1, model.getState().getCounts()[1]);
    }
    @Test
    void filtersCannotExposeNonmembers() {
        run(Set.of(3));
        assertFalse(model.getState().isValid());
        assertTrue(model.getState().getMessage().contains("Only members"));
    }
    @Test
    void rejectsUnauthenticatedAndNonmemberRequests() {
        data.setCurrent(null);
        run(null);
        assertTrue(model.getState().getMessage().contains("Log in"));
        data.setCurrent(new User(3, "outside", "pw", "3@example.com", new ArrayList<>()));
        run(null);
        assertTrue(model.getState().getMessage().contains("belong"));
    }
    @Test
    void missingCalendarOrReadFailureDoesNotShowPartialHeatmap() {
        interactor.execute(new FilterAvailabilityInputData(99, DAY, null));
        assertFalse(model.getState().isValid());
        run(null);
        assertTrue(model.getState().isValid());
        data.setFailRead(true);
        run(null);
        assertFalse(model.getState().isValid());
        assertTrue(model.getState().getMessage().contains("could not be loaded"));
    }
    private void run(Set<Integer> ids) {
        interactor.execute(new FilterAvailabilityInputData(7, DAY, ids));
    }
}
