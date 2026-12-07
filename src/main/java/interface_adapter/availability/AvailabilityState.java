package interface_adapter.availability;

import use_case.availability.AvailabilityWeek;

public class AvailabilityState {
    private String firstDay = "";
    private boolean[] selected = new boolean[AvailabilityWeek.SLOT_COUNT];
    private boolean[] occupied = new boolean[AvailabilityWeek.SLOT_COUNT];
    private String message = "Choose a week and load your availability.";
    private boolean confirmationRequired;
    private int revision;

    public String getFirstDay() {
        return firstDay;
    }
    public void setFirstDay(String firstDay) {
        this.firstDay = firstDay;
    }
    public boolean[] getSelected() {
        return selected.clone();
    }
    public void setSelected(boolean[] selected) {
        this.selected = selected.clone();
    }
    public boolean[] getOccupied() {
        return occupied.clone();
    }
    public void setOccupied(boolean[] occupied) {
        this.occupied = occupied.clone();
    }
    public String getMessage() {
        return message;
    }
    public void setMessage(String message) {
        this.message = message;
    }
    public boolean isConfirmationRequired() {
        return confirmationRequired;
    }
    public void setConfirmationRequired(boolean confirmationRequired) {
        this.confirmationRequired = confirmationRequired;
    }
    public int getRevision() {
        return revision;
    }
    public void advanceRevision() {
        revision++;
    }
}
