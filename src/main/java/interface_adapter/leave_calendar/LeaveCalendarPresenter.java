package interface_adapter.leave_calendar;

import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.leave_calendar.LeaveCalendarOutputBoundary;

/**
 * Updates the calendar screen after a leave request.
 */
public final class LeaveCalendarPresenter implements LeaveCalendarOutputBoundary {
    private final CalendarViewModel calendarViewModel;
    private final Runnable openPersonalCalendar;

    public LeaveCalendarPresenter(CalendarViewModel calendarViewModel) {
        this(calendarViewModel, () -> { });
    }

    public LeaveCalendarPresenter(CalendarViewModel calendarViewModel, Runnable openPersonalCalendar) {
        this.calendarViewModel = calendarViewModel;
        this.openPersonalCalendar = openPersonalCalendar;
    }

    @Override
    public void prepareSuccessView() {
        calendarViewModel.setState(new CalendarState());
        calendarViewModel.firePropertyChanged();
        openPersonalCalendar.run();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        calendarViewModel.getState().setErrorMessage(errorMessage);
        calendarViewModel.firePropertyChanged();
    }
}
