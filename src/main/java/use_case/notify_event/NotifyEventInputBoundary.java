package use_case.notify_event;

/**
 * Input boundary for Use Case 16 (Notify When Event Details Change).
 */
public interface NotifyEventInputBoundary {

    /**
     * Emails all attendees other than the actor about a confirmed event change or cancellation.
     *
     * @param inputData immutable snapshot of the change and attendees
     */
    void execute(NotifyEventInputData inputData);
}
