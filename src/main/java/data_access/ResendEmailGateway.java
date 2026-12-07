package data_access;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import use_case.DataAccessException;
import use_case.notify_event.EmailGateway;

/** Sends one private, plain-text email per attendee through the Resend API. */
public class ResendEmailGateway implements EmailGateway {
    private final String apiKey;
    private final String from;
    private final OkHttpClient client = new OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build();

    public ResendEmailGateway(String apiKey, String from) {
        this.apiKey = apiKey;
        this.from = from;
    }

    @Override
    public void send(String address, String subject, String text) {
        if (apiKey == null || apiKey.isBlank() || from == null || from.isBlank()) {
            throw new DataAccessException("Email service is not configured.");
        }
        final JSONObject body = new JSONObject().put("from", from).put("to", new JSONArray().put(address))
                .put("subject", subject).put("text", text);
        final Request request = new Request.Builder().url("https://api.resend.com/emails")
                .header("Authorization", "Bearer " + apiKey)
                .post(RequestBody.create(body.toString(), MediaType.parse("application/json"))).build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new DataAccessException("Email service rejected the notification (" + response.code() + ").");
            }
        }
        catch (IOException exception) {
            throw new DataAccessException("Email service could not be reached.", exception);
        }
    }
}
