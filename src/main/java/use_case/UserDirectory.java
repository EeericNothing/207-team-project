package use_case;

import entity.User;

/** Account lookup shared by member filtering and notifications. */
public interface UserDirectory {
    User getById(int userId);
}
