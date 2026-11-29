package view.week_grid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Decides which events share the same time on a day and so have to be drawn side by side.
 *
 * <p>Pure arithmetic on minutes. Each group of events that overlap one another, directly
 * or through a chain of overlaps, is given as many lanes as it needs at its busiest
 * moment, and an event takes the first lane that is free when it starts.</p>
 */
public final class OverlapLanes {

    private OverlapLanes() {
    }

    /**
     * Gives each block a lane.
     *
     * @param blocks the blocks of a week
     * @return the same blocks with their lanes, day by day and by start time
     */
    public static List<LaidOutBlock> layOut(List<DayBlock> blocks) {
        final List<LaidOutBlock> laidOut = new ArrayList<>();
        for (int dayIndex = 0; dayIndex < WeekWindow.DAYS; dayIndex++) {
            laidOut.addAll(layOutDay(blocksOnDay(blocks, dayIndex)));
        }
        return laidOut;
    }

    private static List<DayBlock> blocksOnDay(List<DayBlock> blocks, int dayIndex) {
        final List<DayBlock> day = new ArrayList<>();
        for (DayBlock block : blocks) {
            if (block.getDayIndex() == dayIndex) {
                day.add(block);
            }
        }
        day.sort(Comparator.comparingInt(DayBlock::getStartMinute)
                .thenComparingInt(DayBlock::getEndMinute)
                .thenComparingInt(DayBlock::getEventId));
        return day;
    }

    private static List<LaidOutBlock> layOutDay(List<DayBlock> day) {
        final List<LaidOutBlock> result = new ArrayList<>();
        int next = 0;
        while (next < day.size()) {
            final List<DayBlock> group = new ArrayList<>();
            final List<Integer> laneOfBlock = new ArrayList<>();
            final List<Integer> laneEnds = new ArrayList<>();
            int groupEnd = day.get(next).getEndMinute();
            while (next < day.size() && (group.isEmpty() || day.get(next).getStartMinute() < groupEnd)) {
                final DayBlock block = day.get(next);
                final int lane = firstFreeLane(laneEnds, block.getStartMinute());
                if (lane == laneEnds.size()) {
                    laneEnds.add(block.getEndMinute());
                }
                else {
                    laneEnds.set(lane, block.getEndMinute());
                }
                group.add(block);
                laneOfBlock.add(lane);
                groupEnd = Math.max(groupEnd, block.getEndMinute());
                next++;
            }
            for (int i = 0; i < group.size(); i++) {
                result.add(new LaidOutBlock(group.get(i), laneOfBlock.get(i), laneEnds.size()));
            }
        }
        return result;
    }

    private static int firstFreeLane(List<Integer> laneEnds, int startMinute) {
        int lane = 0;
        while (lane < laneEnds.size() && laneEnds.get(lane) > startMinute) {
            lane++;
        }
        return lane;
    }
}
