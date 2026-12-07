package use_case.filter_availability;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public class FilterAvailabilityOutputData {
    private final LocalDate firstDay;
    private final Map<Integer, String> members;
    private final Set<Integer> selectedIds;
    private final int[] freeCounts;

    public FilterAvailabilityOutputData(LocalDate firstDay, Map<Integer, String> members,
                                        Set<Integer> selectedIds, int[] freeCounts) {
        this.firstDay = firstDay;
        this.members = Collections.unmodifiableMap(new LinkedHashMap<>(members));
        this.selectedIds = Collections.unmodifiableSet(new HashSet<>(selectedIds));
        this.freeCounts = freeCounts.clone();
    }
    public LocalDate getFirstDay() {
        return firstDay;
    }
    public Map<Integer, String> getMembers() {
        return members;
    }
    public Set<Integer> getSelectedIds() {
        return selectedIds;
    }
    public int[] getFreeCounts() {
        return freeCounts.clone();
    }
}
