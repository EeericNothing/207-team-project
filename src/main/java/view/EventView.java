package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import interface_adapter.view_event.ViewEventState;
import interface_adapter.view_event.ViewEventViewModel;
import view.components.Card;
import view.components.PrimaryButton;
import view.components.SecondaryButton;
import view.components.UiTheme;

/**
 * The content of the event dialog: one event's details on a card, and the buttons to act on it.
 *
 * <p>It only draws what the view model's state says and redraws when that state changes; it has
 * no rules of its own and never calls a use case. Joining and leaving are handed in by whoever
 * builds the screen, so this view does not know what they do. Until one is handed in, its button
 * is shown disabled rather than doing nothing when pressed.</p>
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
    private final JButton joinButton = new PrimaryButton(ViewEventViewModel.JOIN_LABEL);
    private final JButton leaveButton = new SecondaryButton(ViewEventViewModel.LEAVE_LABEL);
    private final JButton closeButton = new SecondaryButton(ViewEventViewModel.CLOSE_LABEL);

    private IntConsumer joinAction;
    private IntConsumer leaveAction;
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

        joinButton.addActionListener(event -> run(joinAction));
        leaveButton.addActionListener(event -> run(leaveAction));
        closeButton.addActionListener(event -> closeAction.run());
        refresh();
    }

    private JPanel buildCard() {
        final Card card = new Card();

        titleLabel.setFont(UiTheme.HEADING);
        titleLabel.setForeground(UiTheme.TEXT);
        attendingLabel.setFont(UiTheme.SMALL_BOLD);
        attendingLabel.setForeground(UiTheme.TEXT);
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
        card.add(Box.createVerticalStrut(UiTheme.GAP));
        card.add(buildButtons());
        return card;
    }

    private JPanel buildButtons() {
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        buttons.setOpaque(false);
        buttons.add(leaveButton);
        buttons.add(joinButton);
        buttons.add(closeButton);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        return buttons;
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

    private void run(IntConsumer action) {
        if (action != null) {
            action.accept(viewModel.getState().getEventId());
        }
    }

    /**
     * Sets what happens when the user presses Join.
     *
     * @param action receives the id of the event shown; null leaves Join disabled
     */
    public void setJoinAction(IntConsumer action) {
        joinAction = action;
        refresh();
    }

    /**
     * Sets what happens when the user presses Leave.
     *
     * @param action receives the id of the event shown; null leaves Leave disabled
     */
    public void setLeaveAction(IntConsumer action) {
        leaveAction = action;
        refresh();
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

        joinButton.setVisible(state.isJoinVisible());
        leaveButton.setVisible(state.isLeaveVisible());
        joinButton.setEnabled(joinAction != null);
        leaveButton.setEnabled(leaveAction != null);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        refresh();
    }

    void pressJoin() {
        joinButton.doClick();
    }

    void pressLeave() {
        leaveButton.doClick();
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

    boolean isJoinShown() {
        return joinButton.isVisible();
    }

    boolean isLeaveShown() {
        return leaveButton.isVisible();
    }

    boolean isJoinEnabled() {
        return joinButton.isEnabled();
    }

    boolean isLeaveEnabled() {
        return leaveButton.isEnabled();
    }
}
