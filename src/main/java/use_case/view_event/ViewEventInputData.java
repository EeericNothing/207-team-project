package use_case.view_event;

/**
 * What the user asked for: which event to open, and on which calendar they clicked it.
 *
 * <p>Who is asking is not part of the input. The interactor reads it from the shared
 * session, so a caller cannot open an event on someone else's behalf.</p>
 */
public class ViewEventInputData {

    private final int eventId;
    private final int calendarId;

    /**
     * Creates the input.
     *
     * @param eventId    the id of the event to open
     * @param calendarId the id of the calendar the event was clicked on
     */
    public ViewEventInputData(int eventId, int calendarId) {
        this.eventId = eventId;
        this.calendarId = calendarId;
    }

    public int getEventId() {
        return eventId;
    }

    public int getCalendarId() {
        return calendarId;
    }
}
