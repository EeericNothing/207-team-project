package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.notify_event.NotifyEventUserDataAccessInterface;
import use_case.set_availability.SetAvailabilityDataAccessInterface;

/**
 * Local JSON-backed availability store for demo/offline mode.
 *
 * <p>Stores each user's availability intervals keyed by username in a local JSON file so
 * availability persists across program restarts, while delegating shared calendars, member
 * names, and attended event times to {@link InMemoryCalendarDataAccessObject}.</p>
 */
public final class FileAvailabilityDataAccessObject implements SetAvailabilityDataAccessInterface,
        FilterAvailabilityDataAccessInterface {

    private final Path file;
    private final NotifyEventUserDataAccessInterface users;
    private final CurrentUserDataAccessInterface session;
    private final InMemoryCalendarDataAccessObject calendarStore;

    /**
     * Creates a local availability store backed by the given file and in-memory calendar store.
     *
     * @param file          path to the availability JSON file
     * @param users         user lookup by ID
     * @param session       supplies the currently logged-in user
     * @param calendarStore in-memory store holding shared calendars, usernames, and events
     */
    public FileAvailabilityDataAccessObject(Path file,
                                            NotifyEventUserDataAccessInterface users,
                                            CurrentUserDataAccessInterface session,
                                            InMemoryCalendarDataAccessObject calendarStore) {
        this.file = file.toAbsolutePath();
        this.users = users;
        this.session = session;
        this.calendarStore = calendarStore;
    }

    @Override
    public synchronized List<TimeSlot> getAvailability(int userId) {
        final String key = resolveUsername(userId);
        if (key == null) {
            return List.of();
        }
        try {
            return decode(readRoot().optJSONArray(key));
        }
        catch (IOException | JSONException | DateTimeParseException | IllegalArgumentException exception) {
            throw new DataAccessException("Stored availability could not be read.", exception);
        }
    }

    @Override
    public synchronized void saveAvailability(int userId, List<TimeSlot> slots) {
        final String key = resolveUsername(userId);
        if (key == null) {
            throw new DataAccessException("Account not found for user ID " + userId + ".");
        }
        Path temporary = null;
        try {
            final JSONObject root = readRoot();
            root.put(key, encode(slots));
            final Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
                temporary = Files.createTempFile(parent, "availability-", ".tmp");
            }
            else {
                temporary = Files.createTempFile("availability-", ".tmp");
            }
            Files.writeString(temporary, root.toString(2), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (IOException | JSONException exception) {
            throw new DataAccessException("Availability could not be saved locally.", exception);
        }
        finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                }
                catch (IOException ignored) {
                    // Best-effort cleanup of temp file.
                }
            }
        }
    }

    @Override
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        return calendarStore == null ? List.of() : calendarStore.getAttendingEventTimes(userId);
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendarStore == null ? null : calendarStore.getCalendar(calendarId);
    }

    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        final Map<Integer, String> names = new HashMap<>();
        if (calendarStore != null) {
            names.putAll(calendarStore.getUsernames(userIds));
        }
        for (int userId : userIds) {
            if (!names.containsKey(userId)) {
                final String username = resolveUsername(userId);
                if (username != null) {
                    names.put(userId, username);
                }
            }
        }
        return names;
    }

    private String resolveUsername(int userId) {
        final User current = session.getCurrentUser();
        if (current != null && current.getId() == userId) {
            return current.getUsername();
        }
        final User user = users.getUserById(userId);
        if (user != null) {
            return user.getUsername();
        }
        if (calendarStore != null) {
            return calendarStore.getUsernames(Set.of(userId)).get(userId);
        }
        return null;
    }

    private JSONObject readRoot() throws IOException {
        if (!Files.exists(file)) {
            return new JSONObject();
        }
        return new JSONObject(Files.readString(file, StandardCharsets.UTF_8));
    }

    static JSONArray encode(List<TimeSlot> slots) {
        final JSONArray array = new JSONArray();
        for (TimeSlot slot : slots) {
            array.put(new JSONObject()
                    .put("start", slot.getStart().toString())
                    .put("end", slot.getEnd().toString()));
        }
        return array;
    }

    static List<TimeSlot> decode(JSONArray array) {
        final List<TimeSlot> slots = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                final JSONObject obj = array.getJSONObject(i);
                slots.add(new TimeSlot(
                        LocalDateTime.parse(obj.getString("start")),
                        LocalDateTime.parse(obj.getString("end"))));
            }
        }
        return slots;
    }
}
