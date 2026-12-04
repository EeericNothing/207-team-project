package use_case.add_event;

/**
 * How the outside world asks for an event to be added.
 */
public interface AddEventInputBoundary {

    /**
     * Adds an event on behalf of the current user.
     *
     * @param inputData what the user filled in
     */
    void execute(AddEventInputData inputData);
}
