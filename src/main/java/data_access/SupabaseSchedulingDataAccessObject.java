package data_access;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import entity.SharedCalendar;
import entity.TimeSlot;
import entity.User;
import use_case.DataAccessException;
import use_case.SchedulingDataAccessInterface;
import use_case.UserDirectory;

/** Stores availability on the users row and delegates calendar/event reads to Supabase calendar storage. */
public class SupabaseSchedulingDataAccessObject implements SchedulingDataAccessInterface {
    private final SupabaseClient client;
    private final SchedulingDataAccessInterface context;
    private final UserDirectory users;
    private final SupabaseCalendarDataAccessObject calendarStore;

    public SupabaseSchedulingDataAccessObject(SupabaseClient client, SchedulingDataAccessInterface context) {
        this.client = client;
        this.context = context;
        this.users = null;
        this.calendarStore = null;
    }

    public SupabaseSchedulingDataAccessObject(SupabaseClient client, UserDirectory users,
                                              SupabaseCalendarDataAccessObject calendarStore) {
        this.client = client;
        this.context = null;
        this.users = users;
        this.calendarStore = calendarStore;
    }

    @Override
    public List<TimeSlot> getAvailability(int userId) {
        try {
            final JSONArray rows = client.selectWhereEquals("users", "id", Integer.toString(userId));
            if (rows.isEmpty() || !rows.getJSONObject(0).has("availability")) {
                throw new DataAccessException("Account or availability column not found.");
            }
            return LocalSchedulingDataAccessObject.decode(rows.getJSONObject(0).getJSONArray("availability"));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Availability could not be read.", exception);
        }
    }

    @Override
    public void saveAvailability(int userId, List<TimeSlot> slots) {
        if (userId <= 0) {
            throw new DataAccessException("A stored account ID is required.");
        }
        final JSONArray rows = client.updateWhereEqualsReturning("users", "id", Integer.toString(userId),
                new JSONObject().put("availability", LocalSchedulingDataAccessObject.encode(slots)));
        if (rows.length() != 1) {
            throw new DataAccessException("Availability update did not identify exactly one account.");
        }
    }

    @Override
    public User getById(int userId) {
        return users != null ? users.getById(userId) : context.getById(userId);
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendarStore != null ? calendarStore.getCalendar(calendarId) : context.getCalendar(calendarId);
    }

    @Override
    public List<TimeSlot> getAttendingTimes(int userId) {
        return calendarStore != null ? calendarStore.getAttendingTimes(userId) : context.getAttendingTimes(userId);
    }
}
