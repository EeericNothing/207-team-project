package use_case.modify_event;

import entity.Event;

/**
 * What the modify-event use case needs from storage.
 */
public interface ModifyEventDataAccessInterface {

    /**
     * Finds an event.
     *
     * @param eventId the event's identifier
     * @return the event, or null if there is none
     */
    Event get(int eventId);

    /**
     * Stores the changed details of an event.
     *
     * @param event the event as it should now be stored
     */
    void update(Event event);

    /**
     * Saves only event details and returns the current attendee snapshot for notifications.
     *
     * @param event changed details
     * @param actorId current account
     * @return the confirmed event
     */
    default Event updateDetails(Event event, int actorId) {
        update(event);
        return event;
    }
}
