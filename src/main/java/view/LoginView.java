package view;

import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.JPanel;

import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import view.components.Card;
import view.components.FieldIcon;
import view.components.Form;
import view.components.LinkButton;
import view.components.PrimaryButton;
import view.components.RoundedPasswordField;
import view.components.RoundedTextField;
import view.components.UiTheme;

/**
 * The screen where someone with an account logs in.
 */
public class LoginView extends JPanel implements ActionListener, PropertyChangeListener {

    private static final long serialVersionUID = 1L;

    private final String viewName;
    private final LoginViewModel loginViewModel;

    private final RoundedTextField usernameInputField =
            new RoundedTextField(FieldIcon.USER, LoginViewModel.USERNAME_HINT);
    private final RoundedPasswordField passwordInputField =
            new RoundedPasswordField(LoginViewModel.PASSWORD_HINT);

    private final JTextArea errorField = Form.errorLine();
    private final JButton logInButton = new PrimaryButton(LoginViewModel.LOGIN_BUTTON_LABEL);
    private final JButton toSignupButton = new LinkButton(LoginViewModel.TO_SIGNUP_BUTTON_LABEL);

    private LoginController loginController;

    /**
     * Builds the screen and starts listening to its view model.
     *
     * @param loginViewModel the state this screen shows
     */
    public LoginView(LoginViewModel loginViewModel) {
        this.loginViewModel = loginViewModel;
        this.viewName = loginViewModel.getViewName();
        loginViewModel.addPropertyChangeListener(this);

        logInButton.addActionListener(this);
        toSignupButton.addActionListener(this);

        // Pressing Enter in either box submits the form.
        usernameInputField.addActionListener(this);
        passwordInputField.addActionListener(this);

        final Card card = new Card();
        card.add(Form.title(LoginViewModel.TITLE_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.subtitle(LoginViewModel.SUBTITLE_LABEL));
        card.add(Form.gap(UiTheme.GAP_WIDE));

        card.add(Form.fieldLabel(LoginViewModel.USERNAME_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(usernameInputField));
        card.add(Form.gap(UiTheme.GAP));

        card.add(Form.fieldLabel(LoginViewModel.PASSWORD_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(passwordInputField));

        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(errorField);
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(logInButton));

        card.add(Form.gap(UiTheme.GAP_WIDE));
        card.add(Form.footer(LoginViewModel.FOOTER_PROMPT, toSignupButton));

        setLayout(new GridBagLayout());
        setBackground(UiTheme.BACKGROUND);
        add(card);
    }

    /**
     * Gives this screen the controller it reports the user's actions to.
     *
     * @param controller the controller to use
     */
    public void setLoginController(LoginController controller) {
        this.loginController = controller;
    }

    public String getViewName() {
        return viewName;
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        if (evt.getSource().equals(toSignupButton)) {
            loginController.switchToSignupView();
        }
        else {
            // The log-in button, or Enter pressed in one of the boxes.
            submit();
        }
    }

    /**
     * Asks for the user to be logged in with what is on screen.
     */
    private void submit() {
        // Remember the username, so a failed attempt does not make the user type it again.
        final LoginState typed = loginViewModel.getState();
        typed.setUsername(usernameInputField.getText());

        loginController.execute(
                usernameInputField.getText(),
                new String(passwordInputField.getPassword()));
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final LoginState state = loginViewModel.getState();

        usernameInputField.setText(state.getUsername());
        passwordInputField.setText(state.getPassword());

        Form.showError(errorField, state.getErrorMessage());
    }
}
