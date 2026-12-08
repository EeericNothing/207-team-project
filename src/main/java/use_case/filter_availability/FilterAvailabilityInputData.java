package use_case.filter_availability;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Input data for Use Case 15 (Filter Calendars to see user availability).
 */
public final class FilterAvailabilityInputData {

    private final int calendarId;
    private final LocalDate weekStart;
    private final Set<Integer> selectedMemberIds;
    private final boolean onlyAllSelectedFree;

    /**
     * Creates a filter request for a shared calendar and week.
     *
     * @param calendarId          the shared calendar ID
     * @param weekStart           Monday (or first day) of the displayed 7-day period
     * @param selectedMemberIds   chosen member IDs, or null to default to all members
     * @param onlyAllSelectedFree additional filter (Extension 2a): show only slots where all selected members are free
     */
    public FilterAvailabilityInputData(int calendarId, LocalDate weekStart,
                                       Set<Integer> selectedMemberIds, boolean onlyAllSelectedFree) {
        this.calendarId = calendarId;
        this.weekStart = weekStart;
        this.selectedMemberIds = selectedMemberIds == null
                ? null : Collections.unmodifiableSet(new TreeSet<>(selectedMemberIds));
        this.onlyAllSelectedFree = onlyAllSelectedFree;
    }

    public int getCalendarId() {
        return calendarId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public Set<Integer> getSelectedMemberIds() {
        return selectedMemberIds;
    }

    public boolean isOnlyAllSelectedFree() {
        return onlyAllSelectedFree;
    }
}
