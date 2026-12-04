package use_case.modify_event;

/**
 * How the modify-event use case reports what happened.
 */
public interface ModifyEventOutputBoundary {

    /**
     * Reports that the event was changed.
     *
     * @param outputData the event as it now is
     */
    void prepareSuccessView(ModifyEventOutputData outputData);

    /**
     * Reports that the event was not changed.
     *
     * @param errorMessage why
     */
    void prepareFailView(String errorMessage);
}
