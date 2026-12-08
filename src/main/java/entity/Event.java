package entity;

import java.util.HashSet;
import java.util.Set;

public class Event {
    public static final int UNSAVED_ID = 0;

    private final int id;
    private String eventName;
    private String eventDescription;
    private TimeSlot time;
    private final int authorID;
    private final Set<Integer> attendeeIDs;

    /**
     * Creates a new event whose only attendee is its author.
     *
     * @param id               the identifier, or {@link #UNSAVED_ID}
     * @param eventName        the name
     * @param eventDescription the description, which may be empty
     * @param time             when it takes place
     * @param authorID         ID ofthe User who is creating it
     */

    public Event(int id, String eventName, String eventDescription, TimeSlot time,
                 int authorID) {
        this(id, eventName, eventDescription, time, authorID, Set.of(authorID));
    }

    private Event(int id, String eventName, String eventDescription, TimeSlot time,
                  int authorID, Set<Integer> attendeeIDs) {
        this.id = id;
        this.eventName = eventName;
        this.eventDescription = eventDescription;
        this.time = time;
        this.authorID = authorID;
        this.attendeeIDs = new HashSet<>(attendeeIDs);
    }

    /** Returns a copy of this event with the identifier assigned by storage. */
    public Event withId(int assignedId) {
        return new Event(assignedId, eventName, eventDescription, time, authorID, attendeeIDs);
    }

    public int getId() {
        return id;
    }

    public String getEventName() {
        return eventName;
    }

    public String getEventDescription() {
        return eventDescription;
    }

    public TimeSlot getTime() {
        return time;
    }

    public int getAuthorID() {
        return authorID;
    }

    public boolean isAuthor(User author) {
        return authorID == author.getId();
    }

    public Set<Integer> getAttendeeIDs() {
        return Set.copyOf(attendeeIDs);
    }

    /**
     * Replaces the attendee set with the identifiers returned by persistent storage.
     *
     * @param attendeeIds identifiers of the people attending
     */
    public void replaceAttendees(Set<Integer> attendeeIds) {
        attendeeIDs.clear();
        attendeeIDs.addAll(attendeeIds);
    }

    public boolean isAttending(User user) {
        return attendeeIDs.contains(user.getId());
    }

    public void joinEvent(User attendee) {
        this.attendeeIDs.add(attendee.getId());
    }

    public void leaveEvent(User attendee) {
        this.attendeeIDs.remove(attendee.getId());
    }

    public void modifyEvent(String name, String description, TimeSlot time) {
        this.eventName = name;
        this.eventDescription = description;
        this.time = time;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Event && ((Event) other).id == id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}
