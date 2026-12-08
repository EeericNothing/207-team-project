package data_access;

import java.io.IOException;
import java.util.Collection;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import use_case.DataAccessException;

/**
 * Talks to one Supabase project over its REST interface.
 *
 * <p>Everything this program knows about HTTP, JSON bodies and API keys is here. A
 * data access object asks for rows and sends rows; it never builds a request. Nothing
 * above the data access layer knows this class exists.</p>
 */
public class SupabaseClient {

    private static final MediaType JSON_TYPE = MediaType.parse("application/json");
    private static final String REST_PATH = "rest/v1";
    private static final int FIRST_ERROR_CODE = 300;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .callTimeout(15, java.util.concurrent.TimeUnit.SECONDS).build();
    private final String baseUrl;
    private final String apiKey;
    private final String restPath;

    /**
     * Creates a client for one project.
     *
     * @param baseUrl the project URL, for example https://abcdef.supabase.co
     * @param apiKey  the publishable key for that project
     */
    public SupabaseClient(String baseUrl, String apiKey) {
        this(baseUrl, apiKey, REST_PATH);
    }

    SupabaseClient(String baseUrl, String apiKey, String restPath) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.restPath = restPath;
    }

    /**
     * Returns the rows of a table whose column equals the given value.
     *
     * @param table  the table to read
     * @param column the column to match on
     * @param value  the value it must equal
     * @return the matching rows, which may be empty
     */
    public JSONArray selectWhereEquals(String table, String column, String value) {
        return selectWhereEquals(table, column, value, "*");
    }

    /**
     * Returns the chosen columns of the rows of a table whose column equals the given value.
     *
     * <p>Asking only for the columns that are needed keeps secrets such as password
     * hashes out of reads that have no use for them. A column may also be a PostgREST
     * embed such as {@code calendar_memberships(user_id)}, which brings in related rows.</p>
     *
     * @param table   the table to read
     * @param column  the column to match on
     * @param value   the value it must equal
     * @param columns the PostgREST select list, for example {@code id,username}
     * @return the matching rows, which may be empty
     */
    public JSONArray selectWhereEquals(String table, String column, String value, String columns) {
        final HttpUrl url = tableUrl(table)
                .addQueryParameter(column, "eq." + value)
                .addQueryParameter("select", columns)
                .build();
        return readArray(getRequest(url));
    }

    /**
     * Returns the chosen columns of the rows of a table whose column is one of the given values.
     *
     * <p>This is one request however many values there are, which is the point: a
     * calendar's events or members are read in one round trip, not one per id.</p>
     *
     * @param table   the table to read
     * @param column  the column to match on
     * @param values  the values it may equal
     * @param columns the PostgREST select list, for example {@code id,username}
     * @return the matching rows, which may be empty
     */
    public JSONArray selectWhereIn(String table, String column, Collection<?> values, String columns) {
        final StringBuilder list = new StringBuilder("in.(");
        boolean first = true;
        for (Object value : values) {
            if (!first) {
                list.append(',');
            }
            list.append(value);
            first = false;
        }
        list.append(')');

        final HttpUrl url = tableUrl(table)
                .addQueryParameter(column, list.toString())
                .addQueryParameter("select", columns)
                .build();
        return readArray(getRequest(url));
    }

    private Request getRequest(HttpUrl url) {
        return new Request.Builder()
                .url(url)
                .get()
                .header("apikey", apiKey)
                .build();
    }

    /**
     * Adds a row to a table and returns it as it was stored.
     *
     * <p>The stored row is worth having back, because it carries what the database
     * filled in rather than the caller: the identifier above all. Asking for it is
     * what the Prefer header does; without it the server answers with an empty body
     * and the identifier it just assigned is lost.</p>
     *
     * @param table the table to write to
     * @param row   the row to add
     * @return the row as stored, including the columns the database filled in
     */
    public JSONArray insert(String table, JSONObject row) {
        final Request request = new Request.Builder()
                .url(tableUrl(table).build())
                .post(RequestBody.create(row.toString(), JSON_TYPE))
                .header("apikey", apiKey)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .build();

        return readArray(request);
    }

    /**
     * Calls a database function that returns rows.
     *
     * @param function the database function name
     * @param arguments the JSON object keyed by the function's parameter names
     * @return the rows returned by the function
     * @throws DataAccessException if the call fails or the response is not an array
     */
    public JSONArray callFunction(String function, JSONObject arguments) {
        final Request request = new Request.Builder()
                .url(restUrl().addPathSegment("rpc").addPathSegment(function).build())
                .post(RequestBody.create(arguments.toString(), JSON_TYPE))
                .header("apikey", apiKey)
                .build();

        return readArray(request);
    }


    /**
     * Updates rows matching a column value.
     *
     * @param table table to update
     * @param column filter column
     * @param value filter value
     * @param changes columns and values to update
     */
    public void updateWhereEquals(String table, String column, String value, JSONObject changes) {
        final HttpUrl url = tableUrl(table).addQueryParameter(column, "eq." + value).build();
        final Request request = new Request.Builder()
                .url(url)
                .patch(RequestBody.create(changes.toString(), JSON_TYPE))
                .header("apikey", apiKey)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .build();
        send(request);
    }

    /**
     * Updates rows matching a column value and returns the updated rows as stored.
     *
     * @param table   table to update
     * @param column  filter column
     * @param value   filter value
     * @param changes columns and values to update
     * @return the updated rows returned by PostgREST
     */
    public JSONArray updateWhereEqualsReturning(String table, String column, String value, JSONObject changes) {
        final HttpUrl url = tableUrl(table).addQueryParameter(column, "eq." + value).build();
        final Request request = new Request.Builder()
                .url(url)
                .patch(RequestBody.create(changes.toString(), JSON_TYPE))
                .header("apikey", apiKey)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .build();
        return readArray(request);
    }

    /**
     * Deletes rows matching a column value.
     *
     * @param table table to delete from
     * @param column filter column
     * @param value filter value
     */
    public void deleteWhereEquals(String table, String column, String value) {
        final HttpUrl url = tableUrl(table).addQueryParameter(column, "eq." + value).build();
        final Request request = new Request.Builder()
                .url(url)
                .delete()
                .header("apikey", apiKey)
                .header("Prefer", "return=minimal")
                .build();
        send(request);
    }

    /**
     * Calls a database function whose result is intentionally ignored (for example,
     * a function declared RETURNS void).
     *
     * @param function function name
     * @param arguments named function arguments
     */
    public void callFunctionNoContent(String function, JSONObject arguments) {
        final Request request = new Request.Builder()
                .url(restUrl().addPathSegment("rpc").addPathSegment(function).build())
                .post(RequestBody.create(arguments.toString(), JSON_TYPE))
                .header("apikey", apiKey)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .build();
        send(request);
    }

    private HttpUrl.Builder tableUrl(String table) {
        return restUrl().addPathSegment(table);
    }

    private HttpUrl.Builder restUrl() {
        final HttpUrl parsed = HttpUrl.parse(baseUrl);
        if (parsed == null) {
            throw new DataAccessException("The Supabase URL in config.properties is not a URL: " + baseUrl);
        }
        return parsed.newBuilder().addPathSegments(restPath);
    }

    /**
     * Sends a request and returns its body, failing if the server refused it.
     *
     * @param request the request to send
     * @return the body of the response
     */
    private String send(Request request) {
        try (Response response = httpClient.newCall(request).execute()) {
            final String body;
            if (response.body() == null) {
                body = "";
            }
            else {
                body = response.body().string();
            }

            if (response.code() >= FIRST_ERROR_CODE) {
                throw new DataAccessException(
                        "Supabase answered " + response.code() + " for " + request.method()
                                + " " + request.url().encodedPath() + ": " + body);
            }
            return body;
        }
        catch (IOException exception) {
            throw new DataAccessException("Supabase could not be reached.", exception);
        }
    }

    private JSONArray readArray(Request request) {
        final String body = send(request);
        try {
            return new JSONArray(body);
        }
        catch (JSONException exception) {
            throw new DataAccessException("Supabase answered with something that is not a list of rows.", exception);
        }
    }
}
