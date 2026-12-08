package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import use_case.set_availability.AvailabilitySlotGrid;

/** Checks interval semantics at boundaries and across many overlapping schedules. */
class AvailabilityIntervalsTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);
    private static final LocalDateTime START = MONDAY.atStartOfDay();

    @Test
    void adjacentFragmentsTogetherCoverAHeatmapCell() {
        final List<TimeSlot> fragmented = List.of(slot(540, 555), slot(555, 570), slot(545, 550));
        assertTrue(AvailabilitySlotGrid.toSelectedFlags(MONDAY, fragmented)[18]);
        assertFalse(AvailabilitySlotGrid.toSelectedFlags(MONDAY, List.of(slot(541, 570)))[18]);
    }

    @Test
    void clearingWeekSplitsAnIntervalCrossingBothBoundaries() {
        final List<TimeSlot> original = List.of(slot(-30, 10110));
        final List<TimeSlot> updated = AvailabilitySlotGrid.replacePeriod(MONDAY,
                new boolean[AvailabilitySlotGrid.TOTAL_SLOTS], original);
        assertEquals(List.of(slot(-30, 0), slot(10080, 10110)), updated);
        assertEquals(List.of(slot(-30, 10110)), original);
    }

    @Test
    void eventEndpointTouchingIsNotAnOverlapButOneMinuteIs() {
        final boolean[] busy = AvailabilitySlotGrid.toOccupiedFlags(MONDAY, List.of(slot(570, 571)));
        assertFalse(busy[18]);
        assertTrue(busy[19]);
        assertFalse(busy[20]);
    }

    @Test
    void unionPreservesEveryMinuteAndIsCanonical() {
        final Random random = new Random(207);
        for (int trial = 0; trial < 100; trial++) {
            final List<TimeSlot> raw = new ArrayList<>();
            for (int interval = 0; interval < 20; interval++) {
                final int start = random.nextInt(180);
                raw.add(slot(start, start + 1 + random.nextInt(60)));
            }
            final List<TimeSlot> merged = AvailabilityIntervals.union(raw);
            for (int minute = 0; minute < 240; minute++) {
                final TimeSlot sample = slot(minute, minute + 1);
                assertEquals(raw.stream().anyMatch(value -> value.contains(sample)),
                        merged.stream().anyMatch(value -> value.contains(sample)));
            }
            for (int interval = 1; interval < merged.size(); interval++) {
                assertTrue(merged.get(interval - 1).getEnd().isBefore(merged.get(interval).getStart()));
            }
            assertEquals(merged, AvailabilityIntervals.union(merged));
        }
    }

    @Test
    void rejectsOutOfPeriodReplacementAndMalformedGrid() {
        assertThrows(IllegalArgumentException.class,
                () -> AvailabilityIntervals.replace(List.of(), slot(0, 60), List.of(slot(0, 61))));
        assertThrows(IllegalArgumentException.class,
                () -> AvailabilitySlotGrid.replacePeriod(MONDAY, new boolean[1], List.of()));
        assertThrows(IllegalArgumentException.class, () -> AvailabilitySlotGrid.slotAt(MONDAY, 336));
    }

    private static TimeSlot slot(int from, int to) {
        return new TimeSlot(START.plusMinutes(from), START.plusMinutes(to));
    }
}
