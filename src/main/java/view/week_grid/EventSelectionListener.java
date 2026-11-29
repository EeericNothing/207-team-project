package view.week_grid;

/**
 * Told when the user clicks an event on the week grid.
 *
 * <p>This is how a click leaves the grid without the grid knowing what happens next.
 * Opening the event (Use Case 13) plugs in by implementing this, and the grid does not
 * change.</p>
 */
public interface EventSelectionListener {

    /**
     * Called when an event is clicked.
     *
     * @param eventId the id of the event that was clicked
     */
    void eventSelected(int eventId);
}
