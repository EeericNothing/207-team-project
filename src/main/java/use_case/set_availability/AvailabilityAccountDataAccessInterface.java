package use_case.set_availability;

import entity.User;

/** Resolves the stable account identity used to persist availability across local sessions. */
public interface AvailabilityAccountDataAccessInterface {
    /**
     * Looks up an account by its current session identifier.
     *
     * @param userId account identifier
     * @return the account, or null if it does not exist
     */
    User getUserById(int userId);
}
