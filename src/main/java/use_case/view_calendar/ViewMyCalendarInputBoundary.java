package use_case.view_calendar;

/**
 * Opens My Calendar, the logged-in user's own events across every calendar (Use Case 8).
 */
public interface ViewMyCalendarInputBoundary {

    /**
     * Opens My Calendar for the logged-in user.
     */
    void execute();
}
