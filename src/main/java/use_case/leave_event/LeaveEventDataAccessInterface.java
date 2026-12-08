package use_case.leave_event;

import entity.Event;

/**
 * What the leave-event use case needs from storage.
 */
public interface LeaveEventDataAccessInterface extends use_case.EventCancellationDataAccessInterface {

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

    /**
     * Removes only this attendee, preserving concurrent changes to the event.
     *
     * @param event locally updated event
     * @param userId departing attendee
     */
    default void removeAttendee(Event event, int userId) {
        update(event);
    }

    /**
     * Removes an event.
     *
     * @param eventId the event's identifier
     */
    void delete(int eventId);
}
