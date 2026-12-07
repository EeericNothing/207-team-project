package use_case;

import java.util.List;
import entity.SharedCalendar;
import entity.TimeSlot;

/** Scheduling reads and atomic availability replacement, independent of the storage technology. */
public interface SchedulingDataAccessInterface extends UserDirectory {
    List<TimeSlot> getAvailability(int userId);

    /** Replaces the complete list atomically. On failure the previously stored list stays intact. */
    void saveAvailability(int userId, List<TimeSlot> slots);

    SharedCalendar getCalendar(int calendarId);

    /** Includes all events the user attends, across calendars. */
    List<TimeSlot> getAttendingTimes(int userId);
}
