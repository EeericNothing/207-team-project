package use_case.join_event;

/**
 * How the join-event use case reports what happened.
 */
public interface JoinEventOutputBoundary {

    /**
     * Reports that the user joined.
     *
     * @param outputData the event that was joined
     */
    void prepareSuccessView(JoinEventOutputData outputData);

    /**
     * Reports that the user did not join.
     *
     * @param errorMessage why
     */
    void prepareFailView(String errorMessage);
}
