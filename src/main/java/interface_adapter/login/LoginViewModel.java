package interface_adapter.login;

import interface_adapter.ApplicationName;
import interface_adapter.ViewModel;

/**
 * The state of the log-in screen, and the words it shows.
 */
public class LoginViewModel extends ViewModel<LoginState> {

    public static final String TITLE_LABEL = "Welcome Back";
    public static final String SUBTITLE_LABEL = "Sign in to continue to " + ApplicationName.NAME;

    public static final String USERNAME_LABEL = "Username";
    public static final String USERNAME_HINT = "Enter your username";
    public static final String PASSWORD_LABEL = "Password";
    public static final String PASSWORD_HINT = "Enter your password";

    public static final String LOGIN_BUTTON_LABEL = "Log In";
    public static final String FOOTER_PROMPT = "Don't have an account?";
    public static final String TO_SIGNUP_BUTTON_LABEL = "Sign up";

    public LoginViewModel() {
        super("log in");
        setState(new LoginState());
    }
}
