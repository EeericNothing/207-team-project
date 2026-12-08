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
import use_case.notify_event.EmailServiceInterface;

/**
 * Sends plain-text event notification emails through the Resend HTTP API (Use Case 16).
 */
public final class ResendEmailService implements EmailServiceInterface {

    private static final String ENDPOINT = "https://api.resend.com/emails";
    private static final MediaType JSON_TYPE = MediaType.parse("application/json");
    private static final int TIMEOUT_SECONDS = 15;

    private final String apiKey;
    private final String fromAddress;
    private final OkHttpClient httpClient;

    /**
     * Creates an email service configured with a Resend API key and verified sender address.
     *
     * @param apiKey      the Resend API key
     * @param fromAddress the verified sender email address
     */
    public ResendEmailService(String apiKey, String fromAddress) {
        this.apiKey = apiKey;
        this.fromAddress = fromAddress;
        this.httpClient = new OkHttpClient.Builder()
                .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void sendEmail(String toEmail, String subject, String body) {
        if (apiKey == null || apiKey.isBlank() || fromAddress == null || fromAddress.isBlank()) {
            throw new DataAccessException("Email service is not configured.");
        }
        final JSONObject payload = new JSONObject()
                .put("from", fromAddress)
                .put("to", new JSONArray().put(toEmail))
                .put("subject", subject)
                .put("text", body);
        final Request request = new Request.Builder()
                .url(ENDPOINT)
                .header("Authorization", "Bearer " + apiKey)
                .post(RequestBody.create(payload.toString(), JSON_TYPE))
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new DataAccessException("Email service rejected request with status " + response.code() + ".");
            }
        }
        catch (IOException exception) {
            throw new DataAccessException("Email service could not be reached.", exception);
        }
    }
}
