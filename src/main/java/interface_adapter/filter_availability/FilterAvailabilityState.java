package interface_adapter.filter_availability;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * View state holding the active Use Case 15 availability heatmap overlay on the calendar.
 */
public final class FilterAvailabilityState {

    private Integer calendarId;
    private LocalDate weekStart;
    private Map<Integer, String> members = Collections.emptyMap();
    private Set<Integer> selectedMemberIds = Collections.emptySet();
    private boolean onlyAllSelectedFree;
    private int[] freeCounts = new int[0];
    private List<List<String>> freeMembersBySlot = Collections.emptyList();
    private boolean active;
    private String errorMessage;

    public Integer getCalendarId() {
        return calendarId;
    }

    public void setCalendarId(Integer calendarId) {
        this.calendarId = calendarId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public void setWeekStart(LocalDate weekStart) {
        this.weekStart = weekStart;
    }

    public Map<Integer, String> getMembers() {
        return members;
    }

    public void setMembers(Map<Integer, String> members) {
        this.members = Collections.unmodifiableMap(new LinkedHashMap<>(members));
    }

    public Set<Integer> getSelectedMemberIds() {
        return selectedMemberIds;
    }

    public void setSelectedMemberIds(Set<Integer> selectedMemberIds) {
        this.selectedMemberIds = Collections.unmodifiableSet(new TreeSet<>(selectedMemberIds));
    }

    public boolean isOnlyAllSelectedFree() {
        return onlyAllSelectedFree;
    }

    public void setOnlyAllSelectedFree(boolean onlyAllSelectedFree) {
        this.onlyAllSelectedFree = onlyAllSelectedFree;
    }

    public int[] getFreeCounts() {
        return freeCounts.clone();
    }

    public void setFreeCounts(int[] freeCounts) {
        this.freeCounts = freeCounts.clone();
    }

    public List<List<String>> getFreeMembersBySlot() {
        return freeMembersBySlot;
    }

    public void setFreeMembersBySlot(List<List<String>> freeMembersBySlot) {
        final java.util.ArrayList<List<String>> copy = new java.util.ArrayList<>();
        for (List<String> names : freeMembersBySlot) {
            copy.add(List.copyOf(names));
        }
        this.freeMembersBySlot = List.copyOf(copy);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
