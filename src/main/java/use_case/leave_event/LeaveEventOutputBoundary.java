package use_case.leave_event;

/**
 * How the leave-event use case reports what happened.
 */
public interface LeaveEventOutputBoundary {

    /**
     * Reports that the user left.
     *
     * @param outputData what happened to the event
     */
    void prepareSuccessView(LeaveEventOutputData outputData);

    /**
     * Reports that the user did not leave.
     *
     * @param errorMessage why
     */
    void prepareFailView(String errorMessage);
}
