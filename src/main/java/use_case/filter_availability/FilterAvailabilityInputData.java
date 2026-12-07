package use_case.filter_availability;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

public class FilterAvailabilityInputData {
    private final int calendarId;
    private final LocalDate firstDay;
    private final Set<Integer> memberIds;

    /** Null selects all members on first opening; an empty set explicitly selects nobody. */
    public FilterAvailabilityInputData(int calendarId, LocalDate firstDay, Set<Integer> memberIds) {
        if (firstDay == null) {
            throw new IllegalArgumentException("Choose a week.");
        }
        this.calendarId = calendarId;
        this.firstDay = firstDay;
        this.memberIds = memberIds == null ? null : new HashSet<>(memberIds);
    }
    public int getCalendarId() {
        return calendarId;
    }
    public LocalDate getFirstDay() {
        return firstDay;
    }
    public Set<Integer> getMemberIds() {
        return memberIds == null ? null : new HashSet<>(memberIds);
    }
}
