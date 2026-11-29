package view.week_grid;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import interface_adapter.view_calendar.CalendarEventItem;

/**
 * One week, Monday to Sunday: which days it holds, how to move to the next or the
 * previous one, and which parts of which events fall inside it.
 *
 * <p>Pure date arithmetic, with no Swing, so the rules about weeks and midnight can be
 * tested without a screen. A week never changes; moving returns another week.</p>
 */
public final class WeekWindow {

    public static final int DAYS = 7;
    public static final int MINUTES_PER_DAY = 24 * 60;

    private static final DateTimeFormatter MONTH_AND_DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_DAY_YEAR =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final String RANGE_SEPARATOR = " - ";

    private final LocalDate monday;

    private WeekWindow(LocalDate monday) {
        this.monday = monday;
    }

    /**
     * Returns the week that holds the given day.
     *
     * @param day any day
     * @return the Monday-to-Sunday week it belongs to
     */
    public static WeekWindow containing(LocalDate day) {
        return new WeekWindow(day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    public WeekWindow next() {
        return new WeekWindow(monday.plusWeeks(1));
    }

    public WeekWindow previous() {
        return new WeekWindow(monday.minusWeeks(1));
    }

    /**
     * Returns the Monday that starts this week.
     *
     * @return the first day
     */
    public LocalDate getStart() {
        return monday;
    }

    /**
     * Returns the day at a position in the week.
     *
     * @param index 0 for Monday up to 6 for Sunday
     * @return that day
     */
    public LocalDate dayAt(int index) {
        return monday.plusDays(index);
    }

    /**
     * Says whether any part of a span of time falls inside this week.
     *
     * <p>A span that ends exactly when the week starts, or starts exactly when it ends,
     * does not touch it.</p>
     *
     * @param start when the span starts
     * @param end   when the span ends
     * @return true if the span and this week share any time
     */
    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return start.isBefore(monday.plusWeeks(1).atStartOfDay()) && end.isAfter(monday.atStartOfDay());
    }

    /**
     * Cuts events into the pieces that fall on each day of this week.
     *
     * <p>An event that crosses midnight gives one piece per day, and the part of an event
     * that lies outside this week is dropped.</p>
     *
     * @param items the events to cut up, in the order they should appear
     * @return the pieces, event by event and then day by day
     */
    public List<DayBlock> blocksFor(List<CalendarEventItem> items) {
        final List<DayBlock> blocks = new ArrayList<>();
        for (CalendarEventItem item : items) {
            for (int dayIndex = 0; dayIndex < DAYS; dayIndex++) {
                final LocalDateTime dayStart = dayAt(dayIndex).atStartOfDay();
                final LocalDateTime pieceStart = max(item.getStart(), dayStart);
                final LocalDateTime pieceEnd = min(item.getEnd(), dayStart.plusDays(1));
                if (pieceStart.isBefore(pieceEnd)) {
                    blocks.add(new DayBlock(item.getEventId(), item.getName(), item.getTimeLabel(), dayIndex,
                            (int) Duration.between(dayStart, pieceStart).toMinutes(),
                            (int) Duration.between(dayStart, pieceEnd).toMinutes()));
                }
            }
        }
        return blocks;
    }

    /**
     * Writes the week out for the user, such as "Nov 23 - Nov 29, 2026".
     *
     * @return the label
     */
    public String getLabel() {
        final LocalDate sunday = dayAt(DAYS - 1);
        final String label;
        if (monday.getYear() == sunday.getYear()) {
            label = MONTH_AND_DAY.format(monday) + RANGE_SEPARATOR + MONTH_DAY_YEAR.format(sunday);
        }
        else {
            label = MONTH_DAY_YEAR.format(monday) + RANGE_SEPARATOR + MONTH_DAY_YEAR.format(sunday);
        }
        return label;
    }

    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WeekWindow && ((WeekWindow) other).monday.equals(monday);
    }

    @Override
    public int hashCode() {
        return Objects.hash(monday);
    }
}
