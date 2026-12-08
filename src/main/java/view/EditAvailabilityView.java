package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import interface_adapter.set_availability.SetAvailabilityController;
import interface_adapter.set_availability.SetAvailabilityState;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import view.components.PrimaryButton;
import view.components.SecondaryButton;
import view.components.UiTheme;
import view.week_grid.WeekWindow;

/**
 * Interactive 7-day availability editor screen for Use Case 4 (Set Up Own Availability).
 *
 * <p>Users can click individual 30-minute slots or drag across ranges to mark free time,
 * click or drag to unselect slots, review attended-event conflict warnings without altering
 * events, cancel unsaved drafts, or save changes across restarts.</p>
 */
public final class EditAvailabilityView extends JPanel implements PropertyChangeListener {

    private static final long serialVersionUID = 1L;
    private static final int PADDING = 20;
    private static final int GAP = 8;
    private static final int ROW_HEIGHT = 24;
    private static final int FIRST_HOUR_ROW = 14;
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("EEE MMM d", Locale.ENGLISH);

    private final SetAvailabilityViewModel viewModel;
    private final SetAvailabilityController controller;
    private final SlotGridTable gridTable = new SlotGridTable();
    private final JScrollPane scrollPane;
    private final JLabel weekRangeLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton backButton = new SecondaryButton(SetAvailabilityViewModel.BACK_LABEL);
    private final JButton saveButton = new PrimaryButton(SetAvailabilityViewModel.SAVE_LABEL);
    private final JButton cancelButton = new SecondaryButton(SetAvailabilityViewModel.CANCEL_LABEL);

    private Runnable backAction;
    private LocalDate loadedPeriodStart;
    private boolean[] savedSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private boolean[] occupiedSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private int lastRevision;

    /**
     * Creates the availability editor view bound to its view model and controller.
     *
     * @param viewModel  the observable availability view model
     * @param controller the controller handling load and save actions
     */
    public EditAvailabilityView(SetAvailabilityViewModel viewModel, SetAvailabilityController controller) {
        this.viewModel = viewModel;
        this.controller = controller;
        viewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(PADDING, GAP));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));

        add(buildHeader(), BorderLayout.NORTH);

        scrollPane = new JScrollPane(gridTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scrollPane.getViewport().setBackground(UiTheme.SURFACE);
        scrollPane.setBackground(UiTheme.SURFACE);
        add(scrollPane, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        final DragSelectionHandler dragHandler = new DragSelectionHandler();
        gridTable.addMouseListener(dragHandler);
        gridTable.addMouseMotionListener(dragHandler);
    }

    private JPanel buildHeader() {
        final JPanel header = clearPanel(new BorderLayout(PADDING, GAP));

        final JPanel titleRow = clearPanel(new BorderLayout());
        titleRow.setLayout(new BoxLayout(titleRow, BoxLayout.X_AXIS));;
        final JLabel title = new JLabel(SetAvailabilityViewModel.TITLE_LABEL);
        title.setFont(UiTheme.HEADING);
        title.setForeground(UiTheme.TEXT);

        backButton.setVisible(false);
        backButton.addActionListener(event -> {
            if (backAction != null && confirmDiscardIfDirty("Leave availability editor")) {
                backAction.run();
            }
        });
        cancelButton.addActionListener(event -> discardChanges());
        saveButton.addActionListener(event -> saveDraft());
        final int buttonHeight = Math.max(
            cancelButton.getPreferredSize().height,
            saveButton.getPreferredSize().height);
        cancelButton.setPreferredSize(new Dimension(cancelButton.getPreferredSize().width, buttonHeight));
        saveButton.setPreferredSize(new Dimension(saveButton.getPreferredSize().width, buttonHeight));
        backButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        title.setAlignmentY(Component.CENTER_ALIGNMENT);
        cancelButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        saveButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        titleRow.add(backButton);
        titleRow.add(Box.createHorizontalStrut(GAP));
        titleRow.add(title);
        titleRow.add(Box.createHorizontalGlue());
        titleRow.add(cancelButton);
        titleRow.add(Box.createHorizontalStrut(GAP));
        titleRow.add(saveButton);
        
        final JButton previous = new SecondaryButton(SetAvailabilityViewModel.PREVIOUS_WEEK_LABEL);
        previous.addActionListener(event -> shiftWeek(-1));
        final JButton today = new SecondaryButton(SetAvailabilityViewModel.THIS_WEEK_LABEL);
        today.addActionListener(event -> navigateToPeriod(WeekWindow.containing(LocalDate.now()).getStart()));
        final JButton next = new SecondaryButton(SetAvailabilityViewModel.NEXT_WEEK_LABEL);
        next.addActionListener(event -> shiftWeek(1));

        final JPanel navButtons = clearPanel(new FlowLayout(FlowLayout.LEFT, GAP / 2, 0));
        navButtons.add(previous);
        navButtons.add(today);
        navButtons.add(next);

        weekRangeLabel.setFont(UiTheme.SMALL_BOLD);
        weekRangeLabel.setForeground(UiTheme.TEXT);

        final JPanel navRow = clearPanel(new BorderLayout(PADDING, 0));
        navRow.add(navButtons, BorderLayout.WEST);
        navRow.add(weekRangeLabel, BorderLayout.CENTER);

        header.add(titleRow, BorderLayout.NORTH);
        header.add(navRow, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildFooter() {
        final JPanel footer = clearPanel(new BorderLayout(0, GAP / 2));
        final JLabel hint = new JLabel(
                "Click a slot or drag across slots to mark free/busy. '*' marks an event you are attending.");
        hint.setFont(UiTheme.SMALL);
        hint.setForeground(UiTheme.TEXT_MUTED);

        statusLabel.setFont(UiTheme.SMALL);
        statusLabel.setForeground(UiTheme.TEXT);

        footer.add(hint, BorderLayout.NORTH);
        footer.add(statusLabel, BorderLayout.SOUTH);
        return footer;
    }

    private static JPanel clearPanel(java.awt.LayoutManager layout) {
        final JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    /**
     * Connects the Back to calendar button.
     *
     * @param action callback that returns to the calendar screen
     */
    public void setBackAction(Runnable action) {
        this.backAction = action;
        backButton.setVisible(action != null);
    }

    /**
     * Opens the editor for the 7-day period starting on {@code periodStart}.
     *
     * @param periodStart first day of the period to load
     */
    public void openPeriod(LocalDate periodStart) {
        final LocalDate target = periodStart == null
                ? WeekWindow.containing(LocalDate.now()).getStart() : periodStart;
        controller.load(target);
        SwingUtilities.invokeLater(() -> scrollPane.getViewport().setViewPosition(
                new Point(0, FIRST_HOUR_ROW * ROW_HEIGHT)));
    }

    /**
     * Clears any displayed availability when logging out.
     */
    public void reset() {
        loadedPeriodStart = null;
        lastRevision = 0;
        savedSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];
        occupiedSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];
        viewModel.setState(new SetAvailabilityState());
        gridTable.load(LocalDate.now(), savedSlots, occupiedSlots);
        weekRangeLabel.setText(" ");
        statusLabel.setText(" ");
    }

    /**
     * Restores the grid to the last saved state without touching storage (Extension 7a).
     */
    public void discardChanges() {
        if (loadedPeriodStart != null) {
            gridTable.load(loadedPeriodStart, savedSlots, occupiedSlots);
            statusLabel.setForeground(UiTheme.TEXT_MUTED);
            statusLabel.setText("Changes discarded. Previously saved availability remains in effect.");
        }
    }

    private void saveDraft() {
        if (loadedPeriodStart != null) {
            controller.save(loadedPeriodStart, gridTable.copyDraftSlots(), false);
        }
    }

    private void shiftWeek(int deltaWeeks) {
        final LocalDate base = loadedPeriodStart == null
                ? WeekWindow.containing(LocalDate.now()).getStart() : loadedPeriodStart;
        navigateToPeriod(base.plusWeeks(deltaWeeks));
    }

    private void navigateToPeriod(LocalDate nextStart) {
        if (confirmDiscardIfDirty("Switch period")) {
            controller.load(nextStart);
        }
    }

    private boolean confirmDiscardIfDirty(String title) {
        if (loadedPeriodStart == null || Arrays.equals(savedSlots, gridTable.copyDraftSlots())) {
            return true;
        }
        return JOptionPane.showConfirmDialog(
                this,
                "You have unsaved availability changes. Discard them?",
                title,
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final SetAvailabilityState state = viewModel.getState();
        statusLabel.setText(state.getStatusMessage());
        if (state.isError()) {
            statusLabel.setForeground(UiTheme.ERROR);
        }
        else if (state.isSaved()) {
            statusLabel.setForeground(UiTheme.SUCCESS);
        }
        else {
            statusLabel.setForeground(UiTheme.TEXT);
        }

        if (state.getRevision() != lastRevision) {
            lastRevision = state.getRevision();
            loadedPeriodStart = state.getPeriodStart();
            savedSlots = state.getSelectedSlots();
            occupiedSlots = state.getOccupiedSlots();
            gridTable.load(loadedPeriodStart, savedSlots, occupiedSlots);
            weekRangeLabel.setText(WeekWindow.containing(loadedPeriodStart).getLabel());
        }

        if (state.getConflictWarning() != null) {
            final String warning = state.getConflictWarning();
            state.setConflictWarning(null);
            final int choice = JOptionPane.showConfirmDialog(
                    this, warning, "Event conflict", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.OK_OPTION && loadedPeriodStart != null) {
                controller.save(loadedPeriodStart, gridTable.copyDraftSlots(), true);
            }
        }
    }

    boolean[] getDraftSlots() {
        return gridTable.copyDraftSlots();
    }

    String getStatusText() {
        return statusLabel.getText();
    }

    void toggleSlotForTest(int slotIndex) {
        final boolean[] draft = gridTable.copyDraftSlots();
        draft[slotIndex] = !draft[slotIndex];
        gridTable.load(loadedPeriodStart, draft, occupiedSlots);
    }

    void pressSaveForTest() {
        saveDraft();
    }

    private final class DragSelectionHandler extends MouseAdapter {
        private int anchorSlot = -1;
        private boolean targetValue;
        private boolean[] snapshotBeforeDrag;

        @Override
        public void mousePressed(MouseEvent event) {
            if (loadedPeriodStart == null) {
                return;
            }
            final int slot = slotAtPoint(event.getPoint());
            if (slot < 0) {
                return;
            }
            anchorSlot = slot;
            snapshotBeforeDrag = gridTable.copyDraftSlots();
            targetValue = SwingUtilities.isRightMouseButton(event) ? false : !snapshotBeforeDrag[slot];
            applyRange(anchorSlot, anchorSlot);
        }

        @Override
        public void mouseDragged(MouseEvent event) {
            if (anchorSlot < 0) {
                return;
            }
            final int clampedSlot = clampedSlotAtPoint(event.getPoint());
            if (clampedSlot >= 0) {
                applyRange(anchorSlot, clampedSlot);
            }
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            if (anchorSlot < 0) {
                return;
            }
            final boolean[] after = gridTable.copyDraftSlots();
            for (int i = 0; i < after.length; i++) {
                if (occupiedSlots[i] && snapshotBeforeDrag[i] != after[i]) {
                    final String warning = after[i]
                            ? "You are marking yourself free during an event you joined. "
                            + "Keep this selection? The event will stay unchanged."
                            : "An event you are attending now falls outside your availability. "
                            + "Keep this change? The event itself will stay unchanged.";
                    final int choice = JOptionPane.showConfirmDialog(
                            EditAvailabilityView.this, warning, "Event conflict",
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (choice != JOptionPane.OK_OPTION) {
                        gridTable.load(loadedPeriodStart, snapshotBeforeDrag, occupiedSlots);
                    }
                    break;
                }
            }
            anchorSlot = -1;
        }

        private void applyRange(int fromSlot, int toSlot) {
            final boolean[] updated = snapshotBeforeDrag.clone();
            final int low = Math.min(fromSlot, toSlot);
            final int high = Math.max(fromSlot, toSlot);
            for (int i = low; i <= high; i++) {
                updated[i] = targetValue;
            }
            gridTable.load(loadedPeriodStart, updated, occupiedSlots);
        }

        private int slotAtPoint(Point point) {
            return gridTable.slotIndex(gridTable.rowAtPoint(point), gridTable.columnAtPoint(point));
        }

        private int clampedSlotAtPoint(Point point) {
            final Rectangle firstCell = gridTable.getCellRect(0, 1, true);
            final Rectangle lastCell = gridTable.getCellRect(
                    gridTable.getRowCount() - 1, gridTable.getColumnCount() - 1, true);
            final int clampedX = Math.max(firstCell.x, Math.min(lastCell.x + lastCell.width - 1, point.x));
            final int clampedY = Math.max(0, Math.min(lastCell.y + lastCell.height - 1, point.y));
            return gridTable.slotIndex(
                    gridTable.rowAtPoint(new Point(clampedX, clampedY)),
                    gridTable.columnAtPoint(new Point(clampedX, clampedY)));
        }
    }

    private static final class SlotGridTable extends JTable {
        private static final long serialVersionUID = 1L;
        private static final int TIME_COL = 0;

        private final SlotTableModel tableModel = new SlotTableModel();
        private LocalDate periodStart = LocalDate.now();
        private boolean[] draftSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];
        private boolean[] eventSlots = new boolean[SetAvailabilityState.TOTAL_SLOTS];

        private SlotGridTable() {
            setModel(tableModel);
            setRowHeight(ROW_HEIGHT);
            setCellSelectionEnabled(false);
            setRowSelectionAllowed(false);
            setGridColor(UiTheme.GRID_LINE);
            setFont(UiTheme.SMALL);
            getTableHeader().setReorderingAllowed(false);
            getTableHeader().setFont(UiTheme.SMALL_BOLD);
            setDefaultRenderer(Object.class, new SlotCellRenderer());
        }

        private void load(LocalDate start, boolean[] selected, boolean[] occupied) {
            this.periodStart = start;
            this.draftSlots = selected.clone();
            this.eventSlots = occupied.clone();
            tableModel.fireTableStructureChanged();
        }

        private boolean[] copyDraftSlots() {
            return draftSlots.clone();
        }

        private int slotIndex(int row, int column) {
            if (row < 0 || row >= SetAvailabilityState.SLOTS_PER_DAY
                    || column <= TIME_COL || column > SetAvailabilityState.DAYS) {
                return -1;
            }
            return (column - 1) * SetAvailabilityState.SLOTS_PER_DAY + row;
        }

        private final class SlotTableModel extends AbstractTableModel {
            private static final long serialVersionUID = 1L;

            @Override
            public int getRowCount() {
                return SetAvailabilityState.SLOTS_PER_DAY;
            }

            @Override
            public int getColumnCount() {
                return SetAvailabilityState.DAYS + 1;
            }

            @Override
            public String getColumnName(int column) {
                return column == TIME_COL ? "Time" : DAY_FORMAT.format(periodStart.plusDays(column - 1));
            }

            @Override
            public Object getValueAt(int row, int column) {
                if (column == TIME_COL) {
                    return LocalTime.MIDNIGHT.plusMinutes(row * 30L).toString();
                }
                final int index = slotIndex(row, column);
                final boolean free = draftSlots[index];
                final boolean hasEvent = eventSlots[index];
                if (free && hasEvent) {
                    return "Free *";
                }
                if (free) {
                    return "Free";
                }
                return hasEvent ? "*" : "";
            }
        }

        private final class SlotCellRenderer extends DefaultTableCellRenderer {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                final int index = slotIndex(row, column);
                Color bg = UiTheme.SURFACE;
                if (index >= 0) {
                    if (draftSlots[index]) {
                        bg = UiTheme.AVAILABILITY_FREE;
                    }
                    else if (eventSlots[index]) {
                        bg = UiTheme.AVAILABILITY_EVENT;
                    }
                }
                else {
                    bg = UiTheme.BACKGROUND;
                }
                setBackground(bg);
                setForeground(UiTheme.TEXT);
                return this;
            }
        }
    }
}
