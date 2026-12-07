package interface_adapter.notify_event;

import interface_adapter.ViewModel;

public class EventNotificationViewModel extends ViewModel<String> {
    public EventNotificationViewModel() {
        super("event notifications");
        setState("");
    }
}
