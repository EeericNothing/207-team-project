package view.week_grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import interface_adapter.view_calendar.CalendarEventItem;

class WeekWindowTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 23);
    private static final WeekWindow WEEK = WeekWindow.containing(MONDAY);

    @Test
    void everyDayOfTheWeekBelongsToTheWeekThatStartsOnItsMonday() {
        for (int offset = 0; offset < 7; offset++) {
            final WeekWindow week = WeekWindow.containing(MONDAY.plusDays(offset));

            assertEquals(MONDAY, week.getStart());
            assertEquals(DayOfWeek.MONDAY, week.getStart().getDayOfWeek());
        }
    }

    @Test
    void theNextMondayStartsTheNextWeek() {
        assertEquals(MONDAY.plusWeeks(1), WeekWindow.containing(MONDAY.plusDays(7)).getStart());
    }

    @Test
    void movingForwardAndBackWorks() {
        assertEquals(MONDAY.plusWeeks(1), WEEK.next().getStart());
        assertEquals(MONDAY.minusWeeks(1), WEEK.previous().getStart());
        assertEquals(WEEK, WEEK.next().previous());
    }

    @Test
    void dayAtCountsFromMonday() {
        assertEquals(MONDAY, WEEK.dayAt(0));
        assertEquals(MONDAY.plusDays(6), WEEK.dayAt(6));
    }

    @Test
    void equalWeeksAreEqual() {
        assertEquals(WeekWindow.containing(MONDAY.plusDays(2)), WEEK);
        assertEquals(WeekWindow.containing(MONDAY.plusDays(2)).hashCode(), WEEK.hashCode());
        assertNotEquals(WEEK, WEEK.next());
    }

    @Test
    void anEventInsideTheWeekOverlaps() {
        assertTrue(WEEK.overlaps(at(MONDAY.plusDays(2), 9), at(MONDAY.plusDays(2), 10)));
    }

    @Test
    void anEventCrossingMidnightIntoTheWeekOverlaps() {
        assertTrue(WEEK.overlaps(at(MONDAY.minusDays(1), 23), at(MONDAY, 1)));
    }

    @Test
    void anEventCrossingMidnightOutOfTheWeekOverlaps() {
        assertTrue(WEEK.overlaps(at(MONDAY.plusDays(6), 23), at(MONDAY.plusDays(7), 1)));
    }

    @Test
    void anEventSpanningTheWholeWeekOverlaps() {
        assertTrue(WEEK.overlaps(at(MONDAY.minusDays(3), 9), at(MONDAY.plusDays(10), 9)));
    }

    @Test
    void anEventEndingExactlyWhenTheWeekStartsDoesNot() {
        assertFalse(WEEK.overlaps(at(MONDAY.minusDays(1), 22), at(MONDAY, 0)));
    }

    @Test
    void anEventStartingExactlyWhenTheWeekEndsDoesNot() {
        assertFalse(WEEK.overlaps(at(MONDAY.plusDays(7), 0), at(MONDAY.plusDays(7), 2)));
    }

    @Test
    void anEventInAnotherWeekDoesNot() {
        assertFalse(WEEK.overlaps(at(MONDAY.plusDays(20), 9), at(MONDAY.plusDays(20), 10)));
    }

    @Test
    void anEventWithinOneDayGivesOneBlockWithItsMinutes() {
        final List<DayBlock> blocks = WEEK.blocksFor(List.of(item(7, "Standup", at(MONDAY.plusDays(1), 9),
                at(MONDAY.plusDays(1), 10).plusMinutes(30))));

        assertEquals(1, blocks.size());
        assertEquals(7, blocks.get(0).getEventId());
        assertEquals("Standup", blocks.get(0).getName());
        assertEquals("label", blocks.get(0).getTimeLabel());
        assertEquals(1, blocks.get(0).getDayIndex());
        assertEquals(9 * 60, blocks.get(0).getStartMinute());
        assertEquals(10 * 60 + 30, blocks.get(0).getEndMinute());
    }

    @Test
    void anEventCrossingMidnightGivesOneBlockOnEachDay() {
        final List<DayBlock> blocks = WEEK.blocksFor(List.of(item(7, "Deploy", at(MONDAY.plusDays(2), 23),
                at(MONDAY.plusDays(3), 1))));

        assertEquals(2, blocks.size());
        assertEquals(2, blocks.get(0).getDayIndex());
        assertEquals(23 * 60, blocks.get(0).getStartMinute());
        assertEquals(WeekWindow.MINUTES_PER_DAY, blocks.get(0).getEndMinute());
        assertEquals(3, blocks.get(1).getDayIndex());
        assertEquals(0, blocks.get(1).getStartMinute());
        assertEquals(60, blocks.get(1).getEndMinute());
    }

    @Test
    void onlyThePartInsideTheWeekIsKept() {
        final List<DayBlock> blocks = WEEK.blocksFor(List.of(item(7, "Trip", at(MONDAY.minusDays(1), 22),
                at(MONDAY, 2))));

        assertEquals(1, blocks.size());
        assertEquals(0, blocks.get(0).getDayIndex());
        assertEquals(0, blocks.get(0).getStartMinute());
        assertEquals(120, blocks.get(0).getEndMinute());
    }

    @Test
    void anEventInAnotherWeekGivesNoBlocks() {
        assertTrue(WEEK.blocksFor(List.of(item(7, "Later", at(MONDAY.plusDays(14), 9),
                at(MONDAY.plusDays(14), 10)))).isEmpty());
    }

    @Test
    void theLabelNamesTheFirstAndLastDay() {
        assertEquals("Nov 23 - Nov 29, 2026", WEEK.getLabel());
    }

    @Test
    void theLabelShowsBothYearsWhenTheWeekCrossesNewYear() {
        assertEquals("Dec 28, 2026 - Jan 3, 2027", WeekWindow.containing(LocalDate.of(2026, 12, 31)).getLabel());
    }

    private static LocalDateTime at(LocalDate day, int hour) {
        return day.atTime(hour, 0);
    }

    private static CalendarEventItem item(int id, String name, LocalDateTime start, LocalDateTime end) {
        return new CalendarEventItem(id, name, start, end, "label");
    }
}
