package entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A stretch of time with a start and an end.
 */
public class TimeSlot {
    private final LocalDateTime start;
    private final LocalDateTime end;

    /**
     * Creates a time slot.
     *
     * @param start when it begins
     * @param end   when it ends; must be after the start
     * @throws IllegalArgumentException if either time is missing or the end is not after the start
     */
    public TimeSlot(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("A time slot needs a start and a later end.");
        }
        this.start = start;
        this.end = end;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public Duration getDuration() {
        return Duration.between(start, end);
    }

    /**
     * Checks whether this half-open time slot overlaps another.
     *
     * @param other the other time slot
     * @return true if the two slots share any positive span of time
     */
    public boolean overlaps(TimeSlot other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    /**
     * Checks whether this time slot completely covers another.
     *
     * @param other the other time slot
     * @return true if this slot starts at or before and ends at or after {@code other}
     */
    public boolean contains(TimeSlot other) {
        return !start.isAfter(other.start) && !end.isBefore(other.end);
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof TimeSlot)) {
            return false;
        }
        final TimeSlot slot = (TimeSlot) other;
        return start.equals(slot.start) && end.equals(slot.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }
}
