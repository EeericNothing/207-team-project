package use_case.notify_event;

/**
 * Outbound email gateway for Use Case 16 (Notify When Event Details Change).
 */
public interface EmailServiceInterface {

    /**
     * Sends a plain-text notification email to a single recipient.
     *
     * @param toEmail the recipient email address
     * @param subject the email subject line
     * @param body    the plain-text email body
     */
    void sendEmail(String toEmail, String subject, String body);
}
