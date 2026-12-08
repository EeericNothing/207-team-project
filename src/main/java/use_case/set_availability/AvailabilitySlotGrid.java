package use_case.set_availability;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import entity.AvailabilityIntervals;
import entity.TimeSlot;

/** Converts the availability use cases' half-hour cells to domain intervals. */
public final class AvailabilitySlotGrid {
    public static final int DAYS = 7;
    public static final int SLOT_MINUTES = 30;
    public static final int SLOTS_PER_DAY = 48;
    public static final int TOTAL_SLOTS = DAYS * SLOTS_PER_DAY;

    private AvailabilitySlotGrid() {
    }

    /**
     * Resolves a day-major cell (Monday's cells, then Tuesday's, and so on).
     *
     * @param start first date shown
     * @param index cell index
     * @return the half-open half-hour interval
     */
    public static TimeSlot slotAt(LocalDate start, int index) {
        if (start == null || index < 0 || index >= TOTAL_SLOTS) {
            throw new IllegalArgumentException("Choose a valid availability cell.");
        }
        final LocalDateTime time = start.atStartOfDay().plusMinutes((long) index * SLOT_MINUTES);
        return new TimeSlot(time, time.plusMinutes(SLOT_MINUTES));
    }

    /**
     * Marks fully covered cells. Adjacent stored intervals together can cover one cell.
     *
     * @param start first date shown
     * @param intervals free time
     * @return a fresh array of free flags
     */
    public static boolean[] toSelectedFlags(LocalDate start, List<TimeSlot> intervals) {
        final List<TimeSlot> merged = merge(intervals);
        final boolean[] result = new boolean[TOTAL_SLOTS];
        for (int index = 0; index < result.length; index++) {
            final TimeSlot cell = slotAt(start, index);
            result[index] = merged.stream().anyMatch(slot -> slot.contains(cell));
        }
        return result;
    }

    /**
     * Marks any overlap, including events that start or end between cell boundaries.
     *
     * @param start first date shown
     * @param events attended event times, across all calendars
     * @return a fresh array of occupied flags
     */
    public static boolean[] toOccupiedFlags(LocalDate start, List<TimeSlot> events) {
        final boolean[] result = new boolean[TOTAL_SLOTS];
        for (int index = 0; index < result.length; index++) {
            final TimeSlot cell = slotAt(start, index);
            result[index] = events != null && events.stream().anyMatch(slot -> slot.overlaps(cell));
        }
        return result;
    }

    /**
     * Applies only the displayed week's draft, retaining free time outside that week.
     *
     * @param start first date shown
     * @param flags draft selections
     * @param existing complete stored schedule
     * @return a canonical schedule
     */
    public static List<TimeSlot> replacePeriod(LocalDate start, boolean[] flags, List<TimeSlot> existing) {
        if (start == null || flags == null || flags.length != TOTAL_SLOTS) {
            throw new IllegalArgumentException("Expected one week of half-hour availability cells.");
        }
        final List<TimeSlot> replacement = new ArrayList<>();
        int index = 0;
        while (index < flags.length) {
            if (!flags[index]) {
                index++;
                continue;
            }
            final int first = index++;
            while (index < flags.length && flags[index]) {
                index++;
            }
            replacement.add(new TimeSlot(slotAt(start, first).getStart(), slotAt(start, index - 1).getEnd()));
        }
        final TimeSlot period = new TimeSlot(start.atStartOfDay(), start.plusDays(DAYS).atStartOfDay());
        return AvailabilityIntervals.replace(existing == null ? List.of() : existing, period, replacement);
    }

    /**
     * Canonicalizes free time without modifying the supplied list.
     *
     * @param intervals possibly overlapping intervals
     * @return their sorted union
     */
    public static List<TimeSlot> merge(List<TimeSlot> intervals) {
        return AvailabilityIntervals.union(intervals == null ? List.of() : intervals);
    }
}
