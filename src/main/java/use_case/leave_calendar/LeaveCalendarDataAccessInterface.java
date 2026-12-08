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

}
