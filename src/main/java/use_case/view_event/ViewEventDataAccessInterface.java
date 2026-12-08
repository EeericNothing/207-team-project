package use_case.view_event;

import java.util.Map;
import java.util.Set;

import entity.Event;
import entity.SharedCalendar;

/**
 * What opening an event needs from storage, and nothing more.
 *
 * <p>Every method only reads, so viewing an event can never change stored data. Any
 * method may throw {@link use_case.DataAccessException} when storage cannot be
 * reached.</p>
 */
public interface ViewEventDataAccessInterface {

    /**
     * Returns the event with the given id.
     *
     * @param eventId the event's id
     * @return the event, or null if there is none with that id
     */
    Event getEvent(int eventId);

    /**
     * Returns the calendar with the given id.
     *
     * @param calendarId the calendar's id
     * @return the calendar, or null if there is none with that id
     */
    SharedCalendar getCalendar(int calendarId);

    /**
     * Returns the usernames of the given users. Ids with no stored user are left out.
     *
     * @param userIds the ids to look up
     * @return each found id mapped to its username
     */
    Map<Integer, String> getUsernames(Set<Integer> userIds);
}
