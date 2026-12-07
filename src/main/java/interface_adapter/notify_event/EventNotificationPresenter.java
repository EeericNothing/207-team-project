package interface_adapter.notify_event;

import use_case.notify_event.EventNotificationOutputBoundary;
import use_case.notify_event.EventNotificationOutputData;

public class EventNotificationPresenter implements EventNotificationOutputBoundary {
    private final EventNotificationViewModel model;

    public EventNotificationPresenter(EventNotificationViewModel model) {
        this.model = model;
    }
    @Override
    public void present(EventNotificationOutputData result) {
        String message = result.getSentCount() + " notification(s) sent.";
        if (!result.getFailures().isEmpty()) {
            message += " Could not notify attendee IDs " + result.getFailures().keySet() + ".";
            message += result.isFailuresRecorded() ? " Failures recorded." : " Failure log could not be written.";
        }
        model.setState(message);
        model.firePropertyChanged();
    }
}
