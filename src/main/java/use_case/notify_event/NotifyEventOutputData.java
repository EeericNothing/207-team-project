package use_case.notify_event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Outcome of a Use Case 16 notification pass.
 */
public final class NotifyEventOutputData {

    private final int notifiedCount;
    private final Map<Integer, String> failedAttendees;
    private final boolean allFailuresRecorded;

    /**
     * Creates a notification outcome summary.
     *
     * @param notifiedCount       number of attendees successfully emailed
     * @param failedAttendees     map of attendee ID to failure reason
     * @param allFailuresRecorded true if every failure was persisted to the failure log
     */
    public NotifyEventOutputData(int notifiedCount, Map<Integer, String> failedAttendees,
                                 boolean allFailuresRecorded) {
        this.notifiedCount = notifiedCount;
        this.failedAttendees = Collections.unmodifiableMap(new LinkedHashMap<>(failedAttendees));
        this.allFailuresRecorded = allFailuresRecorded;
    }

    public int getNotifiedCount() {
        return notifiedCount;
    }

    public Map<Integer, String> getFailedAttendees() {
        return failedAttendees;
    }

    public boolean isAllFailuresRecorded() {
        return allFailuresRecorded;
    }
}
