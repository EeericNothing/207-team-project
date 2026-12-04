package app;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import data_access.InMemoryCalendarDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;

/**
 * Sample calendar data, so the calendar screen can be run and demoed before real
 * calendars can be created or stored.
 *
 * <p>Accounts in the in-memory store are numbered from one in the order they are
 * created, so the first three accounts made in a demo session are members of the sample
 * calendar. This is temporary scaffolding, replaced once calendars come from storage.</p>
 */
final class DemoCalendarData {

    static final int CALENDAR_ID = 1;
    static final String CALENDAR_NAME = "Demo calendar";

    private static final int ALICE_ID = 1;
    private static final int BOB_ID = 2;
    private static final int CAROL_ID = 3;

    private static final int STANDUP_ID = 100;
    private static final int DESIGN_REVIEW_ID = 101;
    private static final int LATE_DEPLOY_ID = 102;
    private static final int LUNCH_ID = 103;

    private DemoCalendarData() {
    }

    /**
     * Builds the sample calendar for the week that contains the given day.
     *
     * <p>One event runs across midnight, so the screen is shown something awkward too.
     * The event ids are listed out of order on purpose: putting them in order is the
     * use case's job.</p>
     *
     * @param today any day in the week to fill with events
     * @return a store holding the sample calendar, its events and its members' names
     */
    static InMemoryCalendarDataAccessObject seed(LocalDate today) {
        final LocalDate monday = today.with(DayOfWeek.MONDAY);
        final User alice = new CommonUserFactory().createStored(ALICE_ID, "alice", "alice@example.com", "pw");

        final InMemoryCalendarDataAccessObject store = new InMemoryCalendarDataAccessObject();
        store.saveUsername(ALICE_ID, "alice");
        store.saveUsername(BOB_ID, "bob");
        store.saveUsername(CAROL_ID, "carol");

        store.saveEvent(event(STANDUP_ID, "Standup", alice, at(monday, 9, 0), at(monday, 9, 30)));
        store.saveEvent(event(DESIGN_REVIEW_ID, "Design review", alice,
                at(monday.plusDays(1), 14, 0), at(monday.plusDays(1), 15, 30)));
        store.saveEvent(event(LATE_DEPLOY_ID, "Late deploy", alice,
                at(monday.plusDays(2), 23, 0), at(monday.plusDays(3), 1, 0)));
        store.saveEvent(event(LUNCH_ID, "Team lunch", alice,
                at(monday.plusDays(4), 12, 0), at(monday.plusDays(4), 13, 0)));

        store.saveCalendar(new SharedCalendar(CALENDAR_ID, CALENDAR_NAME, "demo",
                Set.of(ALICE_ID, BOB_ID, CAROL_ID),
                new ArrayList<>(List.of(LUNCH_ID, STANDUP_ID, LATE_DEPLOY_ID, DESIGN_REVIEW_ID))));
        return store;
    }

    /**
     * Makes the given user a member of the sample calendar.
     *
     * <p>The sample calendar is seeded with three invented members, and a real account
     * is none of them, so without this the first thing a user sees after signing up is
     * a calendar they are refused. There is no screen yet for creating or joining a
     * calendar, so this stands in for one: everyone who logs in is let into the sample.
     * It goes when those screens arrive.</p>
     *
     * @param store the store holding the sample calendar
     * @param user  whoever just logged in
     */
    static void admit(InMemoryCalendarDataAccessObject store, User user) {
        final SharedCalendar calendar = store.getCalendar(CALENDAR_ID);
        if (calendar != null && !calendar.hasMember(user.getId())) {
            calendar.addMember(user.getId());
            store.saveUsername(user.getId(), user.getUsername());
        }
    }

    private static Event event(int id, String name, User author, LocalDateTime start, LocalDateTime end) {
        return new Event(id, name, "", new TimeSlot(start, end), author.getId());
    }

    private static LocalDateTime at(LocalDate day, int hour, int minute) {
        return LocalDateTime.of(day, LocalTime.of(hour, minute));
    }
}
