package interface_adapter.create_calendar;

/**
 * Holds the outcome displayed by the create calendar form.
 *
 * <p>A new state has no result. After submission, either the created calendar details
 * or an error message is available.</p>
 */
public final class CreateCalendarState {

    private Integer calendarId;
    private String calendarName;
    private String errorMessage;

    /**
     * Records a successful submission and clears any earlier error.
     *
     * @param id the newly saved calendar's ID
     * @param name the newly saved calendar's name
     */
    public void setSuccess(int id, String name) {
        calendarId = id;
        calendarName = name;
        errorMessage = null;
    }

    /**
     * Records a failed submission and clears any earlier success.
     *
     * @param message the error to display
     */
    public void setFailure(String message) {
        calendarId = null;
        calendarName = null;
        errorMessage = message;
    }

    /** @return the saved calendar ID, or null until creation succeeds */
    public Integer getCalendarId() {
        return calendarId;
    }

    /** @return the saved calendar name, or null until creation succeeds */
    public String getCalendarName() {
        return calendarName;
    }

    /** @return the error to display, or null when there is no error */
    public String getErrorMessage() {
        return errorMessage;
    }
}
