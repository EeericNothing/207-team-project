package use_case.filter_availability;

import java.util.List;
import java.util.Map;
import java.util.Set;

import entity.SharedCalendar;
import entity.TimeSlot;

/**
 * Read-only data access boundary for Use Case 15 (Filter Calendars to see user availability).
 */
public interface FilterAvailabilityDataAccessInterface {

    /**
     * Looks up a shared calendar by its ID.
     *
     * @param calendarId the calendar's ID
     * @return the calendar, or null if not found
     */
    SharedCalendar getCalendar(int calendarId);

    /**
     * Resolves display usernames for a set of member IDs.
     *
     * @param userIds the member IDs
     * @return map of user ID to username
     */
    Map<Integer, String> getUsernames(Set<Integer> userIds);

    /**
     * Reads a member's stored free-time intervals.
     *
     * @param userId the member's ID
     * @return stored availability intervals
     */
    List<TimeSlot> getAvailability(int userId);

    /**
     * Reads the scheduled times of events the member is attending.
     *
     * @param userId the member's ID
     * @return attended event time slots
     */
    List<TimeSlot> getAttendingEventTimes(int userId);
}
