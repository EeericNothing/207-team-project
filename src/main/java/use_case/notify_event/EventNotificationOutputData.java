package use_case.notify_event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class EventNotificationOutputData {
    private final int sentCount;
    private final Map<Integer, String> failures;
    private final boolean failuresRecorded;

    public EventNotificationOutputData(int sentCount, Map<Integer, String> failures, boolean failuresRecorded) {
        this.sentCount = sentCount;
        this.failures = Collections.unmodifiableMap(new LinkedHashMap<>(failures));
        this.failuresRecorded = failuresRecorded;
    }
    public int getSentCount() {
        return sentCount;
    }
    public Map<Integer, String> getFailures() {
        return failures;
    }
    public boolean isFailuresRecorded() {
        return failuresRecorded;
    }
}
