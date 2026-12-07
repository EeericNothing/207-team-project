package interface_adapter.notify_event;

import java.util.HashSet;
import entity.Event;
import use_case.notify_event.EventNotificationInputBoundary;
import use_case.notify_event.EventNotificationInputData;

/** Adapter for event editing/deletion use cases. Capture, commit the event write, then notify. */
public class EventNotificationController {
    private final EventNotificationInputBoundary interactor;

    public EventNotificationController(EventNotificationInputBoundary interactor) {
        this.interactor = interactor;
    }
    public EventNotificationInputData snapshot(Event event, int actorId, EventNotificationInputData.Change change) {
        return new EventNotificationInputData(event.getId(), event.getEventName(), actorId,
                new HashSet<>(event.getAttendeeIDs()), change);
    }
    public void execute(EventNotificationInputData snapshot) {
        interactor.execute(snapshot);
    }
}
