package data_access;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

import org.json.JSONObject;

import use_case.DataAccessException;
import use_case.notify_event.NotificationFailureLogInterface;
import use_case.notify_event.NotifyEventInputData;

/**
 * Appends failed Use Case 16 email notification attempts as JSON lines to a local log file.
 */
public final class FileNotificationFailureLog implements NotificationFailureLogInterface {

    private final Path logFile;

    /**
     * Creates a failure log writing to the given file path.
     *
     * @param logFile path to the JSONL log file
     */
    public FileNotificationFailureLog(Path logFile) {
        this.logFile = logFile.toAbsolutePath();
    }

    @Override
    public synchronized void recordFailure(NotifyEventInputData inputData, int attendeeId, String reason) {
        final JSONObject entry = new JSONObject()
                .put("timestamp", Instant.now().toString())
                .put("eventId", inputData.getEventId())
                .put("eventName", inputData.getEventName())
                .put("changeType", inputData.getChangeType().name())
                .put("actorUserId", inputData.getActorUserId())
                .put("attendeeId", attendeeId)
                .put("reason", reason);
        try {
            final Path parent = logFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(logFile, entry.toString() + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException exception) {
            throw new DataAccessException("Notification failure could not be logged.", exception);
        }
    }
}
