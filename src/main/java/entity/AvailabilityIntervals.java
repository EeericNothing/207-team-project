package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Operations on free time expressed as half-open intervals, independent of storage and UI. */
public final class AvailabilityIntervals {
    private AvailabilityIntervals() {
    }

    /**
     * Returns a sorted union, combining overlapping and adjacent intervals.
     *
     * @param intervals free-time intervals
     * @return a new list with each instant represented at most once
     */
    public static List<TimeSlot> union(List<TimeSlot> intervals) {
        final List<TimeSlot> sorted = new ArrayList<>(Objects.requireNonNull(intervals));
        sorted.sort(Comparator.comparing(TimeSlot::getStart));
        final List<TimeSlot> result = new ArrayList<>();
        for (TimeSlot next : sorted) {
            if (result.isEmpty() || result.get(result.size() - 1).getEnd().isBefore(next.getStart())) {
                result.add(next);
            }
            else {
                final TimeSlot last = result.remove(result.size() - 1);
                result.add(new TimeSlot(last.getStart(), later(last.getEnd(), next.getEnd())));
            }
        }
        return result;
    }

    /**
     * Replaces free time inside one period and retains both portions of any crossing interval.
     *
     * @param existing the previously saved schedule
     * @param period the editable period
     * @param replacement the proposed free intervals, all contained in the period
     * @return the canonical updated schedule
     */
    public static List<TimeSlot> replace(List<TimeSlot> existing, TimeSlot period,
                                         List<TimeSlot> replacement) {
        final List<TimeSlot> result = new ArrayList<>();
        for (TimeSlot slot : existing) {
            if (!slot.overlaps(period)) {
                result.add(slot);
            }
            else {
                if (slot.getStart().isBefore(period.getStart())) {
                    result.add(new TimeSlot(slot.getStart(), period.getStart()));
                }
                if (slot.getEnd().isAfter(period.getEnd())) {
                    result.add(new TimeSlot(period.getEnd(), slot.getEnd()));
                }
            }
        }
        for (TimeSlot slot : replacement) {
            if (!period.contains(slot)) {
                throw new IllegalArgumentException("Availability extends outside the edited period.");
            }
            result.add(slot);
        }
        return union(result);
    }

    private static LocalDateTime later(LocalDateTime first, LocalDateTime second) {
        return first.isAfter(second) ? first : second;
    }
}
