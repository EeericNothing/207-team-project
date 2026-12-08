package use_case.filter_availability;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Computed heatmap data for Use Case 15 (Filter Calendars to see user availability).
 */
public final class FilterAvailabilityOutputData {

    private final int calendarId;
    private final LocalDate weekStart;
    private final Map<Integer, String> members;
    private final Set<Integer> selectedMemberIds;
    private final boolean onlyAllSelectedFree;
    private final int[] freeCounts;
    private final List<List<String>> freeMembersBySlot;

    /**
     * Creates the output payload describing the filtered availability heatmap.
     *
     * @param calendarId          the shared calendar ID
     * @param weekStart           first day of the 7-day heatmap
     * @param members             all calendar members (ID to display name)
     * @param selectedMemberIds   the filtered subset of member IDs
     * @param onlyAllSelectedFree whether the "everyone free" additional filter is active
     * @param freeCounts          per-slot count of free selected members
     * @param freeMembersBySlot   per-slot list of usernames of free selected members
     */
    public FilterAvailabilityOutputData(int calendarId, LocalDate weekStart, Map<Integer, String> members,
                                        Set<Integer> selectedMemberIds, boolean onlyAllSelectedFree,
                                        int[] freeCounts, List<List<String>> freeMembersBySlot) {
        this.calendarId = calendarId;
        this.weekStart = weekStart;
        this.members = Collections.unmodifiableMap(new LinkedHashMap<>(members));
        this.selectedMemberIds = Collections.unmodifiableSet(new TreeSet<>(selectedMemberIds));
        this.onlyAllSelectedFree = onlyAllSelectedFree;
        this.freeCounts = freeCounts.clone();
        final List<List<String>> copied = new ArrayList<>(freeMembersBySlot.size());
        for (List<String> names : freeMembersBySlot) {
            copied.add(Collections.unmodifiableList(new ArrayList<>(names)));
        }
        this.freeMembersBySlot = Collections.unmodifiableList(copied);
    }

    public int getCalendarId() {
        return calendarId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public Map<Integer, String> getMembers() {
        return members;
    }

    public Set<Integer> getSelectedMemberIds() {
        return selectedMemberIds;
    }

    public boolean isOnlyAllSelectedFree() {
        return onlyAllSelectedFree;
    }

    public int[] getFreeCounts() {
        return freeCounts.clone();
    }

    public List<List<String>> getFreeMembersBySlot() {
        return freeMembersBySlot;
    }
}
