package use_case.filter_availability;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import entity.SharedCalendar;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.SchedulingDataAccessInterface;
import use_case.availability.AvailabilityWeek;

/** UC15. Counts free selected members, excluding time occupied by attended events. */
public class FilterAvailabilityInteractor implements FilterAvailabilityInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final SchedulingDataAccessInterface data;
    private final FilterAvailabilityOutputBoundary presenter;

    public FilterAvailabilityInteractor(CurrentUserDataAccessInterface session,
                                        SchedulingDataAccessInterface data,
                                        FilterAvailabilityOutputBoundary presenter) {
        this.session = session;
        this.data = data;
        this.presenter = presenter;
    }

    @Override
    public void execute(FilterAvailabilityInputData request) {
        final User current = session.getCurrentUser();
        if (current == null) {
            presenter.prepareFailView("Log in to view calendar availability.");
            return;
        }
        try {
            final SharedCalendar calendar = data.getCalendar(request.getCalendarId());
            if (calendar == null || !calendar.hasMember(current.getId())) {
                presenter.prepareFailView("Choose a calendar you belong to.");
                return;
            }
            final Set<Integer> selected = request.getMemberIds() == null
                    ? new TreeSet<>(calendar.getMemberIds()) : request.getMemberIds();
            if (!calendar.getMemberIds().containsAll(selected)) {
                presenter.prepareFailView("Only members of this calendar can be selected.");
                return;
            }
            final Map<Integer, String> members = new LinkedHashMap<>();
            final int[] counts = new int[AvailabilityWeek.SLOT_COUNT];
            for (int id : new TreeSet<>(calendar.getMemberIds())) {
                final User member = data.getById(id);
                if (member == null) {
                    throw new DataAccessException("Calendar member could not be loaded.");
                }
                members.put(id, member.getUsername());
                if (selected.contains(id)) {
                    final boolean[] free = AvailabilityWeek.selected(request.getFirstDay(), data.getAvailability(id));
                    final boolean[] busy = AvailabilityWeek.occupied(request.getFirstDay(), data.getAttendingTimes(id));
                    for (int index = 0; index < counts.length; index++) {
                        if (free[index] && !busy[index]) {
                            counts[index]++;
                        }
                    }
                }
            }
            presenter.prepareSuccessView(new FilterAvailabilityOutputData(
                    request.getFirstDay(), members, selected, counts));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            presenter.prepareFailView("Calendar availability could not be loaded. Try again.");
        }
    }
}
