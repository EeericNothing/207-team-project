package view.week_grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/**
 * The grid in these tests is 760 wide with a 60 pixel time column, so each day is 100
 * wide; the header is 30 tall and an hour is 48 tall.
 */
class GridGeometryTest {

    private static final int GUTTER = 60;
    private static final int HEADER = 30;
    private static final int HOUR = 48;
    private static final GridGeometry GEOMETRY = new GridGeometry(760, GUTTER, HEADER, HOUR);

    @Test
    void daysShareTheWidthLeftOverByTheTimeColumn() {
        assertEquals(100, GEOMETRY.getColumnWidth());
        assertEquals(60, GEOMETRY.columnX(0));
        assertEquals(160, GEOMETRY.columnX(1));
        assertEquals(660, GEOMETRY.columnX(6));
    }

    @Test
    void theGridIsAsTallAsTheHeaderPlusADay() {
        assertEquals(HEADER + 24 * HOUR, GEOMETRY.totalHeight());
    }

    @Test
    void nineToHalfPastTenMapsToTheExpectedRange() {
        final DayBlock nineToTenThirty = new DayBlock(1, "Standup", "label", 0, 9 * 60, 10 * 60 + 30);

        final Rectangle bounds = GEOMETRY.boundsOf(new LaidOutBlock(nineToTenThirty, 0, 1));

        assertEquals(HEADER + 9 * HOUR, bounds.y);
        assertEquals(HEADER + 9 * HOUR, GEOMETRY.yOf(9 * 60));
        assertEquals(HEADER + 10 * HOUR + HOUR / 2, GEOMETRY.yOf(10 * 60 + 30));
        assertEquals(72 - 1, bounds.height);
        assertEquals(60, bounds.x);
        assertEquals(100 - 1, bounds.width);
    }

    @Test
    void aBlockOnALaterDayIsInThatDaysColumn() {
        final Rectangle bounds = GEOMETRY.boundsOf(new LaidOutBlock(new DayBlock(1, "x", "l", 3, 600, 660), 0, 1));

        assertEquals(GEOMETRY.columnX(3), bounds.x);
    }

    @Test
    void overlappingBlocksSplitTheColumn() {
        final DayBlock block = new DayBlock(1, "x", "l", 0, 600, 660);

        final Rectangle first = GEOMETRY.boundsOf(new LaidOutBlock(block, 0, 2));
        final Rectangle second = GEOMETRY.boundsOf(new LaidOutBlock(block, 1, 2));

        assertEquals(60, first.x);
        assertEquals(110, second.x);
        assertEquals(49, first.width);
        assertFalse(first.intersects(second));
    }

    @Test
    void aVeryShortBlockIsStillTallEnoughToSee() {
        final DayBlock fiveMinutes = new DayBlock(1, "x", "l", 0, 600, 605);

        assertEquals(GridGeometry.MIN_BLOCK_HEIGHT - 1, GEOMETRY.boundsOf(new LaidOutBlock(fiveMinutes, 0, 1)).height);
    }

    @Test
    void aClickFindsTheBlockUnderIt() {
        final LaidOutBlock standup = new LaidOutBlock(new DayBlock(7, "Standup", "l", 0, 9 * 60, 10 * 60), 0, 1);
        final LaidOutBlock review = new LaidOutBlock(new DayBlock(8, "Review", "l", 1, 9 * 60, 10 * 60), 0, 1);
        final List<LaidOutBlock> blocks = List.of(standup, review);

        final Optional<LaidOutBlock> hit = GEOMETRY.blockAt(200, HEADER + 9 * HOUR + 10, blocks);

        assertTrue(hit.isPresent());
        assertEquals(8, hit.get().getBlock().getEventId());
    }

    @Test
    void aClickOutsideEveryBlockFindsNothing() {
        final List<LaidOutBlock> blocks = List.of(
                new LaidOutBlock(new DayBlock(7, "Standup", "l", 0, 9 * 60, 10 * 60), 0, 1));

        assertTrue(GEOMETRY.blockAt(200, HEADER + 9 * HOUR + 10, blocks).isEmpty());
        assertTrue(GEOMETRY.blockAt(70, HEADER + 5 * HOUR, blocks).isEmpty());
        assertTrue(GEOMETRY.blockAt(10, HEADER + 9 * HOUR + 10, blocks).isEmpty());
    }

    @Test
    void ofTwoOverlappingBlocksTheOneOnTopWins() {
        final DayBlock first = new DayBlock(1, "a", "l", 0, 600, 660);
        final DayBlock second = new DayBlock(2, "b", "l", 0, 600, 660);
        final List<LaidOutBlock> blocks = List.of(new LaidOutBlock(first, 0, 1), new LaidOutBlock(second, 0, 1));

        assertEquals(2, GEOMETRY.blockAt(70, HEADER + 10 * HOUR + 5, blocks).get().getBlock().getEventId());
    }
}
