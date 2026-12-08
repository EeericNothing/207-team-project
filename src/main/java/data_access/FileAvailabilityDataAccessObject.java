package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONObject;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.set_availability.AvailabilityAccountDataAccessInterface;
import use_case.set_availability.SetAvailabilityDataAccessInterface;

/** Offline availability persistence, keyed by stable usernames rather than temporary demo IDs. */
public final class FileAvailabilityDataAccessObject
        implements SetAvailabilityDataAccessInterface, FilterAvailabilityDataAccessInterface {
    private final Path file;
    private final AvailabilityAccountDataAccessInterface users;
    private final CurrentUserDataAccessInterface session;
    private final InMemoryCalendarDataAccessObject calendars;

    /**
     * Connects a JSON file to the demo account and calendar repositories.
     *
     * @param file destination for free-time schedules
     * @param users account lookup
     * @param session current account
     * @param calendars demo calendar and attendance queries
     */
    public FileAvailabilityDataAccessObject(Path file, AvailabilityAccountDataAccessInterface users,
                                            CurrentUserDataAccessInterface session,
                                            InMemoryCalendarDataAccessObject calendars) {
        this.file = file.toAbsolutePath();
        this.users = users;
        this.session = session;
        this.calendars = calendars;
    }

    @Override
    public synchronized List<TimeSlot> getAvailability(int userId) {
        if (userId < 0) {
            return List.of();
        }
        try {
            final String name = username(userId);
            final JSONObject all = read();
            return all.has(name) ? AvailabilityJson.decode(all.getJSONArray(name)) : List.of();
        }
        catch (IOException | RuntimeException exception) {
            throw new DataAccessException("Stored availability could not be read.", exception);
        }
    }

    @Override
    public synchronized void saveAvailability(int userId, List<TimeSlot> slots) {
        Path pending = null;
        try {
            final String name = username(userId);
            final JSONObject all = read();
            // Reject a corrupt existing schedule rather than silently overwriting it.
            if (all.has(name)) {
                AvailabilityJson.decode(all.getJSONArray(name));
            }
            all.put(name, AvailabilityJson.encode(slots));
            Files.createDirectories(file.getParent());
            pending = Files.createTempFile(file.getParent(), "availability-", ".tmp");
            Files.writeString(pending, all.toString(2), StandardCharsets.UTF_8);
            // If atomic replacement is unsupported, report failure and retain the original.
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException | RuntimeException exception) {
            throw new DataAccessException("Availability could not be saved locally.", exception);
        }
        finally {
            if (pending != null) {
                try {
                    Files.deleteIfExists(pending);
                }
                catch (IOException exception) {
                    // Cleanup cannot change the outcome of a completed atomic replacement.
                }
            }
        }
    }

    @Override
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        return calendars == null ? List.of() : calendars.getAttendingEventTimes(userId);
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendars == null ? null : calendars.getCalendar(calendarId);
    }

    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        final Map<Integer, String> result = new LinkedHashMap<>();
        if (calendars != null) {
            result.putAll(calendars.getUsernames(userIds));
        }
        for (int userId : userIds) {
            if (!result.containsKey(userId)) {
                result.put(userId, username(userId));
            }
        }
        return result;
    }

    private JSONObject read() throws IOException {
        return Files.exists(file) ? new JSONObject(Files.readString(file, StandardCharsets.UTF_8)) : new JSONObject();
    }

    private String username(int userId) {
        final User current = session.getCurrentUser();
        final User account = current != null && current.getId() == userId ? current : users.getUserById(userId);
        if (account != null) {
            return account.getUsername();
        }
        final String name = calendars == null ? null : calendars.getUsernames(Set.of(userId)).get(userId);
        if (name == null) {
            throw new DataAccessException("Account not found.");
        }
        return name;
    }
}
