package use_case.notify_event;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import entity.User;

/** UC16: notifies an immutable attendee snapshot after a successful event write. */
public final class NotifyEventInteractor implements NotifyEventInputBoundary {
    private final NotifyEventUserDataAccessInterface users;
    private final EmailServiceInterface email;
    private final NotificationFailureLogInterface failures;
    private final NotifyEventOutputBoundary output;

    /**
     * Creates the notification use case.
     *
     * @param users attendee lookup
     * @param email outbound email boundary
     * @param failures durable per-attendee failure recording
     * @param output delivery summary
     */
    public NotifyEventInteractor(NotifyEventUserDataAccessInterface users, EmailServiceInterface email,
                                 NotificationFailureLogInterface failures, NotifyEventOutputBoundary output) {
        this.users = Objects.requireNonNull(users);
        this.email = Objects.requireNonNull(email);
        this.failures = Objects.requireNonNull(failures);
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void execute(NotifyEventInputData change) {
        Objects.requireNonNull(change, "An event change is required.");
        Objects.requireNonNull(change.getChangeType(), "A change type is required.");
        final Map<Integer, String> undelivered = new LinkedHashMap<>();
        int sent = 0;
        boolean recorded = true;
        for (int attendee : change.getAttendeeIds()) {
            if (attendee == change.getActorUserId()) {
                continue;
            }
            final String reason = deliver(change, attendee);
            if (reason == null) {
                sent++;
            }
            else {
                undelivered.put(attendee, reason);
                try {
                    failures.recordFailure(change, attendee, reason);
                }
                catch (RuntimeException exception) {
                    recorded = false;
                }
            }
        }
        output.present(new NotifyEventOutputData(sent, undelivered, recorded));
    }

    private String deliver(NotifyEventInputData change, int attendee) {
        final User account;
        try {
            account = users.getUserById(attendee);
        }
        catch (RuntimeException exception) {
            return "Attendee account could not be retrieved.";
        }
        if (account == null || account.getEmail() == null || account.getEmail().isBlank()) {
            return "No email address recorded for attendee.";
        }
        // Keep event names in one line in email headers. The plain-text body retains the name.
        final String name = change.getEventName().replace('\r', ' ').replace('\n', ' ');
        final String title = "\"" + name + "\"";
        final boolean cancelled = change.getChangeType() == NotifyEventInputData.ChangeType.CANCELLED;
        final String subject = title + (cancelled ? " has been cancelled" : " details have been changed");
        final String body = cancelled ? subject + "."
                : subject + ". Please open the app to see the changes.";
        try {
            email.sendEmail(account.getEmail().trim(), subject, body);
            return null;
        }
        catch (RuntimeException exception) {
            // Do not put API responses, credentials, or account details in failure records.
            return "Email delivery failed.";
        }
    }
}
