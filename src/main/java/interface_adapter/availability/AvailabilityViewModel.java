package interface_adapter.availability;

import interface_adapter.ViewModel;

public class AvailabilityViewModel extends ViewModel<AvailabilityState> {
    public AvailabilityViewModel() {
        super("own availability");
        setState(new AvailabilityState());
    }
}
