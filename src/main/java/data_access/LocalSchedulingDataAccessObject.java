package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import entity.CommonUserFactory;
import entity.Event;
import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.SchedulingDataAccessInterface;
import use_case.UserDirectory;

/** Local availability persistence; calendar/event reads delegate to the calendar store when present. */
public class LocalSchedulingDataAccessObject implements SchedulingDataAccessInterface {
    private final Path file;
    private final UserDirectory users;
    private final CurrentUserDataAccessInterface session;
    private final InMemoryCalendarDataAccessObject calendarStore;

    public LocalSchedulingDataAccessObject(Path file, UserDirectory users, CurrentUserDataAccessInterface session) {
        this(file, users, session, null);
    }

    public LocalSchedulingDataAccessObject(Path file, UserDirectory users,
                                           CurrentUserDataAccessInterface session,
                                           InMemoryCalendarDataAccessObject calendarStore) {
        this.file = file.toAbsolutePath();
        this.users = users;
        this.session = session;
        this.calendarStore = calendarStore;
    }

    @Override
    public User getById(int userId) {
        final User user = users.getById(userId);
        if (user != null) {
            return user;
        }
        if (calendarStore != null) {
            final Map<Integer, String> names = calendarStore.getUsernames(Set.of(userId));
            final String username = names.get(userId);
            if (username != null) {
                return new CommonUserFactory().createStored(userId, username, "", "");
            }
        }
        return null;
    }

    @Override
    public synchronized List<TimeSlot> getAvailability(int userId) {
        final User user = requireUser(userId);
        try {
            return decode(read().optJSONArray(user.getUsername()));
        }
        catch (IOException | RuntimeException exception) {
            throw new DataAccessException("Stored availability could not be read.", exception);
        }
    }

    @Override
    public synchronized void saveAvailability(int userId, List<TimeSlot> slots) {
        final User user = requireUser(userId);
        Path temporary = null;
        try {
            final JSONObject stored = read();
            stored.put(user.getUsername(), encode(slots));
            Files.createDirectories(file.getParent());
            temporary = Files.createTempFile(file.getParent(), "availability-", ".tmp");
            Files.writeString(temporary, stored.toString(), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (IOException | JSONException exception) {
            throw new DataAccessException("Availability could not be saved.", exception);
        }
        finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                }
                catch (IOException ignored) {
                    // An unused temporary file does not affect the committed availability.
                }
            }
        }
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        if (calendarStore != null) {
            final SharedCalendar stored = calendarStore.getCalendar(calendarId);
            if (stored != null) {
                return stored;
            }
        }
        final User current = session.getCurrentUser();
        if (current != null) {
            for (SharedCalendar calendar : current.getCalendars()) {
                if (calendar.getCalendarId() == calendarId) {
                    return calendar;
                }
            }
        }
        return null;
    }

    @Override
    public List<TimeSlot> getAttendingTimes(int userId) {
        final Set<TimeSlot> result = new LinkedHashSet<>();
        if (calendarStore != null) {
            result.addAll(calendarStore.getAttendingTimes(userId));
        }
        for (Event event : requireUser(userId).getAttendingEvents()) {
            if (event.getTime() == null) {
                throw new DataAccessException("An attended event has no scheduled time.");
            }
            result.add(event.getTime());
        }
        return new ArrayList<>(result);
    }

    private User requireUser(int userId) {
        final User current = session.getCurrentUser();
        final User user = current != null && current.getId() == userId ? current : getById(userId);
        if (user == null) {
            throw new DataAccessException("Account not found.");
        }
        return user;
    }

    private JSONObject read() throws IOException {
        return Files.exists(file) ? new JSONObject(Files.readString(file, StandardCharsets.UTF_8)) : new JSONObject();
    }

    static JSONArray encode(List<TimeSlot> slots) {
        final JSONArray result = new JSONArray();
        for (TimeSlot slot : slots) {
            result.put(new JSONObject().put("start", slot.getStart().toString()).put("end", slot.getEnd().toString()));
        }
        return result;
    }

    static List<TimeSlot> decode(JSONArray array) {
        final List<TimeSlot> result = new ArrayList<>();
        if (array != null) {
            for (int index = 0; index < array.length(); index++) {
                final JSONObject slot = array.getJSONObject(index);
                result.add(new TimeSlot(LocalDateTime.parse(slot.getString("start")),
                        LocalDateTime.parse(slot.getString("end"))));
            }
        }
        return result;
    }
}
