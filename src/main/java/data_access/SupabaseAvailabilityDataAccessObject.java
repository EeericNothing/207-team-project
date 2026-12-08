package data_access;

import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import entity.SharedCalendar;
import entity.TimeSlot;
import use_case.DataAccessException;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.set_availability.SetAvailabilityDataAccessInterface;

/**
 * Supabase-backed availability store for Use Cases 4 and 15.
 *
 * <p>Persists each user's free-time slots in the {@code users.availability} JSONB column and
 * delegates calendar, member-name, and event-attendance queries to
 * {@link SupabaseCalendarDataAccessObject}.</p>
 */
public final class SupabaseAvailabilityDataAccessObject implements SetAvailabilityDataAccessInterface,
        FilterAvailabilityDataAccessInterface {

    private static final String USERS_TABLE = "users";
    private static final String ID_COLUMN = "id";
    private static final String AVAILABILITY_COLUMN = "availability";

    private final SupabaseClient client;
    private final SupabaseCalendarDataAccessObject calendarStore;

    /**
     * Creates a Supabase-backed availability data access object.
     *
     * @param client        the Supabase REST client
     * @param calendarStore the Supabase calendar and event store
     */
    public SupabaseAvailabilityDataAccessObject(SupabaseClient client,
                                                SupabaseCalendarDataAccessObject calendarStore) {
        this.client = client;
        this.calendarStore = calendarStore;
    }

    @Override
    public List<TimeSlot> getAvailability(int userId) {
        try {
            final JSONArray rows = client.selectWhereEquals(
                    USERS_TABLE, ID_COLUMN, Integer.toString(userId), AVAILABILITY_COLUMN);
            if (rows.isEmpty() || !rows.getJSONObject(0).has(AVAILABILITY_COLUMN)) {
                throw new DataAccessException("User availability column was not found in Supabase.");
            }
            return FileAvailabilityDataAccessObject.decode(rows.getJSONObject(0).optJSONArray(AVAILABILITY_COLUMN));
        }
        catch (JSONException | DateTimeParseException | IllegalArgumentException exception) {
            throw new DataAccessException("Stored availability could not be parsed.", exception);
        }
    }

    @Override
    public void saveAvailability(int userId, List<TimeSlot> slots) {
        if (userId <= 0) {
            throw new DataAccessException("A stored user ID is required to save availability.");
        }
        final JSONObject changes = new JSONObject()
                .put(AVAILABILITY_COLUMN, FileAvailabilityDataAccessObject.encode(slots));
        final JSONArray updated = client.updateWhereEqualsReturning(
                USERS_TABLE, ID_COLUMN, Integer.toString(userId), changes);
        if (updated.length() != 1) {
            throw new DataAccessException("Availability update did not affect exactly one user row.");
        }
    }

    @Override
    public List<TimeSlot> getAttendingEventTimes(int userId) {
        return calendarStore.getAttendingEventTimes(userId);
    }

    @Override
    public SharedCalendar getCalendar(int calendarId) {
        return calendarStore.getCalendar(calendarId);
    }

    @Override
    public Map<Integer, String> getUsernames(Set<Integer> userIds) {
        return calendarStore.getUsernames(userIds);
    }
}
