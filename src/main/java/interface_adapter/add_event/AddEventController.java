package interface_adapter.add_event;

import use_case.add_event.AddEventInputBoundary;
import use_case.add_event.AddEventInputData;

/** Sends the event form's values to the add-event use case. */
public class AddEventController {

    private final AddEventInputBoundary addEventUseCase;

    public AddEventController(AddEventInputBoundary addEventUseCase) {
        this.addEventUseCase = addEventUseCase;
    }

    public void execute(int calendarId, String name, String description,
                        java.time.LocalDateTime start, java.time.LocalDateTime end) {
        addEventUseCase.execute(new AddEventInputData(calendarId, name, description, start, end));
    }
}
