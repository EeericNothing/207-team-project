package use_case.delete_event;

/**
 * How the delete-event use case reports what happened.
 */
public interface DeleteEventOutputBoundary {

    /**
     * Reports that the event was deleted.
     *
     * @param outputData the event that is gone
     */
    void prepareSuccessView(DeleteEventOutputData outputData);

    /**
     * Reports that the event was not deleted.
     *
     * @param errorMessage why
     */
    void prepareFailView(String errorMessage);
}
