package use_case.add_event;

/**
 * How the add-event use case reports what happened.
 */
public interface AddEventOutputBoundary {

    /**
     * Reports that the event was added.
     *
     * @param outputData the event that now exists
     */
    void prepareSuccessView(AddEventOutputData outputData);

    /**
     * Reports that nothing was added.
     *
     * @param errorMessage why
     */
    void prepareFailView(String errorMessage);
}
