package use_case.notify_event;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import entity.User;
import use_case.UserDirectory;

/** UC16. Notification failures never propagate back into an already committed event change. */
public class EventNotificationInteractor implements EventNotificationInputBoundary {
    private final UserDirectory users;
    private final EmailGateway email;
    private final NotificationFailureDataAccessInterface failures;
    private final EventNotificationOutputBoundary presenter;

    public EventNotificationInteractor(UserDirectory users, EmailGateway email,
                                       NotificationFailureDataAccessInterface failures,
                                       EventNotificationOutputBoundary presenter) {
        this.users = users;
        this.email = email;
        this.failures = failures;
        this.presenter = presenter;
    }

    @Override
    public void execute(EventNotificationInputData request) {
        final Map<Integer, String> failed = new LinkedHashMap<>();
        int sent = 0;
        boolean recorded = true;
        final boolean cancelled = request.getChange() == EventNotificationInputData.Change.CANCELLED;
        final String subject = request.getEventName() + (cancelled ? " has been cancelled" : " details have changed");
        final String text = cancelled ? subject + "." : subject + ". Open the app to see the changes.";
        for (int id : new TreeSet<>(request.getAttendeeIds())) {
            if (id == request.getActorId()) {
                continue;
            }
            String reason = null;
            try {
                final User attendee = users.getById(id);
                if (attendee == null || attendee.getEmail() == null || attendee.getEmail().trim().isEmpty()) {
                    reason = "No email address recorded.";
                }
                else {
                    email.send(attendee.getEmail(), subject, text);
                    sent++;
                }
            }
            catch (RuntimeException exception) {
                reason = "Recipient lookup or email delivery failed.";
            }
            if (reason != null) {
                failed.put(id, reason);
                try {
                    failures.record(request, id, reason);
                }
                catch (RuntimeException exception) {
                    recorded = false;
                }
            }
        }
        presenter.present(new EventNotificationOutputData(sent, failed, recorded));
    }
}
