package interface_adapter.add_event;

import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import use_case.add_event.AddEventOutputBoundary;
import use_case.add_event.AddEventOutputData;

/** Reports whether an event was created, and reloads the calendar when it was. */
public class AddEventPresenter implements AddEventOutputBoundary {

    private final AddEventViewModel addEventViewModel;
    private final CalendarViewModel calendarViewModel;
    private final ViewCalendarController viewCalendarController;

    /**
     * Creates the presenter.
     *
     * @param addEventViewModel      what the new-event form reads the outcome from
     * @param calendarViewModel      the calendar on screen, read for the calendar to reload
     * @param viewCalendarController reloads that calendar so the new event appears
     */
    public AddEventPresenter(AddEventViewModel addEventViewModel,
                             CalendarViewModel calendarViewModel,
                             ViewCalendarController viewCalendarController) {
        this.addEventViewModel = addEventViewModel;
        this.calendarViewModel = calendarViewModel;
        this.viewCalendarController = viewCalendarController;
    }

    @Override
    public void prepareSuccessView(AddEventOutputData outputData) {
        addEventViewModel.succeeded(outputData.getEventId(), outputData.getEventName());
        viewCalendarController.execute(calendarViewModel.getState().getCalendarId());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        addEventViewModel.failed(errorMessage);
    }
}