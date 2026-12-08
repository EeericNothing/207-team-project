package use_case.set_availability;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import entity.TimeSlot;

/**
 * Pure domain arithmetic mapping a 7-day period of 30-minute slots to and from merged {@link TimeSlot} intervals.
 */
public final class AvailabilitySlotGrid {

    public static final int DAYS = 7;
    public static final int SLOT_MINUTES = 30;
    public static final int SLOTS_PER_DAY = 24 * 60 / SLOT_MINUTES;
    public static final int TOTAL_SLOTS = DAYS * SLOTS_PER_DAY;

    private AvailabilitySlotGrid() {
    }

    /**
     * Returns the time slot for a single cell index within the 7-day period.
     *
     * @param periodStart first day of the 7-day period
     * @param index       slot index in {@code [0, TOTAL_SLOTS)}
     * @return the 30-minute {@link TimeSlot}
     */
    public static TimeSlot slotAt(LocalDate periodStart, int index) {
        if (periodStart == null || index < 0 || index >= TOTAL_SLOTS) {
            throw new IllegalArgumentException("Slot index out of range: " + index);
        }
        final int dayOffset = index / SLOTS_PER_DAY;
        final int slotInDay = index % SLOTS_PER_DAY;
        final LocalDateTime start = periodStart.plusDays(dayOffset).atStartOfDay()
                .plusMinutes((long) slotInDay * SLOT_MINUTES);
        return new TimeSlot(start, start.plusMinutes(SLOT_MINUTES));
    }

    /**
     * Marks every 30-minute cell in the period that is completely covered by at least one free interval.
     *
     * @param periodStart first day of the period
     * @param freeSlots   stored availability intervals
     * @return boolean array of length {@link #TOTAL_SLOTS}
     */
    public static boolean[] toSelectedFlags(LocalDate periodStart, List<TimeSlot> freeSlots) {
        final boolean[] flags = new boolean[TOTAL_SLOTS];
        if (freeSlots == null) {
            return flags;
        }
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            final TimeSlot cell = slotAt(periodStart, i);
            for (TimeSlot free : freeSlots) {
                if (free.contains(cell)) {
                    flags[i] = true;
                    break;
                }
            }
        }
        return flags;
    }

    /**
     * Marks every 30-minute cell in the period that overlaps any attended event.
     *
     * @param periodStart first day of the period
     * @param eventTimes  scheduled times of attended events
     * @return boolean array of length {@link #TOTAL_SLOTS}
     */
    public static boolean[] toOccupiedFlags(LocalDate periodStart, List<TimeSlot> eventTimes) {
        final boolean[] flags = new boolean[TOTAL_SLOTS];
        if (eventTimes == null) {
            return flags;
        }
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            final TimeSlot cell = slotAt(periodStart, i);
            for (TimeSlot event : eventTimes) {
                if (event.overlaps(cell)) {
                    flags[i] = true;
                    break;
                }
            }
        }
        return flags;
    }

    /**
     * Replaces only the availability within the given 7-day period, preserving intervals outside it
     * and merging any overlapping or adjacent intervals so free time is never duplicated.
     *
     * @param periodStart   first day of the edited 7-day period
     * @param selectedFlags boolean array of length {@link #TOTAL_SLOTS}
     * @param existing      previously stored availability across all periods
     * @return sorted, merged list of {@link TimeSlot} intervals
     */
    public static List<TimeSlot> replacePeriod(LocalDate periodStart, boolean[] selectedFlags,
                                               List<TimeSlot> existing) {
        if (periodStart == null || selectedFlags == null || selectedFlags.length != TOTAL_SLOTS) {
            throw new IllegalArgumentException("Expected " + TOTAL_SLOTS + " availability flags.");
        }
        final LocalDateTime windowStart = periodStart.atStartOfDay();
        final LocalDateTime windowEnd = periodStart.plusDays(DAYS).atStartOfDay();
        final List<TimeSlot> combined = new ArrayList<>();

        if (existing != null) {
            for (TimeSlot slot : existing) {
                if (slot.getStart().isBefore(windowStart)) {
                    final LocalDateTime clippedEnd = slot.getEnd().isBefore(windowStart)
                            ? slot.getEnd() : windowStart;
                    combined.add(new TimeSlot(slot.getStart(), clippedEnd));
                }
                if (slot.getEnd().isAfter(windowEnd)) {
                    final LocalDateTime clippedStart = slot.getStart().isAfter(windowEnd)
                            ? slot.getStart() : windowEnd;
                    combined.add(new TimeSlot(clippedStart, slot.getEnd()));
                }
            }
        }

        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (selectedFlags[i]) {
                combined.add(slotAt(periodStart, i));
            }
        }

        return merge(combined);
    }

    /**
     * Sorts and merges any touching or overlapping intervals into canonical non-overlapping ranges.
     *
     * @param slots raw intervals
     * @return merged intervals in chronological order
     */
    public static List<TimeSlot> merge(List<TimeSlot> slots) {
        if (slots == null || slots.isEmpty()) {
            return List.of();
        }
        final List<TimeSlot> sorted = new ArrayList<>(slots);
        sorted.sort(Comparator.comparing(TimeSlot::getStart).thenComparing(TimeSlot::getEnd));
        final List<TimeSlot> merged = new ArrayList<>();
        TimeSlot current = sorted.get(0);
        for (int i = 1; i < sorted.size(); i++) {
            final TimeSlot next = sorted.get(i);
            if (!next.getStart().isAfter(current.getEnd())) {
                final LocalDateTime laterEnd = next.getEnd().isAfter(current.getEnd())
                        ? next.getEnd() : current.getEnd();
                current = new TimeSlot(current.getStart(), laterEnd);
            }
            else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return merged;
    }
}
