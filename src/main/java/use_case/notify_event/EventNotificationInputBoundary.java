package use_case.notify_event;

public interface EventNotificationInputBoundary {
    /** Called only after the event write has succeeded; cancellation uses the pre-deletion snapshot. */
    void execute(EventNotificationInputData request);
}
