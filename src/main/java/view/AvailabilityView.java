package view;

import java.awt.BorderLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import interface_adapter.availability.AvailabilityController;
import interface_adapter.availability.AvailabilityState;
import interface_adapter.availability.AvailabilityViewModel;
import view.components.SecondaryButton;

/** UC4's editable draft. Loading, cancelling and failed writes cannot overwrite stored availability. */
public class AvailabilityView extends JPanel {
    private static final long serialVersionUID = 1L;
    private final AvailabilityViewModel model;
    private final AvailabilityController controller;
    private final AvailabilityGrid grid = new AvailabilityGrid();
    private final JTextField week = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel status = new JLabel("Choose a week and load your availability.");
    private final JButton save = new JButton("Save");
    private final JButton backButton = new SecondaryButton("Back to calendar");
    private Runnable backAction;
    private boolean[] saved = grid.getSelectedSlots();
    private boolean[] occupied = grid.getSelectedSlots();
    private String loadedWeek;
    private int revision;

    public AvailabilityView(AvailabilityViewModel model, AvailabilityController controller) {
        super(new BorderLayout());
        this.model = model;
        this.controller = controller;
        final JPanel top = new JPanel();
        final JButton load = new JButton("Load week");
        final JButton cancel = new JButton("Cancel changes");
        backButton.setVisible(false);
        backButton.addActionListener(event -> {
            if (backAction != null && confirmDiscardIfDirty("Return to calendar")) {
                backAction.run();
            }
        });
        top.add(backButton);
        top.add(new JLabel("First day (YYYY-MM-DD)"));
        top.add(week);
        top.add(load);
        top.add(save);
        top.add(cancel);
        save.setEnabled(false);
        load.addActionListener(event -> {
            if (confirmDiscardIfDirty("Load week")) {
                controller.load(week.getText());
            }
        });
        save.addActionListener(event -> controller.save(loadedWeek, grid.getSelectedSlots(), false));
        cancel.addActionListener(event -> {
            if (loadedWeek != null) {
                grid.showSelection(LocalDate.parse(loadedWeek), saved, occupied);
                status.setText("Changes discarded. Previously saved availability remains in effect.");
            }
        });
        final MouseAdapter selection = new SelectionHandler();
        grid.addMouseListener(selection);
        grid.addMouseMotionListener(selection);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(grid), BorderLayout.CENTER);
        final JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(new JLabel("Click to toggle. Drag to mark free; right-drag to clear. * = attended event."),
                BorderLayout.NORTH);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
        model.addPropertyChangeListener(event -> update());
    }

    public String getViewName() {
        return model.getViewName();
    }

    public void setBackAction(Runnable action) {
        this.backAction = action;
        backButton.setVisible(action != null);
    }

    public void openWeek(LocalDate firstDay) {
        final LocalDate target = firstDay == null ? LocalDate.now() : firstDay;
        week.setText(target.toString());
        controller.load(target.toString());
    }

    private boolean confirmDiscardIfDirty(String dialogTitle) {
        return loadedWeek == null || java.util.Arrays.equals(saved, grid.getSelectedSlots())
                || JOptionPane.showConfirmDialog(this, "Discard the unsaved changes?", dialogTitle,
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    public void reset() {
        loadedWeek = null;
        revision = 0;
        model.setState(new AvailabilityState());
        saved = new boolean[saved.length];
        occupied = new boolean[saved.length];
        week.setText(LocalDate.now().toString());
        grid.showSelection(LocalDate.now(), saved, occupied);
        save.setEnabled(false);
        status.setText(model.getState().getMessage());
    }

    private void update() {
        final AvailabilityState state = model.getState();
        status.setText(state.getMessage());
        if (state.getRevision() != revision) {
            revision = state.getRevision();
            loadedWeek = state.getFirstDay();
            saved = state.getSelected();
            occupied = state.getOccupied();
            grid.showSelection(LocalDate.parse(loadedWeek), saved, occupied);
            save.setEnabled(true);
        }
        if (state.isConfirmationRequired()) {
            state.setConfirmationRequired(false);
            if (JOptionPane.showConfirmDialog(this, state.getMessage(), "Event conflict",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                controller.save(loadedWeek, grid.getSelectedSlots(), true);
            }
        }
    }

    private final class SelectionHandler extends MouseAdapter {
        private int first = -1;
        private boolean dragging;
        private boolean clear;
        private boolean[] before;

        @Override
        public void mousePressed(MouseEvent event) {
            if (loadedWeek != null) {
                first = index(event.getPoint());
                dragging = false;
                clear = SwingUtilities.isRightMouseButton(event);
                before = grid.getSelectedSlots();
            }
        }
        @Override
        public void mouseDragged(MouseEvent event) {
            if (first < 0) {
                return;
            }
            dragging = true;
            // Clamp the gesture at the visible grid's edges.
            final java.awt.Rectangle firstCell = grid.getCellRect(0, 1, true);
            final java.awt.Rectangle lastCell = grid.getCellRect(grid.getRowCount() - 1,
                    grid.getColumnCount() - 1, true);
            final Point point = new Point(
                    Math.max(firstCell.x, Math.min(lastCell.x + lastCell.width - 1, event.getX())),
                    Math.max(0, Math.min(lastCell.y + lastCell.height - 1, event.getY())));
            final int last = index(point);
            if (last >= 0) {
                grid.showSelection(LocalDate.parse(loadedWeek), before, occupied);
                for (int slot = Math.min(first, last); slot <= Math.max(first, last); slot++) {
                    grid.setSelectedSlot(slot, !clear);
                }
            }
        }
        @Override
        public void mouseReleased(MouseEvent event) {
            if (first < 0) {
                return;
            }
            if (!dragging) {
                grid.setSelectedSlot(first, !before[first]);
            }
            final boolean[] after = grid.getSelectedSlots();
            for (int slot = 0; slot < after.length; slot++) {
                if (occupied[slot] && before[slot] != after[slot]) {
                    final String warning = after[slot] ? "You are marking yourself free during an attended event."
                            : "An attended event will fall outside your availability.";
                    if (JOptionPane.showConfirmDialog(AvailabilityView.this,
                            warning + " Keep this selection? The event will stay unchanged.", "Event conflict",
                            JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                        grid.showSelection(LocalDate.parse(loadedWeek), before, occupied);
                    }
                    break;
                }
            }
            first = -1;
        }
        private int index(Point point) {
            return grid.slotIndex(grid.rowAtPoint(point), grid.columnAtPoint(point));
        }
    }
}
