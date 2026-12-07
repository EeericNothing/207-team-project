package use_case.notify_event;

import entity.User;

/**
 * User lookup boundary for Use Case 16 (resolves attendee email addresses by user ID).
 */
public interface NotifyEventUserDataAccessInterface {

    /**
     * Finds a stored user by ID.
     *
     * @param userId the user's identifier
     * @return the user, or null if not found
     */
    User getUserById(int userId);
}
