package use_case.leave_calendar;

import use_case.DataAccessException;

/**
 * Saves the membership changes required to leave a shared calendar.
 */
public interface LeaveCalendarDataAccessInterface {

    /**
     * Removes the member from the calendar and its events in one atomic operation.
     * Deletes the calendar if the departing member was its last member.
     * A request from a user who is already absent leaves storage unchanged.
     *
     * @param calendarId the ID of the calendar to leave
     * @param userId the stored ID of the user leaving the calendar
     * @throws DataAccessException if storage cannot confirm the result
     */
    void leaveCalendar(int calendarId, int userId);

    /**
     * Leaves atomically and returns snapshots of authored events cancelled by the departure.
     *
     * @param calendarId calendar being left
     * @param userId departing member
     * @return cancelled events whose other attendees must be notified
     */
    default java.util.List<entity.Event> leaveAndReturnCancelled(int calendarId, int userId) {
        leaveCalendar(calendarId, userId);
        return java.util.List.of();
    }
}
