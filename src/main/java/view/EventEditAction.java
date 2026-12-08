package view;

import java.time.LocalDateTime;

/**
 * What the event dialog does when the author saves changes to an event.
 *
 * <p>The view only collects what the author chose; whatever is handed in decides what saving
 * means. The Modify Event controller's {@code execute} method fits this shape.</p>
 */
@FunctionalInterface
public interface EventEditAction {

    /**
     * Saves the author's changes.
     *
     * @param eventId     the event being edited
     * @param name        the name typed
     * @param description the description typed
     * @param start       the start chosen
     * @param end         the end chosen
     */
    void save(int eventId, String name, String description, LocalDateTime start, LocalDateTime end);
}