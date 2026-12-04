package use_case.view_calendar;

import java.util.List;

import entity.SharedCalendar;

/**
 * What the calendar sidebar needs from storage: the calendars a user belongs to.
 *
 * <p>It is kept apart from {@link ViewCalendarDataAccessInterface} because opening one
 * calendar and listing a user's calendars are different questions, and a class that asks
 * only one of them should not have to depend on the other. It only reads, and may throw
 * {@link use_case.DataAccessException} when storage cannot be reached.</p>
 */
public interface MemberCalendarsDataAccessInterface {

    /**
     * Returns the calendars the given user is a member of.
     *
     * @param userId the user's id
     * @return the calendars, in no particular order; empty if the user belongs to none
     */
    List<SharedCalendar> getCalendarsForMember(int userId);
}
