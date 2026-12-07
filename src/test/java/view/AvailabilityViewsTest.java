package view;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import entity.SharedCalendar;
import entity.User;
import interface_adapter.availability.AvailabilityController;
import interface_adapter.availability.AvailabilityPresenter;
import interface_adapter.availability.AvailabilityViewModel;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import support.SchedulingFixture;
import use_case.availability.AvailabilityInteractor;
import use_case.availability.AvailabilityWeek;
import use_case.filter_availability.FilterAvailabilityInteractor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityViewsTest {
    private static final LocalDate DAY = LocalDate.of(2026, 11, 23);

    @Test
    void clickSaveFailureAndCancelKeepDraftSeparateFromStoredState() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final SchedulingFixture data = fixture();
            final AvailabilityViewModel model = new AvailabilityViewModel();
            final AvailabilityPresenter presenter = new AvailabilityPresenter(model);
            final AvailabilityController controller = new AvailabilityController(
                    new AvailabilityInteractor(data, data, presenter), presenter);
            final AvailabilityView view = new AvailabilityView(model, controller);
            controller.load(DAY.toString());
            final AvailabilityGrid grid = find(view, AvailabilityGrid.class);
            grid.setSize(800, 1152);
            clickSlot(grid, 0);
            assertTrue(grid.getSelectedSlots()[0]);
            assertTrue(data.getAvailability(1).isEmpty());
            data.setFailSave(true);
            button(view, "Save").doClick();
            assertTrue(grid.getSelectedSlots()[0]);
            assertTrue(data.getAvailability(1).isEmpty());
            button(view, "Cancel changes").doClick();
            assertFalse(grid.getSelectedSlots()[0]);
            data.setFailSave(false);
            clickSlot(grid, 0);
            button(view, "Save").doClick();
            assertEquals(List.of(AvailabilityWeek.slot(DAY, 0)), data.getAvailability(1));
            view.reset();
            assertFalse(grid.getSelectedSlots()[0]);
            assertFalse(button(view, "Save").isEnabled());
        });
    }
    @Test
    void draggingAlreadySelectedSlotsStaysFreeAndClampsAtWeekBoundary() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final SchedulingFixture data = fixture();
            final AvailabilityViewModel model = new AvailabilityViewModel();
            final AvailabilityPresenter presenter = new AvailabilityPresenter(model);
            final AvailabilityController controller = new AvailabilityController(
                    new AvailabilityInteractor(data, data, presenter), presenter);
            final AvailabilityView view = new AvailabilityView(model, controller);
            controller.load(DAY.toString());
            final AvailabilityGrid grid = find(view, AvailabilityGrid.class);
            grid.setSize(800, 1152);
            grid.setSelectedSlot(0, true);
            press(grid, 0);
            drag(grid, 110, 60);
            release(grid, 110, 60);
            assertTrue(grid.getSelectedSlots()[0]);
            assertTrue(grid.getSelectedSlots()[1]);
            assertTrue(grid.getSelectedSlots()[2]);
            press(grid, 335);
            drag(grid, 5000, 5000);
            release(grid, 5000, 5000);
            assertTrue(grid.getSelectedSlots()[335]);
            assertEquals(AvailabilityWeek.SLOT_COUNT, grid.getSelectedSlots().length);
        });
    }
    @Test
    void invalidDateDoesNotEnableSaveAndFilteringIsReadOnlyAndClearedOnReset() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final SchedulingFixture data = fixture();
            data.saveAvailability(1, List.of(AvailabilityWeek.slot(DAY, 0)));
            final FilterAvailabilityViewModel model = new FilterAvailabilityViewModel();
            final FilterAvailabilityPresenter presenter = new FilterAvailabilityPresenter(model);
            final FilterAvailabilityController controller = new FilterAvailabilityController(
                    new FilterAvailabilityInteractor(data, data, presenter), presenter);
            final FilterAvailabilityView view = new FilterAvailabilityView(model, controller);
            controller.execute("7", DAY.toString(), null);
            final AvailabilityGrid grid = find(view, AvailabilityGrid.class);
            assertEquals("1/1", grid.getValueAt(0, 1));
            assertFalse(grid.isCellEditable(0, 1));
            controller.execute("7", "bad date", Set.of(1));
            assertFalse(model.getState().isValid());
            assertEquals("0/0", grid.getValueAt(0, 1));
            view.reset();
            assertFalse(button(view, "People").isEnabled());
            assertEquals("", find(view, JTextField.class).getText());
            assertEquals(1, data.getAvailability(1).size());
        });
    }
    private static SchedulingFixture fixture() {
        final SchedulingFixture data = new SchedulingFixture();
        final User user = new User(1, "one", "pw", "one@example.com", new ArrayList<>());
        data.putUser(user);
        data.setCurrent(user);
        data.putCalendar(new SharedCalendar(7, "group", "pw", Set.of(1), new ArrayList<>()));
        return data;
    }
    private static void clickSlot(AvailabilityGrid grid, int slot) {
        press(grid, slot);
        final java.awt.Rectangle cell = grid.getCellRect(slot % 48, slot / 48 + 1, true);
        release(grid, cell.x + 5, cell.y + 5);
    }
    private static void press(AvailabilityGrid grid, int slot) {
        final java.awt.Rectangle cell = grid.getCellRect(slot % 48, slot / 48 + 1, true);
        final MouseEvent event = mouse(grid, MouseEvent.MOUSE_PRESSED, cell.x + 5, cell.y + 5);
        for (MouseListener listener : grid.getMouseListeners()) {
            if (listener.getClass().getEnclosingClass() == AvailabilityView.class) {
                listener.mousePressed(event);
            }
        }
    }
    private static void drag(AvailabilityGrid grid, int x, int y) {
        for (MouseMotionListener listener : grid.getMouseMotionListeners()) {
            if (listener.getClass().getEnclosingClass() == AvailabilityView.class) {
                listener.mouseDragged(mouse(grid, MouseEvent.MOUSE_DRAGGED, x, y));
            }
        }
    }
    private static void release(AvailabilityGrid grid, int x, int y) {
        for (MouseListener listener : grid.getMouseListeners()) {
            if (listener.getClass().getEnclosingClass() == AvailabilityView.class) {
                listener.mouseReleased(mouse(grid, MouseEvent.MOUSE_RELEASED, x, y));
            }
        }
    }
    private static MouseEvent mouse(AvailabilityGrid grid, int type, int x, int y) {
        return new MouseEvent(grid, type, System.currentTimeMillis(), 0, x, y, 1, false, MouseEvent.BUTTON1);
    }
    private static JButton button(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton && ((JButton) component).getText().equals(text)) {
                return (JButton) component;
            }
            if (component instanceof Container) {
                final JButton result = button((Container) component, text);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }
    private static <T> T find(Container parent, Class<T> type) {
        for (Component component : parent.getComponents()) {
            if (type.isInstance(component)) {
                return type.cast(component);
            }
            if (component instanceof Container) {
                final T result = find((Container) component, type);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }
}
