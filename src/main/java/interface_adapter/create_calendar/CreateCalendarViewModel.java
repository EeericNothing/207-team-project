package interface_adapter.create_calendar;

import interface_adapter.ViewModel;

/**
 * Holds the create calendar dialog's state and notifies its listeners when it changes.
 */
public final class CreateCalendarViewModel extends ViewModel<CreateCalendarState> {

    /**
     * Creates the view model with no submission result.
     */
    public CreateCalendarViewModel() {
        super("create calendar");
        setState(new CreateCalendarState());
    }
}
