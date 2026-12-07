package interface_adapter.filter_availability;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import use_case.availability.AvailabilityWeek;

public class FilterAvailabilityState {
    private String firstDay = "";
    private Map<Integer, String> members = Collections.emptyMap();
    private Set<Integer> selectedIds = Collections.emptySet();
    private int[] counts = new int[AvailabilityWeek.SLOT_COUNT];
    private String message = "Choose a shared calendar and load its members.";
    private int revision;
    private boolean valid;

    public String getFirstDay() {
        return firstDay;
    }
    public void setFirstDay(String firstDay) {
        this.firstDay = firstDay;
    }
    public Map<Integer, String> getMembers() {
        return members;
    }
    public void setMembers(Map<Integer, String> members) {
        this.members = Map.copyOf(members);
    }
    public Set<Integer> getSelectedIds() {
        return selectedIds;
    }
    public void setSelectedIds(Set<Integer> selectedIds) {
        this.selectedIds = Set.copyOf(selectedIds);
    }
    public int[] getCounts() {
        return counts.clone();
    }
    public void setCounts(int[] counts) {
        this.counts = counts.clone();
    }
    public String getMessage() {
        return message;
    }
    public void setMessage(String message) {
        this.message = message;
    }
    public int getRevision() {
        return revision;
    }
    public void advanceRevision() {
        revision++;
    }
    public boolean isValid() {
        return valid;
    }
    public void setValid(boolean valid) {
        this.valid = valid;
    }
}
