package use_case.add_event;

import entity.Event;

/**
 * What the add-event use case needs from storage.
 */
public interface AddEventDataAccessInterface {

    /**
     * Stores a new event on a calendar.
     *
     * @param event      the event to store, still carrying {@link Event#UNSAVED_ID}
     * @param calendarId the calendar it belongs to
     * @return the event as stored, with the identifier storage assigned
     */
    Event save(Event event, int calendarId);
}
