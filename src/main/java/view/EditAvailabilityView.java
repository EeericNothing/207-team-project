package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Point;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import interface_adapter.set_availability.SetAvailabilityController;
import interface_adapter.set_availability.SetAvailabilityState;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import view.components.AvailabilityGrid;
import view.components.PrimaryButton;
import view.components.SecondaryButton;
import view.components.UiTheme;
import view.week_grid.WeekWindow;

/** UC4 screen: owns an unsaved draft and observes load/save outcomes through its view model. */
public final class EditAvailabilityView extends JPanel implements PropertyChangeListener {
    private static final long serialVersionUID = 1L;
    private final SetAvailabilityViewModel model;
    private final SetAvailabilityController controller;
    private final AvailabilityGrid grid = new AvailabilityGrid();
    private final JScrollPane scroll = new JScrollPane(grid);
    private final JLabel period = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JButton save = new PrimaryButton(SetAvailabilityViewModel.SAVE_LABEL);
    private final JButton back = new SecondaryButton(SetAvailabilityViewModel.BACK_LABEL);
    private LocalDate loadedStart;
    private LocalDate requestedStart;
    private boolean[] saved = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private boolean[] occupied = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private int revision;
    private boolean loading;
    private Runnable backAction;

    /**
     * Creates the editor.
     *
     * @param model observable presentation state
     * @param controller load/save actions
     */
    public EditAvailabilityView(SetAvailabilityViewModel model, SetAvailabilityController controller) {
        this.model = model;
        this.controller = controller;
        model.addPropertyChangeListener(this);
        setLayout(new BorderLayout(UiTheme.GAP, UiTheme.GAP));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(UiTheme.GAP, UiTheme.GAP, UiTheme.GAP, UiTheme.GAP));
        add(header(), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        final JPanel footer = panel(new BorderLayout());
        final JLabel hint = new JLabel("Click or drag to mark free time. * marks an event you are attending.");
        hint.setFont(UiTheme.SMALL);
        hint.setForeground(UiTheme.TEXT_MUTED);
        footer.add(hint, BorderLayout.NORTH);
        footer.add(status, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
        save.setEnabled(false);
        grid.setConflictConfirmation(free -> confirm(free
                ? "You are marking yourself free during an event you joined. Keep this selection?"
                : "An attended event falls outside your availability. Keep this change?"));
    }

    private JPanel header() {
        final JPanel header = panel(new BorderLayout());
        final JPanel actions = panel(new FlowLayout(FlowLayout.LEFT));
        final JLabel title = new JLabel(SetAvailabilityViewModel.TITLE_LABEL);
        title.setFont(UiTheme.HEADING);
        back.setVisible(false);
        back.addActionListener(event -> {
            if (backAction != null && mayDiscard()) {
                discardChanges();
                backAction.run();
            }
        });
        actions.add(back);
        actions.add(title);
        final JButton cancel = new SecondaryButton(SetAvailabilityViewModel.CANCEL_LABEL);
        cancel.addActionListener(event -> discardChanges());
        save.addActionListener(event -> saveDraft());
        actions.add(cancel);
        actions.add(save);
        header.add(actions, BorderLayout.NORTH);
        final JPanel navigation = panel(new FlowLayout(FlowLayout.LEFT));
        final JButton previous = new SecondaryButton("<");
        previous.addActionListener(event -> navigate(base().minusWeeks(1)));
        final JButton today = new SecondaryButton("Today");
        today.addActionListener(event -> navigate(WeekWindow.containing(LocalDate.now()).getStart()));
        final JButton next = new SecondaryButton(">");
        next.addActionListener(event -> navigate(base().plusWeeks(1)));
        final JButton retry = new SecondaryButton("Reload");
        retry.addActionListener(event -> navigate(base()));
        navigation.add(previous);
        navigation.add(today);
        navigation.add(next);
        navigation.add(retry);
        navigation.add(period);
        header.add(navigation, BorderLayout.SOUTH);
        return header;
    }

    private static JPanel panel(java.awt.LayoutManager layout) {
        final JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public String getViewName() {
        return model.getViewName();
    }

    public void setBackAction(Runnable action) {
        backAction = action;
        back.setVisible(action != null);
    }

    /**
     * Loads a fresh period and prevents saving a stale screen when the read fails.
     *
     * @param start first day requested
     */
    public void openPeriod(LocalDate start) {
        requestedStart = start == null ? WeekWindow.containing(LocalDate.now()).getStart() : start;
        loading = true;
        grid.setEnabled(false);
        save.setEnabled(false);
        controller.load(requestedStart);
        loading = false;
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(new Point(0, 14 * grid.getRowHeight())));
    }

    /** Removes all session-specific selections and event markers on logout. */
    public void reset() {
        loadedStart = null;
        requestedStart = null;
        saved = new boolean[SetAvailabilityState.TOTAL_SLOTS];
        occupied = saved.clone();
        model.setState(new SetAvailabilityState());
        revision = 0;
        grid.load(LocalDate.now(), saved, occupied);
        grid.setEnabled(false);
        save.setEnabled(false);
        period.setText(" ");
        status.setText(" ");
    }

    /** Discards only the draft, with no persistence call. */
    public void discardChanges() {
        if (loadedStart != null) {
            grid.load(loadedStart, saved, occupied);
            status.setText("Changes discarded. Previously saved availability remains in effect.");
        }
    }

    private LocalDate base() {
        return requestedStart == null ? WeekWindow.containing(LocalDate.now()).getStart() : requestedStart;
    }

    private void navigate(LocalDate start) {
        if (mayDiscard()) {
            openPeriod(start);
        }
    }

    private boolean mayDiscard() {
        return loadedStart == null || Arrays.equals(saved, grid.copyDraft())
                || confirm("Discard your unsaved availability changes?");
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Availability",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void saveDraft() {
        if (save.isEnabled() && loadedStart != null) {
            controller.save(loadedStart, grid.copyDraft(), false);
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        final SetAvailabilityState state = model.getState();
        status.setText(state.getStatusMessage());
        status.setForeground(state.isError() ? UiTheme.ERROR : UiTheme.TEXT);
        if (state.getRevision() != revision) {
            revision = state.getRevision();
            loadedStart = state.getPeriodStart();
            saved = state.getSelectedSlots();
            occupied = state.getOccupiedSlots();
            grid.load(loadedStart, saved, occupied);
            grid.setEnabled(true);
            save.setEnabled(true);
            period.setText(loadedStart + " – " + loadedStart.plusDays(6));
        }
        if (loading && state.isError()) {
            // A failed navigation must not allow the previous week's draft to be saved as the requested week.
            grid.setEnabled(false);
            save.setEnabled(false);
        }
        final String warning = state.getConflictWarning();
        if (warning != null) {
            state.setConflictWarning(null);
            if (confirm(warning)) {
                controller.save(loadedStart, grid.copyDraft(), true);
            }
        }
    }

    boolean[] getDraftSlots() {
        return grid.copyDraft();
    }

    String getStatusText() {
        return status.getText();
    }

    void toggleSlotForTest(int index) {
        final boolean[] draft = grid.copyDraft();
        draft[index] = !draft[index];
        grid.load(loadedStart, draft, occupied);
    }

    void pressSaveForTest() {
        saveDraft();
    }
}
