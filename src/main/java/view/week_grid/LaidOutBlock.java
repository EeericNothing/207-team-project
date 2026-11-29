package view.week_grid;

/**
 * A block together with the lane it is drawn in.
 *
 * <p>Events that overlap in time on the same day cannot share the same space, so they are
 * drawn side by side. The lane says which of the side-by-side slots this block takes, and
 * the lane count how many slots its group of overlapping events needs.</p>
 */
public final class LaidOutBlock {

    private final DayBlock block;
    private final int lane;
    private final int laneCount;

    /**
     * Creates the pairing.
     *
     * @param block     the block
     * @param lane      its slot, counting from 0
     * @param laneCount how many slots its group of overlapping blocks needs
     */
    public LaidOutBlock(DayBlock block, int lane, int laneCount) {
        this.block = block;
        this.lane = lane;
        this.laneCount = laneCount;
    }

    public DayBlock getBlock() {
        return block;
    }

    public int getLane() {
        return lane;
    }

    public int getLaneCount() {
        return laneCount;
    }
}
