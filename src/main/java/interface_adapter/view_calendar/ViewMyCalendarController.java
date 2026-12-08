package interface_adapter.view_calendar;

import use_case.view_calendar.ViewMyCalendarInputBoundary;

/**
 * Asks the use case to open My Calendar, the logged-in user's own events.
 */
public class ViewMyCalendarController {

    private final ViewMyCalendarInputBoundary viewMyCalendarInteractor;

    /**
     * Creates the controller.
     *
     * @param viewMyCalendarInteractor the use case to drive
     */
    public ViewMyCalendarController(ViewMyCalendarInputBoundary viewMyCalendarInteractor) {
        this.viewMyCalendarInteractor = viewMyCalendarInteractor;
    }

    /**
     * Asks for My Calendar to be opened.
     */
    public void execute() {
        viewMyCalendarInteractor.execute();
    }
}
