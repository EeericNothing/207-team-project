package interface_adapter.set_availability;

import interface_adapter.ViewModel;

/**
 * View model for Use Case 4 (Set Up Own Availability).
 */
public final class SetAvailabilityViewModel extends ViewModel<SetAvailabilityState> {

    public static final String VIEW_NAME = "set availability";
    public static final String TITLE_LABEL = "My Availability";
    public static final String BACK_LABEL = "Back to calendar";
    public static final String SAVE_LABEL = "Save";
    public static final String CANCEL_LABEL = "Cancel changes";
    public static final String PREVIOUS_WEEK_LABEL = "<";
    public static final String THIS_WEEK_LABEL = "Today";
    public static final String NEXT_WEEK_LABEL = ">";

    /**
     * Creates the view model with an initial empty state.
     */
    public SetAvailabilityViewModel() {
        super(VIEW_NAME);
        setState(new SetAvailabilityState());
    }
}
