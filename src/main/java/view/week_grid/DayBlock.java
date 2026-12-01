package view.week_grid;

/**
 * The part of one event that falls on one day of the week.
 *
 * <p>An event that runs across midnight is drawn as one block on each day it touches,
 * which is why this is a piece of an event and not the whole event. Times are minutes
 * since midnight, so an end of 1440 means the very end of the day.</p>
 */
public final class DayBlock {

    private final int eventId;
    private final String name;
    private final String timeLabel;
    private final int dayIndex;
    private final int startMinute;
    private final int endMinute;

    /**
     * Creates a block.
     *
     * @param eventId     the event this is a piece of
     * @param name        the event's name
     * @param timeLabel   the event's whole time span, written out
     * @param dayIndex    which day of the week, 0 for Monday to 6 for Sunday
     * @param startMinute minutes after midnight when the piece starts
     * @param endMinute   minutes after midnight when the piece ends
     */
    public DayBlock(int eventId, String name, String timeLabel, int dayIndex, int startMinute, int endMinute) {
        this.eventId = eventId;
        this.name = name;
        this.timeLabel = timeLabel;
        this.dayIndex = dayIndex;
        this.startMinute = startMinute;
        this.endMinute = endMinute;
    }

    public int getEventId() {
        return eventId;
    }

    public String getName() {
        return name;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public int getDayIndex() {
        return dayIndex;
    }

    public int getStartMinute() {
        return startMinute;
    }

    public int getEndMinute() {
        return endMinute;
    }
}
