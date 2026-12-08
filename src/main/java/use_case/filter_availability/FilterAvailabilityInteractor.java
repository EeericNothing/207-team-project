package use_case.filter_availability;

import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import entity.SharedCalendar;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.set_availability.AvailabilitySlotGrid;

/** UC15: produces a read-only, membership-checked availability heatmap. */
public final class FilterAvailabilityInteractor implements FilterAvailabilityInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final FilterAvailabilityDataAccessInterface calendars;
    private final FilterAvailabilityOutputBoundary output;

    /**
     * Creates the filter use case.
     *
     * @param session logged-in account
     * @param calendars read-only schedule queries
     * @param output computed heatmap or failure
     */
    public FilterAvailabilityInteractor(CurrentUserDataAccessInterface session,
                                        FilterAvailabilityDataAccessInterface calendars,
                                        FilterAvailabilityOutputBoundary output) {
        this.session = session;
        this.calendars = calendars;
        this.output = output;
    }

    @Override
    public void execute(FilterAvailabilityInputData request) {
        final User viewer = session.getCurrentUser();
        if (viewer == null) {
            output.prepareFailView("Log in to filter calendar availability.");
            return;
        }
        if (request == null || request.getWeekStart() == null) {
            output.prepareFailView("Choose a valid week to filter.");
            return;
        }
        try {
            request.getWeekStart().plusDays(AvailabilitySlotGrid.DAYS);
            final SharedCalendar calendar = calendars.getCalendar(request.getCalendarId());
            if (calendar == null || !calendar.hasMember(viewer.getId())) {
                output.prepareFailView("Open a shared calendar you belong to in order to filter availability.");
                return;
            }
            final Set<Integer> members = new TreeSet<>(calendar.getMemberIds());
            final Set<Integer> selected = request.getSelectedMemberIds() == null
                    ? members : new TreeSet<>(request.getSelectedMemberIds());
            if (!members.containsAll(selected)) {
                output.prepareFailView("Only members of this calendar can be included in the filter.");
                return;
            }
            final Map<Integer, String> names = memberNames(members);
            final List<List<String>> freePeople = new ArrayList<>();
            for (int slot = 0; slot < AvailabilitySlotGrid.TOTAL_SLOTS; slot++) {
                freePeople.add(new ArrayList<>());
            }
            for (int member : selected) {
                final boolean[] free = AvailabilitySlotGrid.toSelectedFlags(
                        request.getWeekStart(), calendars.getAvailability(member));
                final boolean[] occupied = AvailabilitySlotGrid.toOccupiedFlags(
                        request.getWeekStart(), calendars.getAttendingEventTimes(member));
                for (int slot = 0; slot < free.length; slot++) {
                    if (free[slot] && !occupied[slot]) {
                        freePeople.get(slot).add(names.get(member));
                    }
                }
            }
            final int[] counts = new int[AvailabilitySlotGrid.TOTAL_SLOTS];
            for (int slot = 0; slot < counts.length; slot++) {
                final List<String> people = freePeople.get(slot);
                if (request.isOnlyAllSelectedFree() && people.size() != selected.size()) {
                    people.clear();
                }
                counts[slot] = people.size();
            }
            output.prepareSuccessView(new FilterAvailabilityOutputData(calendar.getCalendarId(),
                    request.getWeekStart(), names, selected, request.isOnlyAllSelectedFree(), counts, freePeople));
        }
        catch (DataAccessException | DateTimeException | IllegalArgumentException exception) {
            output.prepareFailView("Member availability could not be loaded. Please try again.");
        }
    }

    private Map<Integer, String> memberNames(Set<Integer> members) {
        final Map<Integer, String> resolved = calendars.getUsernames(members);
        final Map<Integer, String> result = new LinkedHashMap<>();
        for (int member : members) {
            final String name = resolved.get(member);
            result.put(member, name == null || name.isBlank() ? "User #" + member : name);
        }
        return result;
    }
}
