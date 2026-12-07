package interface_adapter.notify_event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * View state reporting the outcome of the most recent Use Case 16 notification pass.
 */
public final class NotifyEventState {

    private int notifiedCount;
    private Map<Integer, String> failedAttendees = Collections.emptyMap();
    private boolean allFailuresRecorded = true;
    private String summaryMessage = "";

    public int getNotifiedCount() {
        return notifiedCount;
    }

    public void setNotifiedCount(int notifiedCount) {
        this.notifiedCount = notifiedCount;
    }

    public Map<Integer, String> getFailedAttendees() {
        return failedAttendees;
    }

    public void setFailedAttendees(Map<Integer, String> failedAttendees) {
        this.failedAttendees = Collections.unmodifiableMap(new LinkedHashMap<>(failedAttendees));
    }

    public boolean isAllFailuresRecorded() {
        return allFailuresRecorded;
    }

    public void setAllFailuresRecorded(boolean allFailuresRecorded) {
        this.allFailuresRecorded = allFailuresRecorded;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }

    public void setSummaryMessage(String summaryMessage) {
        this.summaryMessage = summaryMessage;
    }
}
