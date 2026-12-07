package use_case.notify_event;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Immutable snapshot of an event change or cancellation for Use Case 16.
 */
public final class NotifyEventInputData {

    /** Type of event update that triggers attendee notifications. */
    public enum ChangeType {
        DETAILS_CHANGED,
        CANCELLED
    }

    private final int eventId;
    private final String eventName;
    private final int actorUserId;
    private final Set<Integer> attendeeIds;
    private final ChangeType changeType;

    /**
     * Creates a notification request from a confirmed event update or cancellation.
     *
     * @param eventId     the event's ID
     * @param eventName   the event's name
     * @param actorUserId the ID of the user who made the change (excluded from notification)
     * @param attendeeIds snapshot of attendee IDs (copied defensively)
     * @param changeType  whether details changed or the event was cancelled
     */
    public NotifyEventInputData(int eventId, String eventName, int actorUserId,
                                Set<Integer> attendeeIds, ChangeType changeType) {
        this.eventId = eventId;
        this.eventName = eventName == null ? "" : eventName;
        this.actorUserId = actorUserId;
        this.attendeeIds = attendeeIds == null
                ? Collections.emptySet() : Collections.unmodifiableSet(new TreeSet<>(attendeeIds));
        this.changeType = changeType;
    }

    public int getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public int getActorUserId() {
        return actorUserId;
    }

    public Set<Integer> getAttendeeIds() {
        return attendeeIds;
    }

    public ChangeType getChangeType() {
        return changeType;
    }
}
