package interface_adapter.create_calendar;

import use_case.create_calendar.CreateCalendarInputBoundary;
import use_case.create_calendar.CreateCalendarInputData;

/**
 * Adapts submitted calendar details to a create calendar use case request.
 */
public final class CreateCalendarController {

    private final CreateCalendarInputBoundary createCalendar;

    /**
     * Creates a controller for the create calendar use case.
     *
     * @param createCalendar the input boundary to call when a request is submitted
     */
    public CreateCalendarController(CreateCalendarInputBoundary createCalendar) {
        this.createCalendar = createCalendar;
    }

    /**
     * Submits the calendar details as entered for validation by the use case.
     *
     * @param name the submitted calendar name
     * @param password the submitted calendar password
     */
    public void execute(String name, String password) {
        createCalendar.execute(new CreateCalendarInputData(name, password));
    }
}
