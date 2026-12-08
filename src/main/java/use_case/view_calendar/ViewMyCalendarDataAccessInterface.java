package use_case.view_calendar;

import java.util.List;

import entity.Event;

/**
 * What opening My Calendar needs from storage, and nothing more.
 *
 * <p>It only reads, so viewing My Calendar can never change stored data. It may throw
 * {@link use_case.DataAccessException} when storage cannot be reached.</p>
 */
public interface ViewMyCalendarDataAccessInterface {

    /**
     * Returns every event the user is going to: the ones they created, which list their author
     * as an attendee from the start, and the ones they joined.
     *
     * @param userId the user's id
     * @return the events, in no particular order
     */
    List<Event> getEventsForAttendee(int userId);
}
