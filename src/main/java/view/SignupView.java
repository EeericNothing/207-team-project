package view;

import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.JPanel;

import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupState;
import interface_adapter.signup.SignupViewModel;
import view.components.Card;
import view.components.FieldIcon;
import view.components.Form;
import view.components.LinkButton;
import view.components.PrimaryButton;
import view.components.RoundedPasswordField;
import view.components.RoundedTextField;
import view.components.UiTheme;

/**
 * The screen where a visitor creates an account.
 */
public class SignupView extends JPanel implements ActionListener, PropertyChangeListener {

    private static final long serialVersionUID = 1L;

    private final String viewName;
    private final SignupViewModel signupViewModel;

    private final RoundedTextField usernameInputField =
            new RoundedTextField(FieldIcon.USER, SignupViewModel.USERNAME_HINT);
    private final RoundedTextField emailInputField =
            new RoundedTextField(FieldIcon.EMAIL, SignupViewModel.EMAIL_HINT);
    private final RoundedPasswordField passwordInputField =
            new RoundedPasswordField(SignupViewModel.PASSWORD_HINT);
    private final RoundedPasswordField repeatPasswordInputField =
            new RoundedPasswordField(SignupViewModel.REPEAT_PASSWORD_HINT);

    private final JTextArea errorField = Form.errorLine();
    private final JButton signUpButton = new PrimaryButton(SignupViewModel.SIGNUP_BUTTON_LABEL);
    private final JButton toLoginButton = new LinkButton(SignupViewModel.TO_LOGIN_BUTTON_LABEL);

    private SignupController signupController;

    /**
     * Builds the screen and starts listening to its view model.
     *
     * @param signupViewModel the state this screen shows
     */
    public SignupView(SignupViewModel signupViewModel) {
        this.signupViewModel = signupViewModel;
        this.viewName = signupViewModel.getViewName();
        signupViewModel.addPropertyChangeListener(this);

        signUpButton.addActionListener(this);
        toLoginButton.addActionListener(this);

        // Pressing Enter in any of the boxes submits the form, so the user does not
        // have to reach for the button after typing the last field.
        usernameInputField.addActionListener(this);
        emailInputField.addActionListener(this);
        passwordInputField.addActionListener(this);
        repeatPasswordInputField.addActionListener(this);

        final Card card = new Card();
        card.add(Form.title(SignupViewModel.TITLE_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.subtitle(SignupViewModel.SUBTITLE_LABEL));
        card.add(Form.gap(UiTheme.GAP_WIDE));

        card.add(Form.fieldLabel(SignupViewModel.USERNAME_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(usernameInputField));
        card.add(Form.gap(UiTheme.GAP));

        card.add(Form.fieldLabel(SignupViewModel.EMAIL_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(emailInputField));
        card.add(Form.gap(UiTheme.GAP));

        card.add(Form.fieldLabel(SignupViewModel.PASSWORD_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(passwordInputField));
        card.add(Form.gap(UiTheme.GAP));

        card.add(Form.fieldLabel(SignupViewModel.REPEAT_PASSWORD_LABEL));
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(repeatPasswordInputField));

        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(errorField);
        card.add(Form.gap(UiTheme.GAP_TIGHT));
        card.add(Form.alignLeft(signUpButton));

        card.add(Form.gap(UiTheme.GAP_WIDE));
        card.add(Form.footer(SignupViewModel.FOOTER_PROMPT, toLoginButton));

        setLayout(new GridBagLayout());
        setBackground(UiTheme.BACKGROUND);
        add(card);
    }

    /**
     * Gives this screen the controller it reports the user's actions to.
     *
     * @param controller the controller to use
     */
    public void setSignupController(SignupController controller) {
        this.signupController = controller;
    }

    public String getViewName() {
        return viewName;
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        if (evt.getSource().equals(toLoginButton)) {
            signupController.switchToLoginView();
        }
        else {
            // The sign-up button, or Enter pressed in one of the boxes.
            submit();
        }
    }

    /**
     * Asks for an account to be created from what is on screen.
     */
    private void submit() {
        // Remember what was typed, so a failed attempt does not make the user type it again.
        final SignupState typed = signupViewModel.getState();
        typed.setUsername(usernameInputField.getText());
        typed.setEmail(emailInputField.getText());

        signupController.execute(
                usernameInputField.getText(),
                emailInputField.getText(),
                new String(passwordInputField.getPassword()),
                new String(repeatPasswordInputField.getPassword()));
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final SignupState state = signupViewModel.getState();

        usernameInputField.setText(state.getUsername());
        emailInputField.setText(state.getEmail());
        passwordInputField.setText(state.getPassword());
        repeatPasswordInputField.setText(state.getRepeatPassword());

        Form.showError(errorField, state.getErrorMessage());
    }
}
