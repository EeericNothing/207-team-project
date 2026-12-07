package use_case.notify_event;

public interface NotificationFailureDataAccessInterface {
    void record(EventNotificationInputData event, int attendeeId, String reason);
}
