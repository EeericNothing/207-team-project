package use_case;

import java.time.LocalDateTime;

import data_access.InMemoryEventDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import entity.CommonUserFactory;
import entity.Event;
import entity.TimeSlot;
import entity.User;

/**
 * Shared set-up for the event use case tests.
 */
public final class EventFixtures {

    public static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 10, 0);
    public static final LocalDateTime END = LocalDateTime.of(2026, 12, 1, 11, 0);
    public static final int CALENDAR_ID = 1;

    private EventFixtures() {
    }

    /**
     * Creates a stored user.
     *
     * @param id       the identifier
     * @param username the username
     * @return the user
     */
    public static User user(int id, String username) {
        return new CommonUserFactory().createStored(id, username, username + "@example.com", "password");
    }

    /**
     * Logs a user in on a fresh in-memory user store.
     *
     * @param user who is logged in, or null for nobody
     * @return the store
     */
    public static InMemoryUserDataAccessObject loggedInAs(User user) {
        final InMemoryUserDataAccessObject users = new InMemoryUserDataAccessObject();
        users.setCurrentUser(user);
        return users;
    }

    /**
     * Stores an event created by the given author.
     *
     * @param events the store
     * @param author who created it
     * @return the stored event
     */
    public static Event eventBy(InMemoryEventDataAccessObject events, User author) {
        return events.save(new Event(Event.UNSAVED_ID, "Study", "Chapter 3",
                new TimeSlot(START, END), author.getId()), CALENDAR_ID);
    }

    /**
     * A store that cannot write to an existing event, as when the service is unreachable.
     *
     * @return the store
     */
    public static InMemoryEventDataAccessObject storeThatCannotUpdate() {
        return new InMemoryEventDataAccessObject() {
            @Override
            public void update(Event event) {
                throw new DataAccessException("down");
            }
        };
    }
}
