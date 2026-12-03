package interface_adapter.logged_in;

import interface_adapter.ViewModel;

/**
 * The state of the screen a user reaches once logged in, and the words it shows.
 */
public class LoggedInViewModel extends ViewModel<LoggedInState> {

    public static final String GREETING_PREFIX = "Hello, ";
    public static final String PLACEHOLDER_LABEL = "Your calendar will appear here.";
    public static final String LOGOUT_BUTTON_LABEL = "Log Out";

    public LoggedInViewModel() {
        super("logged in");
        setState(new LoggedInState());
    }
}
