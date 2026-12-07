package use_case.availability;

import java.time.LocalDate;

public class AvailabilityInputData {
    private final LocalDate firstDay;
    private final boolean[] selected;
    private final boolean conflictsConfirmed;

    public AvailabilityInputData(LocalDate firstDay, boolean[] selected, boolean conflictsConfirmed) {
        if (firstDay == null || selected == null) {
            throw new IllegalArgumentException("Choose a week and its time slots.");
        }
        this.firstDay = firstDay;
        this.selected = selected.clone();
        this.conflictsConfirmed = conflictsConfirmed;
    }

    public LocalDate getFirstDay() {
        return firstDay;
    }
    public boolean[] getSelected() {
        return selected.clone();
    }
    public boolean isConflictsConfirmed() {
        return conflictsConfirmed;
    }
}
