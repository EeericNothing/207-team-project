package data_access;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

import entity.SharedCalendar;
import entity.TimeSlot;
import use_case.DataAccessException;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.set_availability.SetAvailabilityDataAccessInterface;

/** Stores free intervals in users.availability and reads attendance across all calendars. */
public final class SupabaseAvailabilityDataAccessObject
        implements SetAvailabilityDataAccessInterface, FilterAvailabilityDataAccessInterface {
    private final SupabaseClient client;
    private final SupabaseCalendarDataAccessObject calendars;

    /**
     * Creates the availability adapter.
     *
     * @param client configured Supabase transport
     * @param calendars shared calendar and attendance adapter
     */
    public SupabaseAvailabilityDataAccessObject(SupabaseClient client,
                                                SupabaseCalendarDataAccessObject calendars) {
        this.client = client;
        this.calendars = calendars;
    }

    @Override
    public List<TimeSlot> getAvailability(int userId) {
        requireStoredUser(userId);
        try {
            final JSONArray rows = client.selectWhereEquals("users", "id", Integer.toString(userId), "availability");
            if (rows.length() != 1) {
                throw new DataAccessException("The availability account was not found.");
            }
            return AvailabilityJson.decode(rows.getJSONObject(0).getJSONArray("availability"));
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Stored availability could not be read.", exception);
        }
    }

    @Override
    public void saveAvailability(int userId, List<TimeSlot> slots) {
        requireStoredUser(userId);
        try {
            final JSONObject change = new JSONObject().put("availability", AvailabilityJson.encode(slots));
            final JSONArray rows = client.updateWhereEqualsReturning("users", "id", Integer.toString(userId), change);
            if (rows.length() != 1) {
                throw new DataAccessException("Availability update did not affect exactly one account.");
            }
        }
        catch (RuntimeException exception) {
            throw new DataAccessException("Availability could not be saved.", exception);
        }
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendars.getCalendar(calendarId);
    }

    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        return calendars.getUsernames(userIds);
    }

    @Override
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        return calendars.getAttendingEventTimes(userId);
    }

    private static void requireStoredUser(int userId) {
        if (userId <= 0) {
            throw new DataAccessException("A stored account is required.");
        }
    }
}
