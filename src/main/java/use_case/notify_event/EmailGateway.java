package use_case.notify_event;

/** An email transport. A failed delivery attempt throws DataAccessException. */
public interface EmailGateway {
    void send(String address, String subject, String text);
}
