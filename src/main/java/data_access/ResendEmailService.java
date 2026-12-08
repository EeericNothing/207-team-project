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
import okhttp3.ResponseBody;
import use_case.DataAccessException;
import use_case.notify_event.EmailServiceInterface;

/** Plain-text email adapter. A successful call means Resend accepted the message. */
public final class ResendEmailService implements EmailServiceInterface {
    private static final String ENDPOINT = "https://api.resend.com/emails";
    private static final MediaType JSON = MediaType.parse("application/json");
    private final String key;
    private final String sender;
    private final OkHttpClient transport;

    /**
     * Creates a bounded-time transport from optional local configuration.
     *
     * @param key Resend API key
     * @param sender verified sender address
     */
    public ResendEmailService(String key, String sender) {
        this(key, sender, new OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build());
    }

    ResendEmailService(String key, String sender, OkHttpClient transport) {
        this.key = key;
        this.sender = sender;
        this.transport = transport;
    }

    @Override
    public void sendEmail(String recipient, String subject, String text) {
        if (key == null || key.isBlank() || sender == null || sender.isBlank()) {
            throw new DataAccessException("Email service is not configured.");
        }
        final JSONObject payload = new JSONObject().put("from", sender)
                .put("to", new JSONArray().put(recipient)).put("subject", subject).put("text", text);
        final Request request = new Request.Builder().url(ENDPOINT)
                .header("Authorization", "Bearer " + key)
                .post(RequestBody.create(payload.toString(), JSON)).build();
        try (Response response = transport.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new DataAccessException("Email service rejected the message (HTTP " + response.code() + ").");
            }
            final ResponseBody body = response.body();
            if (body == null || new JSONObject(body.string()).getString("id").isBlank()) {
                throw new DataAccessException("Email service did not acknowledge the message.");
            }
        }
        catch (IOException | RuntimeException exception) {
            throw new DataAccessException("Email could not be confirmed by the service.", exception);
        }
    }
}
