package use_case.availability;

import java.time.LocalDate;
import java.util.List;
import entity.TimeSlot;
import entity.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.SchedulingDataAccessInterface;

/** UC4. Only a confirmed, successful write changes the stored availability. */
public class AvailabilityInteractor implements AvailabilityInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final SchedulingDataAccessInterface data;
    private final AvailabilityOutputBoundary presenter;

    public AvailabilityInteractor(CurrentUserDataAccessInterface session,
                                  SchedulingDataAccessInterface data, AvailabilityOutputBoundary presenter) {
        this.session = session;
        this.data = data;
        this.presenter = presenter;
    }

    @Override
    public void load(LocalDate firstDay) {
        final User user = session.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView("Log in to edit your availability.");
            return;
        }
        try {
            final boolean[] selected = AvailabilityWeek.selected(firstDay, data.getAvailability(user.getId()));
            final boolean[] occupied = AvailabilityWeek.occupied(firstDay, data.getAttendingTimes(user.getId()));
            presenter.prepareSuccessView(new AvailabilityOutputData(firstDay, selected, occupied, false));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            presenter.prepareFailView("Availability could not be loaded. Try again.");
        }
    }

    @Override
    public void save(AvailabilityInputData request) {
        final User user = session.getCurrentUser();
        if (user == null) {
            presenter.prepareFailView("Log in to save your availability.");
            return;
        }
        try {
            final List<TimeSlot> old = data.getAvailability(user.getId());
            final boolean[] occupied = AvailabilityWeek.occupied(request.getFirstDay(),
                    data.getAttendingTimes(user.getId()));
            final boolean[] selected = request.getSelected();
            final List<TimeSlot> updated = AvailabilityWeek.replace(request.getFirstDay(), selected, old);
            final boolean[] previous = AvailabilityWeek.selected(request.getFirstDay(), old);
            for (int index = 0; index < selected.length; index++) {
                if (occupied[index] && previous[index] != selected[index] && !request.isConflictsConfirmed()) {
                    presenter.prepareConflictView("Some changed slots overlap an event you attend. "
                            + "Keep the availability changes? The event itself will stay unchanged.");
                    return;
                }
            }
            data.saveAvailability(user.getId(), updated);
            user.setAvailability(updated);
            presenter.prepareSuccessView(new AvailabilityOutputData(request.getFirstDay(), selected, occupied, true));
        }
        catch (DataAccessException | IllegalArgumentException exception) {
            presenter.prepareFailView("Availability was not saved. Your draft is still here; try again.");
        }
    }
}
