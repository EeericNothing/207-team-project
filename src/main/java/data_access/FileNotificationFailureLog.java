package data_access;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

import org.json.JSONObject;

import use_case.DataAccessException;
import use_case.notify_event.NotificationFailureLogInterface;
import use_case.notify_event.NotifyEventInputData;

/** Appends and flushes one JSON record for each attendee who could not be notified. */
public final class FileNotificationFailureLog implements NotificationFailureLogInterface {
    private final Path destination;

    /**
     * Creates a failure recorder.
     *
     * @param destination local JSON Lines file
     */
    public FileNotificationFailureLog(Path destination) {
        this.destination = destination.toAbsolutePath();
    }

    @Override
    public synchronized void recordFailure(NotifyEventInputData change, int attendee, String reason) {
        final JSONObject record = new JSONObject().put("timestamp", Instant.now().toString())
                .put("eventId", change.getEventId()).put("eventName", change.getEventName())
                .put("changeType", change.getChangeType().name()).put("actorUserId", change.getActorUserId())
                .put("attendeeId", attendee).put("reason", reason);
        final ByteBuffer bytes = StandardCharsets.UTF_8.encode(record + System.lineSeparator());
        try {
            Files.createDirectories(destination.getParent());
            try (FileChannel channel = FileChannel.open(destination, StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE, StandardOpenOption.APPEND);
                    FileLock lock = channel.lock()) {
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
        }
        catch (IOException | RuntimeException exception) {
            throw new DataAccessException("Notification failure could not be recorded.", exception);
        }
    }
}
