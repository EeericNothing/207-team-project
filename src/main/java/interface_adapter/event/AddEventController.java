package interface_adapter.event;

import java.time.LocalDateTime;

import use_case.add_event.AddEventInputBoundary;
import use_case.add_event.AddEventInputData;

/**
 * Turns what the user did in the new-event window into a call on the use case.
 */
public class AddEventController {

    private final AddEventInputBoundary addEventInteractor;

    /**
     * Creates the controller.
     *
     * @param addEventInteractor the use case to drive
     */
    public AddEventController(AddEventInputBoundary addEventInteractor) {
        this.addEventInteractor = addEventInteractor;
    }

    /**
     * Asks for an event to be added.
     *
     * @param calendarId  the calendar being viewed
     * @param name        the name typed
     * @param description the description typed
     * @param start       the start of the selected block, or null if none is selected
     * @param end         the end of the selected block, or null if none is selected
     */
    public void execute(int calendarId, String name, String description,
                        LocalDateTime start, LocalDateTime end) {
        addEventInteractor.execute(new AddEventInputData(calendarId, name, description, start, end));
    }
}
