package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.view_event.ViewEventState;
import interface_adapter.view_event.ViewEventViewModel;
import view.components.Card;
import view.components.SecondaryButton;
import view.components.UiTheme;

/**
 * The content of the event dialog: one event's details on a card, and the buttons to act on it.
 *
 * <p>It only draws what the view model's state says and redraws when that state changes; it has
 * no rules of its own and never calls a use case. Joining and leaving are handed in by whoever
 * builds the screen, so this view does not know what they do.</p>
 *
 * <p>One button does both: it says "Join" and joins while the user is not attending, and says
 * "Leave" and leaves while they are. Until the action it would run is handed in, it is shown
 * disabled rather than doing nothing when pressed.</p>
 *
 * <p>The Delete button is shown only to the author of the event, and asks the user to confirm
 * before it runs its action. The view model says whether the user is the author; whether a
 * delete is allowed is still decided by the use case.</p>
 *
 * <p>The Edit button is also shown only to the author. It opens an {@link EventEditForm} filled
 * in with the event's current details. Saving hands what was chosen to the edit action; if that
 * reports a problem (the dialog's error message is set), the form stays open with the problem
 * shown, so the author can fix it without typing everything again. Cancelling changes
 * nothing.</p>
 *
 * <p>The window that shows this content is {@link EventDialog}. Keeping the two apart lets this
 * panel be built and checked without a display.</p>
 */
public class EventView extends JPanel implements PropertyChangeListener {

    private static final long serialVersionUID = 1L;
    private static final int DESCRIPTION_ROWS = 4;
    private static final int DESCRIPTION_COLUMNS = 24;
    private static final int GAP = 8;

    private final ViewEventViewModel viewModel;

    private final JLabel titleLabel = new JLabel(" ");
    private final JLabel startLabel = valueLabel();
    private final JLabel endLabel = valueLabel();
    private final JLabel authorLabel = valueLabel();
    private final JTextArea descriptionArea = new JTextArea(DESCRIPTION_ROWS, DESCRIPTION_COLUMNS);
    private final JTextArea attendeesArea = new JTextArea();
    private final JLabel attendingLabel = new JLabel(" ");
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton attendButton = new SecondaryButton(ViewEventViewModel.JOIN_LABEL);
    private final JButton editButton = new SecondaryButton(ViewEventViewModel.EDIT_LABEL);
    private final JButton deleteButton = new SecondaryButton(ViewEventViewModel.DELETE_LABEL);
    private final JButton closeButton = new SecondaryButton(ViewEventViewModel.CLOSE_LABEL);
    private final JPanel authorRow = buttonRow();

    private IntConsumer joinAction;
    private IntConsumer leaveAction;
    private IntConsumer deleteAction;
    private BooleanSupplier deleteConfirmation = this::askToConfirmDelete;
    private EventEditAction editAction;
    private Predicate<EventEditForm> editPrompt = this::showEditForm;
    private Runnable closeAction = () -> { };

    /**
     * Builds the content and starts listening to its view model.
     *
     * @param viewModel the state this view shows
     */
    public EventView(ViewEventViewModel viewModel) {
        this.viewModel = viewModel;
        viewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout());
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(UiTheme.GAP, UiTheme.GAP, UiTheme.GAP, UiTheme.GAP));
        add(buildCard(), BorderLayout.CENTER);

        attendButton.addActionListener(event -> run(attendAction()));
        editButton.addActionListener(event -> edit());
        deleteButton.addActionListener(event -> {
            if (deleteAction != null && deleteConfirmation.getAsBoolean()) {
                run(deleteAction);
            }
        });
        closeButton.addActionListener(event -> closeAction.run());
        refresh();
    }

    private JPanel buildCard() {
        final Card card = new Card();

        titleLabel.setFont(UiTheme.HEADING);
        titleLabel.setForeground(UiTheme.TEXT);
        attendingLabel.setFont(UiTheme.SMALL_BOLD);
        attendingLabel.setForeground(UiTheme.TEXT);
        errorLabel.setFont(UiTheme.SMALL);
        errorLabel.setForeground(UiTheme.ERROR);
        readOnly(descriptionArea);
        readOnly(attendeesArea);

        card.add(left(titleLabel));
        card.add(Box.createVerticalStrut(UiTheme.GAP_TIGHT));
        card.add(left(attendingLabel));
        card.add(Box.createVerticalStrut(UiTheme.GAP));
        card.add(section(ViewEventViewModel.STARTS_LABEL, startLabel));
        card.add(section(ViewEventViewModel.ENDS_LABEL, endLabel));
        card.add(section(ViewEventViewModel.AUTHOR_LABEL, authorLabel));
        card.add(section(ViewEventViewModel.DESCRIPTION_LABEL, framed(descriptionArea)));
        card.add(section(ViewEventViewModel.ATTENDEES_LABEL, attendeesArea));
        card.add(left(errorLabel));
        card.add(Box.createVerticalStrut(UiTheme.GAP));
        card.add(buildButtons());
        return card;
    }

    /**
     * Lays the buttons out in two rows: the author's Edit and Delete above, Join or Leave and Close
     * below. The card has a fixed width, and all four on one row would not fit in it. For anyone
     * but the author the top row is hidden and takes no room.
     */
    private JPanel buildButtons() {
        authorRow.add(editButton);
        authorRow.add(deleteButton);

        final JPanel mainRow = buttonRow();
        mainRow.add(attendButton);
        mainRow.add(closeButton);

        final JPanel buttons = new JPanel(new BorderLayout(0, GAP));
        buttons.setOpaque(false);
        buttons.add(authorRow, BorderLayout.NORTH);
        buttons.add(mainRow, BorderLayout.CENTER);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        return buttons;
    }

    private static JPanel buttonRow() {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        row.setOpaque(false);
        return row;
    }

    private static JLabel valueLabel() {
        final JLabel label = new JLabel(" ");
        label.setFont(UiTheme.SUBTITLE);
        label.setForeground(UiTheme.TEXT);
        return label;
    }

    private static void readOnly(JTextArea area) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiTheme.SUBTITLE);
        area.setForeground(UiTheme.TEXT);
        area.setOpaque(false);
        area.setFocusable(false);
    }

    private static JScrollPane framed(JTextArea area) {
        final JScrollPane scrollPane = new JScrollPane(area);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setOpaque(false);
        return scrollPane;
    }

    /**
     * Puts a muted heading above a value, with room before the next one.
     */
    private static JPanel section(String heading, JComponent value) {
        final JLabel headingLabel = new JLabel(heading);
        headingLabel.setFont(UiTheme.LABEL);
        headingLabel.setForeground(UiTheme.TEXT_MUTED);

        final JPanel section = new JPanel(new BorderLayout(0, UiTheme.GAP_TIGHT / 2));
        section.setOpaque(false);
        section.setBorder(BorderFactory.createEmptyBorder(0, 0, UiTheme.GAP_TIGHT * 2, 0));
        section.add(headingLabel, BorderLayout.NORTH);
        section.add(value, BorderLayout.CENTER);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        return section;
    }

    private static JComponent left(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    /**
     * Returns what the attend button does right now: leave if the user is attending, join if not.
     */
    private IntConsumer attendAction() {
        return viewModel.getState().isAttending() ? leaveAction : joinAction;
    }

    private void run(IntConsumer action) {
        if (action != null) {
            action.accept(viewModel.getState().getEventId());
        }
    }

    /**
     * Sets what happens when the user presses the button while not attending (it says Join).
     *
     * @param action receives the id of the event shown; null leaves the button disabled
     *               while the user is not attending
     */
    public void setJoinAction(IntConsumer action) {
        joinAction = action;
        refresh();
    }

    /**
     * Sets what happens when the user presses the button while attending (it says Leave).
     *
     * @param action receives the id of the event shown; null leaves the button disabled
     *               while the user is attending
     */
    public void setLeaveAction(IntConsumer action) {
        leaveAction = action;
        refresh();
    }

    /**
     * Sets what happens when the author confirms deleting the event.
     *
     * @param action receives the id of the event shown; null leaves Delete disabled
     */
    public void setDeleteAction(IntConsumer action) {
        deleteAction = action;
        refresh();
    }

    /**
     * Replaces the question put to the user before an event is deleted. A test hands in an
     * answer, because a question box cannot be shown without a display.
     *
     * @param confirmation returns true if the user agreed to delete the event
     */
    void setDeleteConfirmation(BooleanSupplier confirmation) {
        deleteConfirmation = confirmation;
    }

    private boolean askToConfirmDelete() {
        return JOptionPane.showConfirmDialog(this, ViewEventViewModel.DELETE_CONFIRM_MESSAGE,
                ViewEventViewModel.DELETE_CONFIRM_TITLE, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Sets what happens when the author saves changes to the event.
     *
     * @param action receives the id of the event shown and the details chosen; null leaves Edit
     *               disabled
     */
    public void setEditAction(EventEditAction action) {
        editAction = action;
        refresh();
    }

    /**
     * Replaces how the edit form is shown. A test hands in its own, which fills the form in and
     * answers, because a window cannot be shown without a display.
     *
     * @param prompt shows the form and returns true if the user pressed Save, false if they
     *               cancelled
     */
    void setEditPrompt(Predicate<EventEditForm> prompt) {
        editPrompt = prompt;
    }

    private boolean showEditForm(EventEditForm form) {
        final Object[] options = {ViewEventViewModel.SAVE_LABEL, ViewEventViewModel.CANCEL_LABEL};
        return JOptionPane.showOptionDialog(this, form, ViewEventViewModel.EDIT_TITLE,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]) == 0;
    }

    /**
     * Opens the edit form on the event shown and keeps it open until the changes are saved or the
     * author cancels.
     */
    private void edit() {
        if (editAction == null) {
            return;
        }
        final ViewEventState state = viewModel.getState();
        final int eventId = state.getEventId();
        final EventEditForm form = new EventEditForm(state.getName(), state.getDescription(),
                orNow(state.getStart()), orNow(state.getEnd()));

        boolean saved = false;
        while (!saved && editPrompt.test(form)) {
            saved = trySave(eventId, form);
        }
        if (!saved && !viewModel.getState().getErrorMessage().isEmpty()) {
            // The author gave up on the edit, so its problem no longer needs showing.
            viewModel.getState().setErrorMessage("");
            refresh();
        }
    }

    /**
     * Hands the form's details to the edit action and says whether they were saved. The outcome
     * is read from the view model, which the presenter has updated by the time the action returns.
     */
    private boolean trySave(int eventId, EventEditForm form) {
        final LocalDateTime start;
        final LocalDateTime end;
        try {
            start = form.getStart();
            end = form.getEnd();
        }
        catch (DateTimeException exception) {
            form.setErrorMessage(ViewEventViewModel.INVALID_DATE_MESSAGE);
            return false;
        }

        viewModel.getState().setErrorMessage("");
        editAction.save(eventId, form.getEventName(), form.getDescription(), start, end);
        final String error = viewModel.getState().getErrorMessage();
        form.setErrorMessage(error);
        return error.isEmpty();
    }

    private static LocalDateTime orNow(LocalDateTime time) {
        return time == null ? LocalDateTime.now().withSecond(0).withNano(0) : time;
    }

    /**
     * Sets what happens when the user presses Close.
     *
     * @param action what to do; the view does not know how it is being shown
     */
    public void setCloseAction(Runnable action) {
        closeAction = action;
    }

    /**
     * Redraws everything from the view model's current state.
     */
    public void refresh() {
        final ViewEventState state = viewModel.getState();
        titleLabel.setText(state.getName().isEmpty() ? " " : state.getName());
        startLabel.setText(state.getStartText());
        endLabel.setText(state.getEndText());
        authorLabel.setText(state.getAuthorName());
        descriptionArea.setText(state.getDescription());
        attendeesArea.setText(state.getAttendeesText());
        attendingLabel.setText(state.isAttending()
                ? ViewEventViewModel.ATTENDING_TEXT : ViewEventViewModel.NOT_ATTENDING_TEXT);
        errorLabel.setText(state.getErrorMessage().isEmpty() ? " " : state.getErrorMessage());

        attendButton.setText(state.isAttending()
                ? ViewEventViewModel.LEAVE_LABEL : ViewEventViewModel.JOIN_LABEL);
        attendButton.setEnabled(attendAction() != null);

        authorRow.setVisible(state.isAuthor());
        editButton.setVisible(state.isAuthor());
        editButton.setEnabled(editAction != null);
        deleteButton.setVisible(state.isAuthor());
        deleteButton.setEnabled(deleteAction != null);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        refresh();
    }

    void pressAttend() {
        attendButton.doClick();
    }

    void pressEdit() {
        editButton.doClick();
    }

    void pressDelete() {
        deleteButton.doClick();
    }

    void pressClose() {
        closeButton.doClick();
    }

    String getTitleText() {
        return titleLabel.getText();
    }

    String getStartText() {
        return startLabel.getText();
    }

    String getEndText() {
        return endLabel.getText();
    }

    String getAuthorText() {
        return authorLabel.getText();
    }

    String getDescriptionText() {
        return descriptionArea.getText();
    }

    String getAttendeesText() {
        return attendeesArea.getText();
    }

    String getAttendingText() {
        return attendingLabel.getText();
    }

    String getErrorText() {
        return errorLabel.getText();
    }

    String getAttendButtonText() {
        return attendButton.getText();
    }

    boolean isAttendEnabled() {
        return attendButton.isEnabled();
    }

    boolean isEditShown() {
        return editButton.isVisible();
    }

    boolean isEditEnabled() {
        return editButton.isEnabled();
    }

    boolean isDeleteShown() {
        return deleteButton.isVisible();
    }

    boolean isDeleteEnabled() {
        return deleteButton.isEnabled();
    }
}