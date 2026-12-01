package interface_adapter.view_calendar;

import use_case.view_calendar.ViewCalendarInputBoundary;
import use_case.view_calendar.ViewCalendarInputData;

/**
 * Turns a request to open a calendar into a call on the use case.
 *
 * <p>Anything that needs the calendar on screen calls {@link #execute}: the screen that
 * lists a user's calendars to open one, and any teammate's code that has just changed
 * an event and wants the calendar refreshed.</p>
 */
public class ViewCalendarController {

    private final ViewCalendarInputBoundary viewCalendarUseCaseInteractor;

    /**
     * Creates the controller.
     *
     * @param viewCalendarUseCaseInteractor the use case to drive
     */
    public ViewCalendarController(ViewCalendarInputBoundary viewCalendarUseCaseInteractor) {
        this.viewCalendarUseCaseInteractor = viewCalendarUseCaseInteractor;
    }

    /**
     * Asks for the calendar to be opened.
     *
     * @param calendarId the id of the calendar to open
     */
    public void execute(int calendarId) {
        viewCalendarUseCaseInteractor.execute(new ViewCalendarInputData(calendarId));
        // note we have a stupid design, ViewCalendarInputData literally only holds an int
        // but because of CA we need to pass it via InputData
    }
}
