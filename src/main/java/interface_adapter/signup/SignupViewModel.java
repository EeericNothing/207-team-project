package interface_adapter.signup;

import interface_adapter.ApplicationName;
import interface_adapter.ViewModel;

/**
 * The state of the sign-up screen, and the words it shows.
 *
 * <p>The wording lives here rather than in the screen because it is part of what the
 * screen presents, not of how it is drawn. Changing what the program says to its users
 * is then a change to one file per screen.</p>
 */
public class SignupViewModel extends ViewModel<SignupState> {

    public static final String TITLE_LABEL = "Create Account";
    public static final String SUBTITLE_LABEL = "Join " + ApplicationName.NAME + " to start scheduling";

    public static final String USERNAME_LABEL = "Username";
    public static final String USERNAME_HINT = "Choose a username";
    public static final String EMAIL_LABEL = "Email";
    public static final String EMAIL_HINT = "Enter your email";
    public static final String PASSWORD_LABEL = "Password";
    public static final String PASSWORD_HINT = "Enter your password";
    public static final String REPEAT_PASSWORD_LABEL = "Confirm Password";
    public static final String REPEAT_PASSWORD_HINT = "Enter your password again";

    public static final String SIGNUP_BUTTON_LABEL = "Create Account";
    public static final String FOOTER_PROMPT = "Already have an account?";
    public static final String TO_LOGIN_BUTTON_LABEL = "Log in";

    public SignupViewModel() {
        super("sign up");
        setState(new SignupState());
    }
}
