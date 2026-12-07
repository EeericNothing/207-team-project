package use_case.filter_availability;

public interface FilterAvailabilityOutputBoundary {
    void prepareSuccessView(FilterAvailabilityOutputData response);
    void prepareFailView(String message);
}
