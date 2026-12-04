package interface_adapter.join_calendar;

/**
 * The feedback currently shown on the join calendar form.
 */
public final class JoinCalendarState {

    private String errorMessage;

    /**
     * Returns the error to display, or null when there is no error.
     *
     * @return the current join error
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
