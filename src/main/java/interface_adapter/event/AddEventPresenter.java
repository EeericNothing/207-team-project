package interface_adapter.event;

import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import use_case.add_event.AddEventOutputBoundary;
import use_case.add_event.AddEventOutputData;

/** Updates the calendar screen after an event is created or creation fails. */
public class AddEventPresenter implements AddEventOutputBoundary {

    private final CalendarViewModel calendarViewModel;
    private final ViewCalendarController viewCalendarController;

    public AddEventPresenter(CalendarViewModel calendarViewModel,
                             ViewCalendarController viewCalendarController) {
        this.calendarViewModel = calendarViewModel;
        this.viewCalendarController = viewCalendarController;
    }

    @Override
    public void prepareSuccessView(AddEventOutputData outputData) {
        final CalendarState state = calendarViewModel.getState();
        state.setErrorMessage(null);
        state.setEventCreationSucceeded(true);
        calendarViewModel.firePropertyChanged();
        viewCalendarController.execute(state.getCalendarId());
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final CalendarState state = calendarViewModel.getState();
        state.setErrorMessage(errorMessage);
        state.setEventCreationSucceeded(false);
        calendarViewModel.firePropertyChanged();
    }
}
