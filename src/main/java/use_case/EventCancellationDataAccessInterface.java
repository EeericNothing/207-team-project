package use_case;

import entity.Event;

/** Cancellation storage shared by explicit deletion and an owner leaving their event. */
public interface EventCancellationDataAccessInterface {
    /**
     * Removes an event.
     *
     * @param eventId stored event ID
     */
    void delete(int eventId);

    /**
     * Confirms deletion and returns the attendee snapshot at the cancellation boundary.
     * Database adapters implement this as one transaction.
     *
     * @param event event whose author was checked by the use case
     * @param actorId current account
     * @return the cancelled event, including all attendees who must be notified
     */
    default Event cancel(Event event, int actorId) {
        delete(event.getId());
        return event;
    }
}
