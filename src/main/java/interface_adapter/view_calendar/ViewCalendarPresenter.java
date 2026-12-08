package interface_adapter.view_calendar;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import interface_adapter.ViewManagerModel;
import use_case.view_calendar.EventSummary;
import use_case.view_calendar.ViewCalendarOutputBoundary;
import use_case.view_calendar.ViewCalendarOutputData;

/**
 * Puts the outcome of opening a calendar into the form the calendar screen needs.
 *
 * <p>This is the only place that decides how a time is written for the user.</p>
 */
public class ViewCalendarPresenter implements ViewCalendarOutputBoundary {

    private static final DateTimeFormatter DAY_AND_TIME =
            DateTimeFormatter.ofPattern("EEE MMM d, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_ONLY =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final String SEPARATOR = " - ";

    private final CalendarViewModel calendarViewModel;
    private final ViewManagerModel viewManagerModel;

    /**
     * Creates the presenter.
     *
     * @param calendarViewModel the state of the calendar screen
     * @param viewManagerModel  which screen is showing
     */
    public ViewCalendarPresenter(CalendarViewModel calendarViewModel, ViewManagerModel viewManagerModel) {
        this.calendarViewModel = calendarViewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(ViewCalendarOutputData outputData) {
        final CalendarState state = calendarViewModel.getState();
        state.setCalendarId(outputData.getCalendarId());
        state.setCalendarName(outputData.getCalendarName());
        state.setMemberNames(new ArrayList<>(outputData.getMemberNames()));
        state.setEvents(toItems(outputData.getEvents()));
        state.setErrorMessage(null);
        state.setRefreshRequested(false);
        calendarViewModel.firePropertyChanged();

        viewManagerModel.setState(calendarViewModel.getViewName());
        viewManagerModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final CalendarState state = calendarViewModel.getState();
        state.setErrorMessage(errorMessage);
        calendarViewModel.firePropertyChanged();
    }

    private static List<CalendarEventItem> toItems(List<EventSummary> summaries) {
        final List<CalendarEventItem> items = new ArrayList<>();
        for (EventSummary summary : summaries) {
            items.add(new CalendarEventItem(summary.getEventId(), summary.getName(), summary.getStart(),
                    summary.getEnd(), timeLabel(summary.getStart(), summary.getEnd())));
        }
        return items;
    }

    /**
     * Writes a span of time for the user: the day once if it starts and ends on the
     * same day, and both days if it crosses midnight.
     */
    private static String timeLabel(LocalDateTime start, LocalDateTime end) {
        final String label;
        if (start.toLocalDate().equals(end.toLocalDate())) {
            label = DAY_AND_TIME.format(start) + SEPARATOR + TIME_ONLY.format(end);
        }
        else {
            label = DAY_AND_TIME.format(start) + SEPARATOR + DAY_AND_TIME.format(end);
        }
        return label;
    }
}
