package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.FileAvailabilityDataAccessObject;
import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import view.CalendarView;
import view.EditAvailabilityView;
import view.LoginView;
import view.components.AvailabilityGrid;
import view.week_grid.WeekWindow;

/** Verifies UC4 and UC15 compose with login, calendar refresh and logout in the production graph. */
class AppBuilderAvailabilityWiringTest {
    @TempDir
    private Path directory;

    @Test
    void savedEditorChangesRefreshTheFilterAndLogoutClearsTheDraft() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AppBuilder builder = new AppBuilder(new AppConfig(null, null));
            final InMemoryUserDataAccessObject users = field(builder, "currentUserDataAccess",
                    InMemoryUserDataAccessObject.class);
            final InMemoryCalendarDataAccessObject calendars = field(builder, "demoCalendarStore",
                    InMemoryCalendarDataAccessObject.class);
            final FileAvailabilityDataAccessObject availability = new FileAvailabilityDataAccessObject(
                    directory.resolve("availability.json"), users, users, calendars);
            setField(builder, "setAvailabilityDataAccess", availability);
            setField(builder, "filterAvailabilityDataAccess", availability);
            builder.addSignupView().addLoginView().addLoggedInView().addCalendarView()
                    .addSignupUseCase().addViewCalendarUseCase().addViewEventUseCase()
                    .addJoinLeaveEventUseCases().addDeleteEventUseCase().addModifyEventUseCase()
                    .addAddEventUseCase().addSetAvailabilityUseCase().addFilterAvailabilityUseCase()
                    .addLoginUseCase().addLogoutUseCase();

            final User author = users.save(new User(0, "availability-author", "pw",
                    "author@example.com", new ArrayList<>()));
            final User guest = users.save(new User(0, "availability-guest", "pw",
                    "guest@example.com", new ArrayList<>()));
            calendars.saveCalendar(new SharedCalendar(900, "Team", "pw",
                    Set.of(author.getId(), guest.getId()), List.of()));
            final LoginView login = field(builder, "loginView", LoginView.class);
            field(login, "loginController", LoginController.class).execute(author.getUsername(), "pw");
            field(builder, "viewCalendarController", ViewCalendarController.class).execute(900);
            final CalendarView calendar = field(builder, "calendarView", CalendarView.class);
            final LocalDate start = WeekWindow.containing(LocalDate.now()).getStart();
            field(calendar, "filterAvailabilityController", FilterAvailabilityController.class)
                    .execute(900, start, Set.of(author.getId()), false);
            final FilterAvailabilityViewModel filter = field(builder, "filterAvailabilityViewModel",
                    FilterAvailabilityViewModel.class);
            assertEquals(0, filter.getState().getFreeCounts()[18]);

            field(calendar, "editAvailabilityButton", JButton.class).doClick();
            final EditAvailabilityView editor = field(builder, "editAvailabilityView", EditAvailabilityView.class);
            final AvailabilityGrid grid = field(editor, "grid", AvailabilityGrid.class);
            final boolean[] selected = new boolean[336];
            selected[18] = true;
            grid.load(start, selected, new boolean[336]);
            field(editor, "save", JButton.class).doClick();
            assertEquals(List.of(new TimeSlot(start.atTime(9, 0), start.atTime(9, 30))),
                    availability.getAvailability(author.getId()));
            field(editor, "back", JButton.class).doClick();
            assertEquals(1, filter.getState().getFreeCounts()[18]);
            assertTrue(filter.getState().isActive());

            calendars.save(new Event(0, "Busy", "",
                    new TimeSlot(start.atTime(9, 0), start.atTime(9, 30)), author.getId()), 900);
            field(builder, "calendarViewModel", CalendarViewModel.class).firePropertyChanged();
            assertEquals(0, filter.getState().getFreeCounts()[18]);

            field(calendar, "logOutButton", JButton.class).doClick();
            assertNull(users.getCurrentUser());
            assertFalse(filter.getState().isActive());
            for (boolean cell : grid.copyDraft()) {
                assertFalse(cell);
            }
            assertEquals(1, availability.getAvailability(author.getId()).size());
        });
    }

    private static <T> T field(Object object, String name, Class<T> type) {
        try {
            final Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(object));
        }
        catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static void setField(Object object, String name, Object value) {
        try {
            final Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        }
        catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
