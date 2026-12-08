package use_case.notify_event;

/**
 * Output boundary for Use Case 16 (Notify When Event Details Change).
 */
public interface NotifyEventOutputBoundary {

    /**
     * Reports the notification outcome to the presentation layer.
     *
     * @param outputData counts of sent notifications and any recorded failures
     */
    void present(NotifyEventOutputData outputData);
}
