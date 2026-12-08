package interface_adapter.modify_event;

import java.time.LocalDateTime;

import use_case.modify_event.ModifyEventInputBoundary;
import use_case.modify_event.ModifyEventInputData;

/**
 * Turns pressing "Save" in the edit window into a call on the use case.
 */
public class ModifyEventController {

    private final ModifyEventInputBoundary modifyEventInteractor;

    /**
     * Creates the controller.
     *
     * @param modifyEventInteractor the use case to drive
     */
    public ModifyEventController(ModifyEventInputBoundary modifyEventInteractor) {
        this.modifyEventInteractor = modifyEventInteractor;
    }

    /**
     * Asks for an event to be changed.
     *
     * @param eventId     the event being edited
     * @param name        the name typed
     * @param description the description typed
     * @param start       the start of the selected block
     * @param end         the end of the selected block
     */
    public void execute(int eventId, String name, String description,
                        LocalDateTime start, LocalDateTime end) {
        modifyEventInteractor.execute(new ModifyEventInputData(eventId, name, description, start, end));
    }
}
