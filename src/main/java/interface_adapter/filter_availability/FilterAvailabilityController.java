package interface_adapter.filter_availability;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import use_case.filter_availability.FilterAvailabilityInputBoundary;
import use_case.filter_availability.FilterAvailabilityInputData;
import use_case.filter_availability.FilterAvailabilityOutputBoundary;

public class FilterAvailabilityController {
    private final FilterAvailabilityInputBoundary interactor;
    private final FilterAvailabilityOutputBoundary presenter;

    public FilterAvailabilityController(FilterAvailabilityInputBoundary interactor,
                                         FilterAvailabilityOutputBoundary presenter) {
        this.interactor = interactor;
        this.presenter = presenter;
    }
    public void execute(String calendarId, String firstDay, Set<Integer> ids) {
        try {
            interactor.execute(new FilterAvailabilityInputData(Integer.parseInt(calendarId.trim()),
                    LocalDate.parse(firstDay), ids));
        }
        catch (DateTimeParseException exception) {
            presenter.prepareFailView("Enter the first date as YYYY-MM-DD.");
        }
        catch (NumberFormatException exception) {
            presenter.prepareFailView("Enter a numeric calendar ID.");
        }
    }
}
