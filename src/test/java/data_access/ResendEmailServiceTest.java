package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import use_case.DataAccessException;

/** Exercises HTTP requests through interceptors without opening a socket or sending an email. */
class ResendEmailServiceTest {
    @Test
    void sendsAnIndividualPlainTextMessageAndRequiresAcceptanceId() {
        final OkHttpClient transport = new OkHttpClient.Builder().addInterceptor(chain -> {
            assertEquals("https://api.resend.com/emails", chain.request().url().toString());
            assertEquals("Bearer test-key", chain.request().header("Authorization"));
            assertEquals("POST", chain.request().method());
            final Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            final JSONObject payload = new JSONObject(buffer.readUtf8());
            assertEquals("guest@example.com", payload.getJSONArray("to").getString(0));
            assertEquals(1, payload.getJSONArray("to").length());
            assertEquals("Overlap <team@example.com>", payload.getString("from"));
            assertEquals("Changed", payload.getString("subject"));
            assertEquals("Check the app.", payload.getString("text"));
            return response(chain.request(), 200, "{\"id\":\"accepted\"}");
        }).build();
        new ResendEmailService("test-key", "Overlap <team@example.com>", transport)
                .sendEmail("guest@example.com", "Changed", "Check the app.");
    }

    @Test
    void rejectsProviderErrorsAndMalformedAcknowledgements() {
        for (String body : new String[]{"{}", "{\"id\":\"\"}", "not json"}) {
            final OkHttpClient transport = new OkHttpClient.Builder()
                    .addInterceptor(chain -> response(chain.request(), 200, body)).build();
            assertThrows(DataAccessException.class, () -> new ResendEmailService("key", "from", transport)
                    .sendEmail("guest@example.com", "subject", "body"));
        }
        final OkHttpClient rejected = new OkHttpClient.Builder()
                .addInterceptor(chain -> response(chain.request(), 429, "{}")).build();
        assertThrows(DataAccessException.class, () -> new ResendEmailService("key", "from", rejected)
                .sendEmail("guest@example.com", "subject", "body"));
    }

    @Test
    void networkFailureIsReportedToTheUseCase() {
        final OkHttpClient unavailable = new OkHttpClient.Builder().addInterceptor(chain -> {
            throw new IOException("offline");
        }).build();
        assertThrows(DataAccessException.class, () -> new ResendEmailService("key", "from", unavailable)
                .sendEmail("guest@example.com", "subject", "body"));
    }

    private static Response response(okhttp3.Request request, int code, String body) {
        return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
                .body(ResponseBody.create(body, MediaType.parse("application/json"))).build();
    }
}
