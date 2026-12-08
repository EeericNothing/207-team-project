package use_case.set_availability;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;

import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;

/** UC4: reads and replaces only the current user's availability for the chosen period. */
public final class SetAvailabilityInteractor implements SetAvailabilityInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final SetAvailabilityDataAccessInterface schedules;
    private final SetAvailabilityOutputBoundary output;

    /**
     * Connects the use case to its inward-facing boundaries.
     *
     * @param session current account
     * @param schedules availability persistence and event reads
     * @param output presentation boundary
     */
    public SetAvailabilityInteractor(CurrentUserDataAccessInterface session,
                                     SetAvailabilityDataAccessInterface schedules,
                                     SetAvailabilityOutputBoundary output) {
        this.session = session;
        this.schedules = schedules;
        this.output = output;
    }

    @Override
    public void load(LocalDate periodStart) {
        final User user = session.getCurrentUser();
        if (!validate(user, periodStart)) {
            return;
        }
        try {
            final boolean[] free = AvailabilitySlotGrid.toSelectedFlags(
                    periodStart, schedules.getAvailability(user.getId()));
            final boolean[] busy = AvailabilitySlotGrid.toOccupiedFlags(
                    periodStart, schedules.getAttendingEventTimes(user.getId()));
            output.prepareLoadedView(new SetAvailabilityOutputData(periodStart, free, busy, false,
                    "Click or drag to select free time. Save to confirm your changes."));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            output.prepareFailView("Your availability could not be loaded. Please try again.");
        }
    }

    @Override
    public void save(SetAvailabilityInputData request) {
        final User user = session.getCurrentUser();
        if (!validate(user, request == null ? null : request.getPeriodStart())) {
            return;
        }
        final boolean[] draft = request.getSelectedSlots();
        if (draft == null || draft.length != AvailabilitySlotGrid.TOTAL_SLOTS) {
            output.prepareFailView("Choose a complete week of half-hour availability slots.");
            return;
        }
        try {
            final LocalDate start = request.getPeriodStart();
            final List<TimeSlot> before = schedules.getAvailability(user.getId());
            final boolean[] previous = AvailabilitySlotGrid.toSelectedFlags(start, before);
            final boolean[] busy = AvailabilitySlotGrid.toOccupiedFlags(
                    start, schedules.getAttendingEventTimes(user.getId()));
            if (!request.isConfirmEventConflicts() && warnAboutEvents(previous, draft, busy)) {
                return;
            }
            final List<TimeSlot> after = AvailabilitySlotGrid.replacePeriod(start, draft, before);
            schedules.saveAvailability(user.getId(), after);
            // The session cache is changed only after the durable write succeeds.
            user.setAvailability(after);
            output.prepareSavedView(new SetAvailabilityOutputData(
                    start, draft, busy, true, "Availability saved."));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            output.prepareFailView("Your availability could not be saved. "
                    + "Your selections are still on screen; please try again.");
        }
    }

    private boolean validate(User user, LocalDate start) {
        if (user == null) {
            output.prepareFailView("Log in to manage your availability.");
            return false;
        }
        try {
            if (start != null) {
                start.plusDays(AvailabilitySlotGrid.DAYS);
                return true;
            }
        }
        catch (DateTimeException exception) {
            // A full editable period must fit in LocalDate's supported range.
        }
        output.prepareFailView("Choose a valid start date.");
        return false;
    }

    private boolean warnAboutEvents(boolean[] previous, boolean[] draft, boolean[] busy) {
        boolean added = false;
        boolean removed = false;
        for (int index = 0; index < draft.length; index++) {
            if (busy[index] && previous[index] != draft[index]) {
                added |= draft[index];
                removed |= !draft[index];
            }
        }
        if (added || removed) {
            final String message = added && removed
                    ? "Some changed slots overlap events you are attending."
                    : added ? "You are marking yourself free during an event you joined."
                    : "An event you are attending now falls outside your availability.";
            output.prepareConflictWarning(message + " Keep these changes? Your events remain unchanged.");
        }
        return added || removed;
    }
}
