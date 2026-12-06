package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.json.JSONArray;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/** Checks the requests the client builds, against a throwaway local server. */
class SupabaseClientTest {

    private HttpServer server;
    private SupabaseClient client;
    private volatile String requestedPath;
    private volatile String requestedQuery;
    private volatile String apiKeySent;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestedPath = exchange.getRequestURI().getRawPath();
            requestedQuery = exchange.getRequestURI().getRawQuery();
            apiKeySent = exchange.getRequestHeaders().getFirst("apikey");
            final byte[] body = "[{\"id\":1}]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new SupabaseClient("http://127.0.0.1:" + server.getAddress().getPort(), "test-key");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void selectWhereEqualsStillAsksForEveryColumn() {
        final JSONArray rows = client.selectWhereEquals("users", "username", "alice");

        assertEquals(1, rows.length());
        assertEquals("/rest/v1/users", requestedPath);
        assertEquals("username=eq.alice&select=*", requestedQuery);
        assertEquals("test-key", apiKeySent);
    }

    @Test
    void selectWhereEqualsCanChooseColumns() {
        client.selectWhereEquals("users", "username", "alice", "id,username");

        assertEquals("username=eq.alice&select=id%2Cusername", requestedQuery);
    }

    @Test
    void selectWhereInSendsOneInListAndTheChosenColumns() {
        client.selectWhereIn("events", "id", List.of(3, 5, 8), "id,name");

        assertEquals("/rest/v1/events", requestedPath);
        assertEquals("id=in.%283%2C5%2C8%29&select=id%2Cname", requestedQuery);
        assertEquals("test-key", apiKeySent);
    }
}
