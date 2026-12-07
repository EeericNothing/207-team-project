package use_case.availability;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import entity.TimeSlot;

/** The common seven-day, half-hour grid used by UC4 and UC15. */
public final class AvailabilityWeek {
    public static final int DAYS = 7;
    public static final int SLOTS_PER_DAY = 48;
    public static final int SLOT_COUNT = DAYS * SLOTS_PER_DAY;
    private static final int MINUTES_PER_SLOT = 30;

    private AvailabilityWeek() {
    }

    public static TimeSlot slot(LocalDate firstDay, int index) {
        if (firstDay == null || index < 0 || index >= SLOT_COUNT) {
            throw new IllegalArgumentException("Choose a slot inside the displayed week.");
        }
        final LocalDateTime start = firstDay.atStartOfDay().plusMinutes((long) index * MINUTES_PER_SLOT);
        return new TimeSlot(start, start.plusMinutes(MINUTES_PER_SLOT));
    }

    /** Merges touching/overlapping ranges, so a person is never counted twice. */
    public static List<TimeSlot> merge(List<TimeSlot> slots) {
        final List<TimeSlot> sorted = new ArrayList<>(slots);
        sorted.sort(Comparator.comparing(TimeSlot::getStart));
        final List<TimeSlot> merged = new ArrayList<>();
        for (TimeSlot next : sorted) {
            if (merged.isEmpty() || merged.get(merged.size() - 1).getEnd().isBefore(next.getStart())) {
                merged.add(next);
            }
            else {
                final TimeSlot last = merged.remove(merged.size() - 1);
                merged.add(new TimeSlot(last.getStart(),
                        last.getEnd().isAfter(next.getEnd()) ? last.getEnd() : next.getEnd()));
            }
        }
        return merged;
    }

    public static boolean[] selected(LocalDate firstDay, List<TimeSlot> slots) {
        final List<TimeSlot> merged = merge(slots);
        final boolean[] result = new boolean[SLOT_COUNT];
        for (int index = 0; index < SLOT_COUNT; index++) {
            final TimeSlot cell = slot(firstDay, index);
            result[index] = merged.stream().anyMatch(range -> range.contains(cell));
        }
        return result;
    }

    public static boolean[] occupied(LocalDate firstDay, List<TimeSlot> events) {
        final boolean[] result = new boolean[SLOT_COUNT];
        for (int index = 0; index < SLOT_COUNT; index++) {
            final TimeSlot cell = slot(firstDay, index);
            result[index] = events.stream().anyMatch(event -> event.overlaps(cell));
        }
        return result;
    }

    /** Replaces just the displayed period, preserving even partial intervals on either side. */
    public static List<TimeSlot> replace(LocalDate firstDay, boolean[] selected, List<TimeSlot> saved) {
        if (selected.length != SLOT_COUNT) {
            throw new IllegalArgumentException("The availability grid must contain exactly one week.");
        }
        final LocalDateTime start = firstDay.atStartOfDay();
        final LocalDateTime end = firstDay.plusDays(DAYS).atStartOfDay();
        final List<TimeSlot> result = new ArrayList<>();
        for (TimeSlot old : saved) {
            if (old.getEnd().isAfter(start) && old.getStart().isBefore(end)) {
                if (old.getStart().isBefore(start)) {
                    result.add(new TimeSlot(old.getStart(), start));
                }
                if (old.getEnd().isAfter(end)) {
                    result.add(new TimeSlot(end, old.getEnd()));
                }
            }
            else {
                result.add(old);
            }
        }
        for (int index = 0; index < SLOT_COUNT; index++) {
            if (selected[index]) {
                result.add(slot(firstDay, index));
            }
        }
        return merge(result);
    }
}
