package view.week_grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class OverlapLanesTest {

    @Test
    void noBlocksGiveNoLanes() {
        assertTrue(OverlapLanes.layOut(List.of()).isEmpty());
    }

    @Test
    void aBlockOnItsOwnTakesTheWholeWidth() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(block(1, 0, 540, 600)));

        assertEquals(0, laidOut.get(0).getLane());
        assertEquals(1, laidOut.get(0).getLaneCount());
    }

    @Test
    void twoOverlappingBlocksShareTheWidth() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(block(1, 0, 540, 660), block(2, 0, 600, 720)));

        assertEquals(1, laidOut.get(0).getBlock().getEventId());
        assertEquals(0, laidOut.get(0).getLane());
        assertEquals(2, laidOut.get(1).getBlock().getEventId());
        assertEquals(1, laidOut.get(1).getLane());
        assertEquals(2, laidOut.get(0).getLaneCount());
        assertEquals(2, laidOut.get(1).getLaneCount());
    }

    @Test
    void blocksThatOnlyTouchDoNotShareTheWidth() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(block(1, 0, 540, 600), block(2, 0, 600, 660)));

        assertEquals(1, laidOut.get(0).getLaneCount());
        assertEquals(1, laidOut.get(1).getLaneCount());
        assertEquals(0, laidOut.get(1).getLane());
    }

    @Test
    void aLaterBlockReusesALaneThatHasFreedUp() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(
                block(1, 0, 540, 600), block(2, 0, 560, 720), block(3, 0, 610, 650)));

        assertEquals(0, laidOut.get(0).getLane());
        assertEquals(1, laidOut.get(1).getLane());
        assertEquals(0, laidOut.get(2).getLane());
        assertEquals(2, laidOut.get(2).getLaneCount());
    }

    @Test
    void threeAtOnceNeedThreeLanes() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(
                block(1, 0, 540, 660), block(2, 0, 540, 660), block(3, 0, 540, 660)));

        assertEquals(3, laidOut.get(0).getLaneCount());
        assertEquals(2, laidOut.get(2).getLane());
    }

    @Test
    void aSeparateGroupLaterInTheDayIsNotAffected() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(
                block(1, 0, 540, 660), block(2, 0, 560, 600), block(3, 0, 900, 960)));

        assertEquals(2, laidOut.get(0).getLaneCount());
        assertEquals(1, laidOut.get(2).getLaneCount());
    }

    @Test
    void differentDaysAreLaidOutSeparately() {
        final List<LaidOutBlock> laidOut = OverlapLanes.layOut(List.of(block(1, 0, 540, 660), block(2, 1, 540, 660)));

        assertEquals(1, laidOut.get(0).getLaneCount());
        assertEquals(1, laidOut.get(1).getLaneCount());
    }

    private static DayBlock block(int id, int day, int start, int end) {
        return new DayBlock(id, "event " + id, "label", day, start, end);
    }
}
