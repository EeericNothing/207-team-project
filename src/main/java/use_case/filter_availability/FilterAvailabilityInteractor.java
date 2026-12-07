package use_case.filter_availability;

import java.time.LocalDate;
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

/**
 * Interactor for Use Case 15 (Filter Calendars to see user availability).
 *
 * <p>Verifies calendar membership, counts how many selected members are free (and not busy
 * with an attended event) in each 30-minute slot, and optionally applies the additional
 * "everyone free" filter.</p>
 */
public final class FilterAvailabilityInteractor implements FilterAvailabilityInputBoundary {

    private static final String NOT_LOGGED_IN = "Log in to filter calendar availability.";
    private static final String INVALID_WEEK = "Choose a valid week to filter.";
    private static final String NOT_A_MEMBER = "Open a shared calendar you belong to in order to filter availability.";
    private static final String INVALID_MEMBER = "Only members of this calendar can be included in the filter.";
    private static final String LOAD_FAILED = "Member availability could not be loaded. Please try again.";

    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final FilterAvailabilityDataAccessInterface dataAccess;
    private final FilterAvailabilityOutputBoundary presenter;

    /**
     * Creates the filter-availability interactor.
     *
     * @param currentUserDataAccess supplies the logged-in user
     * @param dataAccess            reads calendars, member names, availability, and attended events
     * @param presenter             receives the computed heatmap or error
     */
    public FilterAvailabilityInteractor(CurrentUserDataAccessInterface currentUserDataAccess,
                                        FilterAvailabilityDataAccessInterface dataAccess,
                                        FilterAvailabilityOutputBoundary presenter) {
        this.currentUserDataAccess = currentUserDataAccess;
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(FilterAvailabilityInputData inputData) {
        final User currentUser = currentUserDataAccess.getCurrentUser();
        if (currentUser == null) {
            presenter.prepareFailView(NOT_LOGGED_IN);
            return;
        }
        if (inputData == null || inputData.getWeekStart() == null) {
            presenter.prepareFailView(INVALID_WEEK);
            return;
        }
        try {
            final SharedCalendar calendar = dataAccess.getCalendar(inputData.getCalendarId());
            if (calendar == null || !calendar.hasMember(currentUser.getId())) {
                presenter.prepareFailView(NOT_A_MEMBER);
                return;
            }

            final Set<Integer> allMemberIds = new TreeSet<>(calendar.getMemberIds());
            final Set<Integer> selectedIds = inputData.getSelectedMemberIds() == null
                    ? allMemberIds : new TreeSet<>(inputData.getSelectedMemberIds());
            if (!allMemberIds.containsAll(selectedIds)) {
                presenter.prepareFailView(INVALID_MEMBER);
                return;
            }

            final Map<Integer, String> resolvedNames = dataAccess.getUsernames(allMemberIds);
            final Map<Integer, String> members = new LinkedHashMap<>();
            for (int memberId : allMemberIds) {
                final String fallback = "User #" + memberId;
                members.put(memberId, resolvedNames.getOrDefault(memberId, fallback));
            }

            final LocalDate weekStart = inputData.getWeekStart();
            final int[] counts = new int[AvailabilitySlotGrid.TOTAL_SLOTS];
            final List<List<String>> freeMembersBySlot = new ArrayList<>(AvailabilitySlotGrid.TOTAL_SLOTS);
            for (int i = 0; i < AvailabilitySlotGrid.TOTAL_SLOTS; i++) {
                freeMembersBySlot.add(new ArrayList<>());
            }

            for (int memberId : selectedIds) {
                final boolean[] free = AvailabilitySlotGrid.toSelectedFlags(
                        weekStart, dataAccess.getAvailability(memberId));
                final boolean[] busy = AvailabilitySlotGrid.toOccupiedFlags(
                        weekStart, dataAccess.getAttendingEventTimes(memberId));
                final String memberName = members.get(memberId);
                for (int i = 0; i < counts.length; i++) {
                    if (free[i] && !busy[i]) {
                        counts[i]++;
                        freeMembersBySlot.get(i).add(memberName);
                    }
                }
            }

            if (inputData.isOnlyAllSelectedFree() && !selectedIds.isEmpty()) {
                final int required = selectedIds.size();
                for (int i = 0; i < counts.length; i++) {
                    if (counts[i] < required) {
                        counts[i] = 0;
                        freeMembersBySlot.get(i).clear();
                    }
                }
            }

            presenter.prepareSuccessView(new FilterAvailabilityOutputData(
                    calendar.getCalendarId(), weekStart, members, selectedIds,
                    inputData.isOnlyAllSelectedFree(), counts, freeMembersBySlot));
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(LOAD_FAILED);
        }
    }
}
