package view.week_grid;

import java.awt.Rectangle;
import java.util.List;
import java.util.Optional;

/**
 * The measurements of the week grid: where a time is on the screen, and what a point on
 * the screen means.
 *
 * <p>Only numbers, so it is tested without a screen. The grid has a time column on the
 * left, a header row of day names across the top, and seven equal day columns below the
 * header, with one row of the given height for each hour of the day.</p>
 */
public final class GridGeometry {

    /** The least height a block is drawn with, so a very short event can still be seen and clicked. */
    public static final int MIN_BLOCK_HEIGHT = 14;

    private static final int MINUTES_PER_HOUR = 60;
    private static final int GAP = 1;

    private final int gutterWidth;
    private final int headerHeight;
    private final int hourHeight;
    private final int columnWidth;

    /**
     * Creates the measurements for a grid of the given width.
     *
     * @param width        the grid's width in pixels
     * @param gutterWidth  the width of the column of times on the left
     * @param headerHeight the height of the row of day names on top
     * @param hourHeight   the height of one hour
     */
    public GridGeometry(int width, int gutterWidth, int headerHeight, int hourHeight) {
        this.gutterWidth = gutterWidth;
        this.headerHeight = headerHeight;
        this.hourHeight = hourHeight;
        this.columnWidth = Math.max(1, (width - gutterWidth) / WeekWindow.DAYS);
    }

    public int getColumnWidth() {
        return columnWidth;
    }

    public int getGutterWidth() {
        return gutterWidth;
    }

    public int getHeaderHeight() {
        return headerHeight;
    }

    /**
     * Returns the height the whole grid needs.
     *
     * @return the header plus 24 hours
     */
    public int totalHeight() {
        return headerHeight + WeekWindow.MINUTES_PER_DAY * hourHeight / MINUTES_PER_HOUR;
    }

    /**
     * Returns where a day's column starts.
     *
     * @param dayIndex 0 for Monday up to 6 for Sunday
     * @return the x position of its left edge
     */
    public int columnX(int dayIndex) {
        return gutterWidth + dayIndex * columnWidth;
    }

    /**
     * Returns where a time of day is.
     *
     * @param minuteOfDay minutes after midnight, 0 to 1440
     * @return the y position
     */
    public int yOf(int minuteOfDay) {
        return headerHeight + minuteOfDay * hourHeight / MINUTES_PER_HOUR;
    }

    /**
     * Returns the area a block takes up, with its lane worked in.
     *
     * @param laidOut the block and its lane
     * @return its rectangle
     */
    public Rectangle boundsOf(LaidOutBlock laidOut) {
        final DayBlock block = laidOut.getBlock();
        final int laneWidth = columnWidth / laidOut.getLaneCount();
        final int top = yOf(block.getStartMinute());
        final int height = Math.max(MIN_BLOCK_HEIGHT, yOf(block.getEndMinute()) - top);
        return new Rectangle(columnX(block.getDayIndex()) + laidOut.getLane() * laneWidth, top,
                laneWidth - GAP, height - GAP);
    }

    /**
     * Finds the block under a point.
     *
     * <p>Where blocks overlap, the one drawn last is the one on top, so it is the one found.</p>
     *
     * @param x      the x position
     * @param y      the y position
     * @param blocks the blocks as they were drawn, in drawing order
     * @return the block there, or empty if the point is not over one
     */
    public Optional<LaidOutBlock> blockAt(int x, int y, List<LaidOutBlock> blocks) {
        Optional<LaidOutBlock> found = Optional.empty();
        for (LaidOutBlock block : blocks) {
            if (boundsOf(block).contains(x, y)) {
                found = Optional.of(block);
            }
        }
        return found;
    }
}
