package view.week_grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_calendar.CalendarEventItem;

/**
 * Tests the week grid without opening a window: clicks are simulated and the panel is
 * painted onto an image.
 */
class WeekGridPanelTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 23);
    private static final int WIDTH = 760;
    private static final int GUTTER = 56;
    private static final int HEADER = 32;
    private static final int HOUR = 48;

    private WeekGridPanel panel;
    private final List<Integer> selected = new ArrayList<>();

    @BeforeEach
    void setUp() {
        panel = new WeekGridPanel(WeekWindow.containing(MONDAY), MONDAY);
        panel.setSize(WIDTH, panel.getPreferredSize().height);
        panel.addEventSelectionListener(selected::add);
    }

    @Test
    void onlyEventsInTheShownWeekAreDrawn() {
        panel.setItems(List.of(
                item(1, MONDAY.atTime(9, 0), MONDAY.atTime(10, 0)),
                item(2, MONDAY.plusDays(8).atTime(9, 0), MONDAY.plusDays(8).atTime(10, 0))));

        assertEquals(1, panel.getBlocks().size());
        assertEquals(1, panel.getBlocks().get(0).getBlock().getEventId());
    }

    @Test
    void movingToAnotherWeekDrawsThatWeeksEvents() {
        panel.setItems(List.of(item(2, MONDAY.plusDays(8).atTime(9, 0), MONDAY.plusDays(8).atTime(10, 0))));
        assertTrue(panel.getBlocks().isEmpty());

        panel.setWeek(WeekWindow.containing(MONDAY).next());

        assertEquals(1, panel.getBlocks().size());
        assertEquals(1, panel.getBlocks().get(0).getBlock().getDayIndex());
    }

    @Test
    void clickingAnEventTellsTheListeners() {
        panel.setItems(List.of(item(7, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        panel.clickAt(GUTTER + 20, HEADER + 9 * HOUR + 10);

        assertEquals(List.of(7), selected);
    }

    @Test
    void clickingTheDayOfAnEventButAtAnotherTimeDoesNothing() {
        panel.setItems(List.of(item(7, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        panel.clickAt(GUTTER + 20, HEADER + 14 * HOUR);

        assertTrue(selected.isEmpty());
    }

    @Test
    void clickingTheTimeColumnOrHeaderDoesNothing() {
        panel.setItems(List.of(item(7, MONDAY.atTime(0, 0), MONDAY.atTime(23, 0))));

        panel.clickAt(10, HEADER + 9 * HOUR);
        panel.clickAt(GUTTER + 20, 5);

        assertTrue(selected.isEmpty());
    }

    @Test
    void clickingAnEventThatCrossesMidnightWorksOnBothDays() {
        panel.setItems(List.of(item(7, MONDAY.atTime(23, 0), MONDAY.plusDays(1).atTime(1, 0))));
        final int columnWidth = (WIDTH - GUTTER) / 7;

        panel.clickAt(GUTTER + 20, HEADER + 23 * HOUR + 10);
        panel.clickAt(GUTTER + columnWidth + 20, HEADER + 10);

        assertEquals(List.of(7, 7), selected);
    }

    @Test
    void anEventIsPaintedWhereItBelongsAndNotElsewhere() {
        panel.setToday(MONDAY.minusDays(30));
        panel.setItems(List.of(item(1, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        final BufferedImage image = paint();

        final Color inside = new Color(image.getRGB(GUTTER + 90, HEADER + 10 * HOUR));
        final Color outside = new Color(image.getRGB(GUTTER + 90, HEADER + 14 * HOUR + 5));
        assertNotEquals(outside, inside);
        assertEquals(0xFFFFFF, outside.getRGB() & 0xFFFFFF);
    }

    @Test
    void hoveringAnEventShowsItsFullNameAndTime() {
        panel.setItems(List.of(item(1, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        assertEquals("Event 1 (label)", panel.tooltipAt(GUTTER + 20, HEADER + 9 * HOUR + 10));
    }

    @Test
    void hoveringEmptySpaceShowsNoTooltip() {
        panel.setItems(List.of(item(1, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        assertNull(panel.tooltipAt(GUTTER + 20, HEADER + 14 * HOUR));
    }

    @Test
    void thePointerOverAnEventShowsItsDetailsAndLeavingClearsThem() {
        panel.setItems(List.of(item(1, MONDAY.atTime(9, 0), MONDAY.atTime(10, 30))));

        panel.hoverAt(GUTTER + 20, HEADER + 9 * HOUR + 10);
        assertEquals("Event 1 (label)", panel.getHoverText());
        assertEquals(panel.getCursor().getType(), java.awt.Cursor.HAND_CURSOR);
        paint();

        panel.hoverAt(-1, -1);
        assertNull(panel.getHoverText());
        assertEquals(panel.getCursor().getType(), java.awt.Cursor.DEFAULT_CURSOR);
    }

    @Test
    void anEmptyWeekPaintsWithoutError() {
        panel.setItems(List.of());

        assertEquals(WIDTH, paint().getWidth());
    }

    private BufferedImage paint() {
        final BufferedImage image = new BufferedImage(WIDTH, panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        panel.paint(image.getGraphics());
        return image;
    }

    private static CalendarEventItem item(int id, LocalDateTime start, LocalDateTime end) {
        return new CalendarEventItem(id, "Event " + id, start, end, "label");
    }
}
