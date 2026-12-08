package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import interface_adapter.view_event.ViewEventViewModel;
import view.EventDialog;
import view.EventEditAction;

/** Exercises the production event callbacks without any outbound email dependency. */
class AppBuilderEventWiringTest {
    @Test
    void productionEventActionsPersistEditsAndApplyAuthorAndGuestDepartures() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AppBuilder builder = new AppBuilder(new AppConfig(null, null));
            final InMemoryUserDataAccessObject users = field(builder, "currentUserDataAccess",
                    InMemoryUserDataAccessObject.class);
            final InMemoryCalendarDataAccessObject calendars = field(builder, "demoCalendarStore",
                    InMemoryCalendarDataAccessObject.class);
            final User author = users.save(user("author"));
            final User guest = users.save(user("guest"));
            users.setCurrentUser(author);
            calendars.saveCalendar(new SharedCalendar(900, "Team", "pw",
                    Set.of(author.getId(), guest.getId()), List.of()));
            // Replace only the modal window with a recording boundary. These are the exact
            // action callbacks AppBuilder gives the real EventDialog.
            final Actions dialog = new Actions();
            setField(builder, "eventDialog", dialog);
            builder.addJoinLeaveEventUseCases().addDeleteEventUseCase().addModifyEventUseCase();
            final Event first = save(calendars, author, guest, "Before");
            dialog.edit.save(first.getId(), "After", "", first.getTime().getStart(), first.getTime().getEnd());
            assertEquals("After", calendars.get(first.getId()).getEventName());

            dialog.leave.accept(first.getId());
            assertNull(calendars.get(first.getId()));

            final Event second = save(calendars, author, guest, "Delete");
            dialog.delete.accept(second.getId());
            assertNull(calendars.get(second.getId()));

            final Event third = save(calendars, author, guest, "Stay");
            users.setCurrentUser(guest);
            dialog.leave.accept(third.getId());
            assertEquals(Set.of(author.getId()), calendars.get(third.getId()).getAttendeeIDs());
        });
    }

    private static Event save(InMemoryCalendarDataAccessObject calendars, User author, User guest, String name) {
        final LocalDateTime start = LocalDateTime.of(2026, 12, 7, 9, 0);
        final Event event = calendars.save(new Event(0, name, "", new TimeSlot(start, start.plusHours(1)),
                author.getId()), 900);
        event.joinEvent(guest);
        calendars.update(event);
        return event;
    }

    private static User user(String name) {
        return new User(0, name, "pw", name + "@example.com", new ArrayList<>());
    }

    private static <T> T field(Object object, String name, Class<T> type) {
        try {
            final Field field = AppBuilder.class.getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(object));
        }
        catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static void setField(Object object, String name, Object value) {
        try {
            final Field field = AppBuilder.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        }
        catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static final class Actions extends EventDialog {
        private IntConsumer leave;
        private IntConsumer delete;
        private EventEditAction edit;

        private Actions() {
            super(null, new ViewEventViewModel());
        }

        @Override
        public void setJoinAction(IntConsumer action) {
            // Join is exercised by the complete database journey.
        }

        @Override
        public void setLeaveAction(IntConsumer action) {
            leave = action;
        }

        @Override
        public void setDeleteAction(IntConsumer action) {
            delete = action;
        }

        @Override
        public void setEditAction(EventEditAction action) {
            edit = action;
        }
    }
}
