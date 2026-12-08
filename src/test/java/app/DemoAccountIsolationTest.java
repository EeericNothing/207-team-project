package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Set;

import org.junit.jupiter.api.Test;

import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.Event;
import entity.User;

/** Real account IDs must never inherit the sample users' event ownership or names. */
class DemoAccountIsolationTest {
    @Test
    void theFirstThreeSignupsAreIndependentOfTheThreeSampleMembers() {
        final InMemoryCalendarDataAccessObject calendars = DemoCalendarData.seed(LocalDate.of(2026, 12, 7));
        final InMemoryUserDataAccessObject accounts = new InMemoryUserDataAccessObject();
        for (int index = 1; index <= 3; index++) {
            final User user = accounts.save(new User(0, "real" + index, "pw", "real" + index + "@example.com",
                    new ArrayList<>()));
            DemoCalendarData.admit(calendars, user);
            assertEquals(index, user.getId());
            assertEquals(user.getUsername(), calendars.getUsernames(Set.of(user.getId())).get(user.getId()));
            assertTrue(calendars.getCalendar(DemoCalendarData.CALENDAR_ID).hasMember(user.getId()));
            assertTrue(calendars.getEventsForAttendee(user.getId()).isEmpty());
            for (Event event : calendars.getEvents(calendars.getCalendar(DemoCalendarData.CALENDAR_ID).getEventIDs())) {
                assertFalse(event.isAuthor(user));
            }
        }
    }
}
