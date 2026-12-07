package use_case.availability;

import java.time.LocalDate;

public class AvailabilityOutputData {
    private final LocalDate firstDay;
    private final boolean[] selected;
    private final boolean[] occupied;
    private final boolean saved;

    public AvailabilityOutputData(LocalDate firstDay, boolean[] selected, boolean[] occupied, boolean saved) {
        this.firstDay = firstDay;
        this.selected = selected.clone();
        this.occupied = occupied.clone();
        this.saved = saved;
    }
    public LocalDate getFirstDay() {
        return firstDay;
    }
    public boolean[] getSelected() {
        return selected.clone();
    }
    public boolean[] getOccupied() {
        return occupied.clone();
    }
    public boolean isSaved() {
        return saved;
    }
}
