package use_case.join_calendar;

/**
 * Accepts requests to join a shared calendar for the current user.
 */
public interface JoinCalendarInputBoundary {

    /**
     * Processes a join calendar request and reports the outcome through the output boundary.
     *
     * @param input the submitted calendar ID and password
     */
    void execute(JoinCalendarInputData input);
}
