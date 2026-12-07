package interface_adapter.availability;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import use_case.availability.AvailabilityInputBoundary;
import use_case.availability.AvailabilityInputData;
import use_case.availability.AvailabilityOutputBoundary;

public class AvailabilityController {
    private final AvailabilityInputBoundary interactor;
    private final AvailabilityOutputBoundary presenter;

    public AvailabilityController(AvailabilityInputBoundary interactor, AvailabilityOutputBoundary presenter) {
        this.interactor = interactor;
        this.presenter = presenter;
    }
    public void load(String firstDay) {
        try {
            interactor.load(LocalDate.parse(firstDay));
        }
        catch (DateTimeParseException exception) {
            presenter.prepareFailView("Enter the first date as YYYY-MM-DD.");
        }
    }
    public void save(String firstDay, boolean[] selected, boolean confirmed) {
        try {
            interactor.save(new AvailabilityInputData(LocalDate.parse(firstDay), selected, confirmed));
        }
        catch (DateTimeParseException exception) {
            presenter.prepareFailView("Enter the first date as YYYY-MM-DD.");
        }
    }
}
