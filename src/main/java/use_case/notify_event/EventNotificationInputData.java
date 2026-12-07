package use_case.notify_event;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** A snapshot survives event deletion and never keeps a mutable attendee list. */
public class EventNotificationInputData {
    public enum Change {
        DETAILS_CHANGED, CANCELLED
    }
    private final int eventId;
    private final String eventName;
    private final int actorId;
    private final Set<Integer> attendeeIds;
    private final Change change;

    public EventNotificationInputData(int eventId, String eventName, int actorId,
                                      Set<Integer> attendeeIds, Change change) {
        if (eventName == null || change == null || attendeeIds == null) {
            throw new IllegalArgumentException("A notification needs an event snapshot and a change type.");
        }
        this.eventId = eventId;
        this.eventName = eventName;
        this.actorId = actorId;
        this.attendeeIds = Collections.unmodifiableSet(new HashSet<>(attendeeIds));
        this.change = change;
    }
    public int getEventId() {
        return eventId;
    }
    public String getEventName() {
        return eventName;
    }
    public int getActorId() {
        return actorId;
    }
    public Set<Integer> getAttendeeIds() {
        return attendeeIds;
    }
    public Change getChange() {
        return change;
    }
}
