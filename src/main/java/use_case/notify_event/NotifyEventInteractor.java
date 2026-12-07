package use_case.notify_event;

import java.util.LinkedHashMap;
import java.util.Map;

import entity.User;

/**
 * Interactor for Use Case 16 (Notify When Event Details Change).
 *
 * <p>Sends an individual email to every attendee except the user who made the change.
 * Missing email addresses and delivery failures are recorded per attendee without preventing
 * remaining notifications or undoing the committed event change.</p>
 */
public final class NotifyEventInteractor implements NotifyEventInputBoundary {

    private final NotifyEventUserDataAccessInterface userDataAccess;
    private final EmailServiceInterface emailService;
    private final NotificationFailureLogInterface failureLog;
    private final NotifyEventOutputBoundary presenter;

    /**
     * Creates the event notification interactor.
     *
     * @param userDataAccess looks up attendee accounts and emails
     * @param emailService   sends plain-text emails
     * @param failureLog     records attendees who could not be notified
     * @param presenter      receives the summary outcome
     */
    public NotifyEventInteractor(NotifyEventUserDataAccessInterface userDataAccess,
                                 EmailServiceInterface emailService,
                                 NotificationFailureLogInterface failureLog,
                                 NotifyEventOutputBoundary presenter) {
        this.userDataAccess = userDataAccess;
        this.emailService = emailService;
        this.failureLog = failureLog;
        this.presenter = presenter;
    }

    @Override
    public void execute(NotifyEventInputData inputData) {
        final boolean cancelled = inputData.getChangeType() == NotifyEventInputData.ChangeType.CANCELLED;
        final String quotedName = "\"" + inputData.getEventName() + "\"";
        final String subject = cancelled
                ? quotedName + " has been cancelled"
                : quotedName + " details have been changed";
        final String body = cancelled
                ? quotedName + " has been cancelled."
                : quotedName + " details have been changed. Please open the app to see the changes.";

        final Map<Integer, String> failed = new LinkedHashMap<>();
        int notified = 0;
        boolean allRecorded = true;

        for (int attendeeId : inputData.getAttendeeIds()) {
            if (attendeeId == inputData.getActorUserId()) {
                continue;
            }
            String failureReason = null;
            try {
                final User attendee = userDataAccess.getUserById(attendeeId);
                if (attendee == null || attendee.getEmail() == null || attendee.getEmail().trim().isEmpty()) {
                    failureReason = "No email address recorded for attendee.";
                }
                else {
                    emailService.sendEmail(attendee.getEmail().trim(), subject, body);
                    notified++;
                }
            }
            catch (RuntimeException exception) {
                failureReason = "Email service unreachable or attendee lookup failed.";
            }

            if (failureReason != null) {
                failed.put(attendeeId, failureReason);
                try {
                    failureLog.recordFailure(inputData, attendeeId, failureReason);
                }
                catch (RuntimeException exception) {
                    allRecorded = false;
                }
            }
        }

        presenter.present(new NotifyEventOutputData(notified, failed, allRecorded));
    }
}
