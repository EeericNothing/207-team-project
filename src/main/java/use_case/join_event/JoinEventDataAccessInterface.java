package use_case.join_event;

import entity.Event;

/**
 * What the join-event use case needs from storage.
 */
public interface JoinEventDataAccessInterface {

    /**
     * Finds an event.
     *
     * @param eventId the event's identifier
     * @return the event, or null if there is none
     */
    Event get(int eventId);

    /**
     * Stores the changed attendees of an event.
     *
     * @param event the event as it should now be stored
     */
    void update(Event event);
}
