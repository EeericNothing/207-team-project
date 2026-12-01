package use_case.join_calendar;

import use_case.DataAccessException;

/**
 * Checks shared calendar credentials and saves membership for a join request.
 */
public interface JoinCalendarDataAccessInterface {

    /**
     * Checks the credentials and saves the membership as one atomic operation.
     * A matching request for an existing member succeeds without creating a duplicate.
     *
     * @param calendarId the ID of the calendar to join
     * @param passwordHash the submitted password in the same form used by calendar storage
     * @param userId the stored ID of the user requesting membership
     * @return true if the credentials match and the user is a member after the operation
     * @throws DataAccessException if storage cannot confirm the result
     */
    boolean joinIfCredentialsMatch(int calendarId, String passwordHash, int userId);
}
