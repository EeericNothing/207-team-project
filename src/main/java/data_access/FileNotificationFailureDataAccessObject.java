package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import org.json.JSONObject;
import use_case.DataAccessException;
import use_case.notify_event.EventNotificationInputData;
import use_case.notify_event.NotificationFailureDataAccessInterface;

/** Append-only journal: one record per attendee whose notification attempt failed. */
public class FileNotificationFailureDataAccessObject implements NotificationFailureDataAccessInterface {
    private final Path file;

    public FileNotificationFailureDataAccessObject(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public synchronized void record(EventNotificationInputData event, int attendeeId, String reason) {
        final JSONObject row = new JSONObject().put("timestamp", Instant.now().toString())
                .put("eventId", event.getEventId()).put("change", event.getChange().name())
                .put("attendeeId", attendeeId).put("reason", reason);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, row + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException exception) {
            throw new DataAccessException("Notification failure could not be recorded.", exception);
        }
    }
}
