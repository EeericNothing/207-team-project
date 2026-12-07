package use_case.availability;

public interface AvailabilityOutputBoundary {
    void prepareSuccessView(AvailabilityOutputData response);
    void prepareFailView(String message);
    void prepareConflictView(String message);
}
