package interface_adapter.leave_calendar;

import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.leave_calendar.LeaveCalendarOutputBoundary;

/**
 * Updates the calendar screen after a leave request.
 */
public final class LeaveCalendarPresenter implements LeaveCalendarOutputBoundary {
    private final CalendarViewModel calendarViewModel;

    public LeaveCalendarPresenter(CalendarViewModel calendarViewModel) {
        this.calendarViewModel = calendarViewModel;
    }

    @Override
    public void prepareSuccessView() {
        calendarViewModel.setState(new CalendarState());
        calendarViewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        calendarViewModel.getState().setErrorMessage(errorMessage);
        calendarViewModel.firePropertyChanged();
    }
}
