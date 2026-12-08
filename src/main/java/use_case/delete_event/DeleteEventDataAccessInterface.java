package use_case.delete_event;

import entity.Event;

/**
 * What the delete-event use case needs from storage.
 */
public interface DeleteEventDataAccessInterface extends use_case.EventCancellationDataAccessInterface {

    /**
     * Finds an event.
     *
     * @param eventId the event's identifier
     * @return the event, or null if there is none
     */
    Event get(int eventId);

    /**
     * Removes an event, which frees its time for everyone attending it.
     *
     * @param eventId the event's identifier
     */
    void delete(int eventId);
}
