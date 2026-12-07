package view;

import java.awt.Color;
import java.awt.Component;
import java.time.LocalDate;
import java.time.LocalTime;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import use_case.availability.AvailabilityWeek;

/** Shared presentation of a week; its cells are primitive view data, never entities. */
public class AvailabilityGrid extends JTable {
    private static final long serialVersionUID = 1L;
    private static final int LABEL_COLUMN = 1;
    private final GridModel gridModel = new GridModel();
    private boolean[] selected = new boolean[AvailabilityWeek.SLOT_COUNT];
    private boolean[] occupied = new boolean[AvailabilityWeek.SLOT_COUNT];
    private int[] counts;
    private int total;
    private LocalDate firstDay = LocalDate.now();

    public AvailabilityGrid() {
        setModel(gridModel);
        setRowHeight(24);
        setCellSelectionEnabled(false);
        setDefaultRenderer(Object.class, new CellRenderer());
        getTableHeader().setReorderingAllowed(false);
    }
    public void showSelection(LocalDate firstDay, boolean[] selected, boolean[] occupied) {
        this.firstDay = firstDay;
        this.selected = selected.clone();
        this.occupied = occupied.clone();
        counts = null;
        gridModel.fireTableStructureChanged();
    }
    public void showCounts(LocalDate firstDay, int[] counts, int total) {
        this.firstDay = firstDay;
        this.counts = counts.clone();
        this.total = total;
        gridModel.fireTableStructureChanged();
    }
    public boolean[] getSelectedSlots() {
        return selected.clone();
    }
    public boolean isOccupied(int index) {
        return occupied[index];
    }
    public void setSelectedSlot(int index, boolean value) {
        selected[index] = value;
        gridModel.fireTableDataChanged();
    }
    public int slotIndex(int row, int column) {
        return row < 0 || row >= AvailabilityWeek.SLOTS_PER_DAY || column < LABEL_COLUMN
                || column > AvailabilityWeek.DAYS ? -1 : (column - LABEL_COLUMN) * AvailabilityWeek.SLOTS_PER_DAY + row;
    }

    private final class GridModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        @Override
        public int getRowCount() {
            return AvailabilityWeek.SLOTS_PER_DAY;
        }
        @Override
        public int getColumnCount() {
            return AvailabilityWeek.DAYS + LABEL_COLUMN;
        }
        @Override
        public String getColumnName(int column) {
            return column == 0 ? "Time" : firstDay.plusDays(column - LABEL_COLUMN).toString();
        }
        @Override
        public Object getValueAt(int row, int column) {
            if (column == 0) {
                return LocalTime.MIDNIGHT.plusMinutes(row * 30L).toString();
            }
            final int index = slotIndex(row, column);
            if (counts != null) {
                return counts[index] + "/" + total;
            }
            return (selected[index] ? "Free" : "") + (occupied[index] ? " *" : "");
        }
    }

    private final class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean highlighted,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            final int index = slotIndex(row, column);
            Color background = Color.WHITE;
            if (index >= 0 && counts != null && total > 0) {
                final float fraction = (float) counts[index] / total;
                background = new Color(1.0f - fraction * 0.65f, 1.0f - fraction * 0.2f,
                        1.0f - fraction * 0.55f);
            }
            else if (index >= 0 && selected[index]) {
                background = new Color(170, 225, 185);
            }
            setBackground(background);
            setForeground(Color.BLACK);
            setHorizontalAlignment(CENTER);
            return this;
        }
    }
}
