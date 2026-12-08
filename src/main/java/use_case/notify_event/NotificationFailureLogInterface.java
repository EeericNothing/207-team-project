package use_case.notify_event;

/**
 * Failure record boundary for Use Case 16 (Extensions 5a and 5b: records attendees who could not be notified).
 */
public interface NotificationFailureLogInterface {

    /**
     * Records a failed notification attempt for one attendee.
     *
     * @param inputData  the event change that triggered notification
     * @param attendeeId the attendee who could not be notified
     * @param reason     the reason delivery failed
     */
    void recordFailure(NotifyEventInputData inputData, int attendeeId, String reason);
}
