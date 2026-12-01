package data_access;

import org.json.JSONArray;
import org.json.JSONObject;

import use_case.DataAccessException;
import use_case.create_calendar.CreateCalendarDataAccessInterface;

/**
 * Creates shared calendars through a Supabase database function.
 */
public final class SupabaseCalendarDataAccessObject implements CreateCalendarDataAccessInterface {

    private final SupabaseClient client;

    /**
     * Creates a calendar store backed by the given Supabase project.
     *
     * @param client the client used to call the database function
     */
    public SupabaseCalendarDataAccessObject(SupabaseClient client) {
        this.client = client;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The create_shared_calendar function saves both records in one transaction
     * and returns one row containing a positive integer calendar_id.</p>
     */
    @Override
    public int createWithFirstMember(String name, String passwordHash, int creatorId) {
        if (creatorId <= 0) {
            throw new DataAccessException("Calendar creation requires a stored user ID.");
        }

        final JSONObject arguments = new JSONObject()
                .put("p_name", name)
                .put("p_password", passwordHash)
                .put("p_creator_id", creatorId);
        final JSONArray result = client.callFunction("create_shared_calendar", arguments);
        if (result.length() != 1 || result.optJSONObject(0) == null) {
            throw new DataAccessException("Supabase did not return exactly one created calendar row.");
        }

        final Object calendarId = result.getJSONObject(0).opt("calendar_id");
        if (!(calendarId instanceof Integer) || (Integer) calendarId <= 0) {
            throw new DataAccessException("Supabase did not return a valid created calendar ID.");
        }
        return (Integer) calendarId;
    }
}
