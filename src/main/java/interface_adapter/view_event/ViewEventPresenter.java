package interface_adapter.view_event;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import use_case.view_event.ViewEventOutputBoundary;
import use_case.view_event.ViewEventOutputData;

/**
 * Puts the outcome of opening an event into the form the event dialog needs.
 *
 * <p>The event opens as a dialog over the calendar, not as a screen of its own, so this
 * presenter never changes which screen is showing. When the event cannot be opened,
 * the message goes to the calendar screen instead.</p>
 */
public class ViewEventPresenter implements ViewEventOutputBoundary {

    /** The same day-and-time style the calendar screen uses. */
    private static final DateTimeFormatter DAY_AND_TIME =
            DateTimeFormatter.ofPattern("EEE MMM d, HH:mm", Locale.ENGLISH);
    private static final String NAME_SEPARATOR = ", ";

    private final ViewEventViewModel viewEventViewModel;
    private final CalendarViewModel calendarViewModel;

    /**
     * Creates the presenter.
     *
     * @param viewEventViewModel the state of the event dialog
     * @param calendarViewModel  the state of the calendar screen the dialog opens over
     */
    public ViewEventPresenter(ViewEventViewModel viewEventViewModel, CalendarViewModel calendarViewModel) {
        this.viewEventViewModel = viewEventViewModel;
        this.calendarViewModel = calendarViewModel;
    }

    @Override
    public void prepareSuccessView(ViewEventOutputData outputData) {
        final ViewEventState state = viewEventViewModel.getState();
        state.setEventId(outputData.getEventId());
        state.setName(outputData.getName());
        state.setDescription(outputData.getDescription());
        state.setStartText(DAY_AND_TIME.format(outputData.getStart()));
        state.setEndText(DAY_AND_TIME.format(outputData.getEnd()));
        state.setStart(outputData.getStart());
        state.setEnd(outputData.getEnd());
        state.setAuthorName(outputData.getAuthorName());
        state.setAttendeeNames(new ArrayList<>(outputData.getAttendeeNames()));
        state.setAttendeesText(attendeesText(outputData));
        state.setAttending(outputData.isAttending());
        state.setAuthor(outputData.isAuthor());
        state.setErrorMessage("");
        state.setOpen(true);
        viewEventViewModel.firePropertyChanged();
    }

    @Override
    public void prepareEventNotFoundView(int calendarId, String errorMessage) {
        showOnCalendar(errorMessage, true);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        showOnCalendar(errorMessage, false);
    }

    /**
     * Keeps the dialog closed and shows the message on the calendar screen, asking it
     * to reload itself if the event it showed is gone.
     */
    private void showOnCalendar(String errorMessage, boolean refreshRequested) {
        final boolean wasOpen = viewEventViewModel.getState().isOpen();
        viewEventViewModel.getState().setOpen(false);
        if (wasOpen) {
            viewEventViewModel.firePropertyChanged();
        }

        final CalendarState calendarState = calendarViewModel.getState();
        calendarState.setErrorMessage(errorMessage);
        calendarState.setRefreshRequested(refreshRequested);
        calendarViewModel.firePropertyChanged();
    }

    private static String attendeesText(ViewEventOutputData outputData) {
        final String text;
        if (outputData.getAttendeeNames().isEmpty()) {
            text = ViewEventViewModel.NO_ATTENDEES_LABEL;
        }
        else {
            text = String.join(NAME_SEPARATOR, outputData.getAttendeeNames());
        }
        return text;
    }
}
