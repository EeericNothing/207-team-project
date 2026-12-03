package view;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.Arrays;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import interface_adapter.join_calendar.JoinCalendarController;
import interface_adapter.join_calendar.JoinCalendarViewModel;

/**
 * Collects shared calendar credentials and displays feedback from the join view model.
 */
public final class JoinCalendarDialog {

    private static final int FIELD_COLUMNS = 20;
    private static final int ROW_GAP = 4;

    private final JoinCalendarController controller;
    private final JoinCalendarViewModel viewModel;
    private final JTextField calendarId = new JTextField(FIELD_COLUMNS);
    private final JPasswordField password = new JPasswordField(FIELD_COLUMNS);
    private final JLabel errorLabel = new JLabel();
    private final JPanel form = new JPanel(new GridLayout(0, 1, 0, ROW_GAP));

    /**
     * Builds the form and subscribes to join feedback.
     *
     * @param controller submits join requests
     * @param viewModel supplies the error message to display
     */
    public JoinCalendarDialog(JoinCalendarController controller, JoinCalendarViewModel viewModel) {
        this.controller = controller;
        this.viewModel = viewModel;
        form.add(new JLabel(JoinCalendarViewModel.CALENDAR_ID_LABEL));
        form.add(calendarId);
        form.add(new JLabel(JoinCalendarViewModel.PASSWORD_LABEL));
        form.add(password);
        form.add(errorLabel);
        viewModel.addPropertyChangeListener(event -> errorLabel.setText(viewModel.getState().getErrorMessage()));
    }

    /**
     * Shows the form and lets the user retry after a failed join.
     *
     * @param parent the component that owns the dialog
     */
    public void show(Component parent) {
        calendarId.setText("");
        errorLabel.setText("");
        final Object[] options = {JoinCalendarViewModel.JOIN_BUTTON_LABEL, JoinCalendarViewModel.CANCEL_BUTTON_LABEL};
        try {
            while (JOptionPane.showOptionDialog(parent, form, JoinCalendarViewModel.TITLE_LABEL,
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]) == 0) {
                submit();
                if (viewModel.getState().getErrorMessage() == null) {
                    break;
                }
            }
        }
        finally {
            password.setText("");
        }
    }

    private void submit() {
        final char[] enteredPassword = password.getPassword();
        try {
            controller.execute(calendarId.getText(), new String(enteredPassword));
        }
        finally {
            Arrays.fill(enteredPassword, '\0');
        }
    }
}
