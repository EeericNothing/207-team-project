package use_case.set_availability;

import java.util.List;

import entity.TimeSlot;

/**
 * Persistence boundary for Use Case 4 (Set Up Own Availability).
 */
public interface SetAvailabilityDataAccessInterface {

    /**
     * Reads the stored free-time intervals for a user.
     *
     * @param userId the user's identifier
     * @return the user's stored availability intervals
     */
    List<TimeSlot> getAvailability(int userId);

    /**
     * Atomically replaces the user's stored availability intervals.
     *
     * @param userId the user's identifier
     * @param slots  the complete updated availability list
     */
    void saveAvailability(int userId, List<TimeSlot> slots);

    /**
     * Returns the scheduled times of events the user is attending, so conflicts can be flagged.
     *
     * @param userId the user's identifier
     * @return time slots of attended events
     */
    List<TimeSlot> getAttendingEventTimes(int userId);
}
