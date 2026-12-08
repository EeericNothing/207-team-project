package use_case.view_event;

/**
 * Opens one event (Use Case 13, Event View).
 *
 * <p>The controller calls this. It only reads, so viewing an event never changes it.</p>
 */
public interface ViewEventInputBoundary {

    /**
     * Loads the event and hands the result to the output boundary.
     *
     * @param inputData which event to open
     */
    void execute(ViewEventInputData inputData);
}
