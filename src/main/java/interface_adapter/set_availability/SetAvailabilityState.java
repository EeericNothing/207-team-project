package interface_adapter.set_availability;

import java.time.LocalDate;

/**
 * View state for Use Case 4 (Set Up Own Availability).
 */
public final class SetAvailabilityState {

    public static final int DAYS = 7;
    public static final int SLOTS_PER_DAY = 48;
    public static final int TOTAL_SLOTS = DAYS * SLOTS_PER_DAY;

    private LocalDate periodStart = LocalDate.now();
    private boolean[] selectedSlots = new boolean[TOTAL_SLOTS];
    private boolean[] occupiedSlots = new boolean[TOTAL_SLOTS];
    private String statusMessage = "Select times when you are free, then click Save.";
    private boolean error;
    private boolean saved;
    private String conflictWarning;
    private int revision;

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public boolean[] getSelectedSlots() {
        return selectedSlots.clone();
    }

    public void setSelectedSlots(boolean[] selectedSlots) {
        this.selectedSlots = selectedSlots.clone();
    }

    public boolean[] getOccupiedSlots() {
        return occupiedSlots.clone();
    }

    public void setOccupiedSlots(boolean[] occupiedSlots) {
        this.occupiedSlots = occupiedSlots.clone();
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }

    public boolean isSaved() {
        return saved;
    }

    public void setSaved(boolean saved) {
        this.saved = saved;
    }

    public String getConflictWarning() {
        return conflictWarning;
    }

    public void setConflictWarning(String conflictWarning) {
        this.conflictWarning = conflictWarning;
    }

    public int getRevision() {
        return revision;
    }

    public void incrementRevision() {
        revision++;
    }
}
