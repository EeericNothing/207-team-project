package view.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.Arrays;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/** Drives real mouse gestures on Swing's event thread, including out-of-bounds drags. */
class AvailabilityGridTest {
    @Test
    void draggingAcrossDaysPaintsARectangleAndCanEraseIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AvailabilityGrid grid = grid(new boolean[336]);
            gesture(grid, point(grid, 18, 1), point(grid, 19, 2), MouseEvent.BUTTON1);
            final boolean[] draft = grid.copyDraft();
            assertEquals(4, count(draft));
            assertTrue(draft[18]);
            assertTrue(draft[19]);
            assertTrue(draft[48 + 18]);
            assertFalse(draft[47]);
            gesture(grid, point(grid, 18, 1), point(grid, 19, 2), MouseEvent.BUTTON3);
            assertEquals(0, count(grid.copyDraft()));
        });
    }

    @Test
    void dragClampsToThePeriodAndReselectingNeverTogglesPreviouslyFreeCells() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AvailabilityGrid grid = grid(new boolean[336]);
            gesture(grid, point(grid, 47, 7), new Point(5000, 5000), MouseEvent.BUTTON1);
            assertEquals(1, count(grid.copyDraft()));
            assertTrue(grid.copyDraft()[335]);
            gesture(grid, point(grid, 46, 7), point(grid, 47, 7), MouseEvent.BUTTON1);
            assertEquals(2, count(grid.copyDraft()));
            gesture(grid, point(grid, 0, 1), new Point(-100, -100), MouseEvent.BUTTON1);
            assertTrue(grid.copyDraft()[0]);
        });
    }

    @Test
    void rejectedEventConflictRestoresTheEntireGestureAndKeepRetainsIt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final boolean[] busy = new boolean[336];
            busy[19] = true;
            final AvailabilityGrid grid = grid(busy);
            grid.setConflictConfirmation(markingFree -> false);
            gesture(grid, point(grid, 18, 1), point(grid, 20, 1), MouseEvent.BUTTON1);
            assertEquals(0, count(grid.copyDraft()));
            grid.setConflictConfirmation(markingFree -> markingFree);
            gesture(grid, point(grid, 18, 1), point(grid, 20, 1), MouseEvent.BUTTON1);
            assertEquals(3, count(grid.copyDraft()));
        });
    }

    @Test
    void disabledGridAndTimeGutterCannotChangeTheDraft() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AvailabilityGrid grid = grid(new boolean[336]);
            gesture(grid, point(grid, 18, 0), point(grid, 20, 1), MouseEvent.BUTTON1);
            assertEquals(0, count(grid.copyDraft()));
            grid.setEnabled(false);
            gesture(grid, point(grid, 18, 1), point(grid, 20, 1), MouseEvent.BUTTON1);
            assertEquals(0, count(grid.copyDraft()));
        });
    }

    @Test
    void loadingAndReadingDraftsUseDefensiveCopies() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            final AvailabilityGrid grid = grid(new boolean[336]);
            final boolean[] saved = new boolean[336];
            grid.load(LocalDate.of(2026, 12, 7), saved, saved);
            Arrays.fill(saved, true);
            assertEquals(0, count(grid.copyDraft()));
            final boolean[] returned = grid.copyDraft();
            returned[18] = true;
            assertFalse(grid.copyDraft()[18]);
        });
    }

    private static AvailabilityGrid grid(boolean[] occupied) {
        final AvailabilityGrid grid = new AvailabilityGrid();
        // The look-and-feel selection handler queries the native shortcut mask, which
        // is unavailable headlessly. Selection is disabled in this draft grid; retain
        // the component's gesture handlers while omitting native selection handling.
        for (java.awt.event.MouseListener listener : grid.getMouseListeners()) {
            if (listener.getClass().getName().startsWith("javax.swing.plaf.")) {
                grid.removeMouseListener(listener);
            }
        }
        for (java.awt.event.MouseMotionListener listener : grid.getMouseMotionListeners()) {
            if (listener.getClass().getName().startsWith("javax.swing.plaf.")) {
                grid.removeMouseMotionListener(listener);
            }
        }
        grid.setSize(800, 48 * grid.getRowHeight());
        grid.doLayout();
        grid.load(LocalDate.of(2026, 12, 7), new boolean[336], occupied);
        grid.setEnabled(true);
        return grid;
    }

    private static Point point(AvailabilityGrid grid, int row, int column) {
        final Rectangle cell = grid.getCellRect(row, column, true);
        return new Point(cell.x + cell.width / 2, cell.y + cell.height / 2);
    }

    private static void gesture(AvailabilityGrid grid, Point from, Point to, int button) {
        final int mask = button == MouseEvent.BUTTON1 ? InputEvent.BUTTON1_DOWN_MASK : InputEvent.BUTTON3_DOWN_MASK;
        grid.dispatchEvent(new MouseEvent(grid, MouseEvent.MOUSE_PRESSED, 1, mask, from.x, from.y, 1, false, button));
        grid.dispatchEvent(new MouseEvent(grid, MouseEvent.MOUSE_DRAGGED, 2, mask, to.x, to.y, 0, false, 0));
        grid.dispatchEvent(new MouseEvent(grid, MouseEvent.MOUSE_RELEASED, 3, 0, to.x, to.y, 1, false, button));
    }

    private static int count(boolean[] flags) {
        int count = 0;
        for (boolean flag : flags) {
            if (flag) {
                count++;
            }
        }
        return count;
    }
}
