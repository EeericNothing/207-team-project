package view.components;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import interface_adapter.set_availability.SetAvailabilityState;

/** Draft-only editor: pointer gestures never write to persistence. */
public final class AvailabilityGrid extends JTable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE MMM d");
    private final Cells cells = new Cells();
    private LocalDate firstDay = LocalDate.now();
    private boolean[] draft = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private boolean[] occupied = new boolean[SetAvailabilityState.TOTAL_SLOTS];
    private Predicate<Boolean> confirmConflict = markingFree -> true;
    private boolean[] beforeGesture;
    private int anchorRow = -1;
    private int anchorColumn;
    private boolean paintFree;

    /** Creates an initially disabled grid. */
    public AvailabilityGrid() {
        setModel(cells);
        setRowHeight(24);
        setFont(UiTheme.SMALL);
        setGridColor(UiTheme.GRID_LINE);
        setRowSelectionAllowed(false);
        setCellSelectionEnabled(false);
        getTableHeader().setReorderingAllowed(false);
        setDefaultRenderer(Object.class, new CellRenderer());
        setEnabled(false);
        final MouseAdapter gestures = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                begin(event);
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                extend(event.getPoint());
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                finishGesture();
            }
        };
        addMouseListener(gestures);
        addMouseMotionListener(gestures);
    }

    /**
     * Shows a saved snapshot or restores a draft. Callers retain ownership of their arrays.
     *
     * @param start first day displayed
     * @param free selected half-hour cells
     * @param busy attended event markers
     */
    public void load(LocalDate start, boolean[] free, boolean[] busy) {
        firstDay = start;
        draft = free.clone();
        occupied = busy.clone();
        anchorRow = -1;
        cells.fireTableDataChanged();
        for (int column = 0; column < getColumnCount(); column++) {
            getColumnModel().getColumn(column).setHeaderValue(cells.getColumnName(column));
        }
        getTableHeader().repaint();
    }

    public boolean[] copyDraft() {
        return draft.clone();
    }

    /**
     * Sets the UI's keep/undo decision for a gesture touching an attended event.
     *
     * @param decision receives whether any occupied cell is being marked free
     */
    public void setConflictConfirmation(Predicate<Boolean> decision) {
        confirmConflict = decision;
    }

    private void begin(MouseEvent event) {
        if (!isEnabled() || (!SwingUtilities.isLeftMouseButton(event)
                && !SwingUtilities.isRightMouseButton(event))) {
            return;
        }
        final int row = rowAtPoint(event.getPoint());
        final int column = columnAtPoint(event.getPoint());
        if (row < 0 || column < 1) {
            return;
        }
        beforeGesture = draft.clone();
        anchorRow = row;
        anchorColumn = column;
        paintFree = !SwingUtilities.isRightMouseButton(event) && !draft[index(row, column)];
        extend(event.getPoint());
    }

    private void extend(Point point) {
        if (anchorRow < 0) {
            return;
        }
        final int x = Math.max(getCellRect(0, 1, true).x, Math.min(getWidth() - 1, point.x));
        final int y = Math.max(0, Math.min(getRowCount() * getRowHeight() - 1, point.y));
        final int row = rowAtPoint(new Point(x, y));
        final int column = columnAtPoint(new Point(x, y));
        if (row < 0 || column < 1) {
            return;
        }
        draft = beforeGesture.clone();
        for (int day = Math.min(anchorColumn, column); day <= Math.max(anchorColumn, column); day++) {
            for (int time = Math.min(anchorRow, row); time <= Math.max(anchorRow, row); time++) {
                draft[index(time, day)] = paintFree;
            }
        }
        cells.fireTableDataChanged();
    }

    private void finishGesture() {
        if (anchorRow < 0) {
            return;
        }
        anchorRow = -1;
        boolean conflict = false;
        for (int slot = 0; slot < draft.length; slot++) {
            conflict |= occupied[slot] && draft[slot] != beforeGesture[slot];
        }
        if (conflict && !confirmConflict.test(paintFree)) {
            draft = beforeGesture.clone();
            cells.fireTableDataChanged();
        }
    }

    private static int index(int row, int column) {
        return (column - 1) * SetAvailabilityState.SLOTS_PER_DAY + row;
    }

    private final class Cells extends AbstractTableModel {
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
            return column == 0 ? "Time" : DAY.format(firstDay.plusDays(column - 1));
        }

        @Override
        public Object getValueAt(int row, int column) {
            if (column == 0) {
                return LocalTime.MIDNIGHT.plusMinutes(row * 30L).toString();
            }
            final int slot = index(row, column);
            return (draft[slot] ? "Free" : "") + (occupied[slot] ? " *" : "");
        }
    }

    private final class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setForeground(UiTheme.TEXT);
            setBackground(column == 0 ? UiTheme.BACKGROUND
                    : draft[index(row, column)] ? UiTheme.AVAILABILITY_FREE
                    : occupied[index(row, column)] ? UiTheme.AVAILABILITY_EVENT : UiTheme.SURFACE);
            return this;
        }
    }
}
