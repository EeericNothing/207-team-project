package view;

import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import interface_adapter.view_event.ViewEventViewModel;
import view.components.UiTheme;

/**
 * The form the author fills in to change an event: its name, description, start and end.
 *
 * <p>It starts from the event's current details and lays its fields out the same way as the
 * Add Event window. It only reads what was chosen; whether the changes are allowed (a name is
 * given, the end is after the start, the user is the author) is decided by the Modify Event use
 * case. The one thing it cannot hand on is a day that does not exist, such as February 30, so
 * reading such a date throws instead.</p>
 *
 * <p>It is a plain panel, so it can be built and filled in without a display; {@link EventView}
 * decides how it is shown.</p>
 */
public class EventEditForm extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int NAME_COLUMNS = 24;
    private static final int DESCRIPTION_ROWS = 4;
    private static final int DESCRIPTION_COLUMNS = 24;
    private static final int PADDING = 20;
    private static final int CELL_GAP = 7;
    private static final int DATE_GAP = 5;
    private static final int YEARS_AROUND = 5;
    private static final int MONTHS = 12;
    private static final int MAX_DAYS = 31;
    private static final int MINUTES_PER_SLOT = 30;
    private static final int MINUTES_PER_DAY = 24 * 60;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final JTextField nameField = new JTextField(NAME_COLUMNS);
    private final JTextArea descriptionArea = new JTextArea(DESCRIPTION_ROWS, DESCRIPTION_COLUMNS);
    private final DateFields startDate;
    private final DateFields endDate;
    private final JComboBox<LocalTime> startTime;
    private final JComboBox<LocalTime> endTime;
    private final JLabel errorLabel = new JLabel(" ");

    /**
     * Builds the form filled in with an event's current details.
     *
     * @param name        the event's name
     * @param description the event's description, which may be empty
     * @param start       when the event starts
     * @param end         when the event ends
     */
    public EventEditForm(String name, String description, LocalDateTime start, LocalDateTime end) {
        super(new GridBagLayout());
        setBackground(UiTheme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));

        final int firstYear = Math.min(start.getYear(), end.getYear()) - YEARS_AROUND;
        final int lastYear = Math.max(start.getYear(), end.getYear()) + YEARS_AROUND;
        startDate = new DateFields(firstYear, lastYear);
        endDate = new DateFields(firstYear, lastYear);
        startTime = timeDropdown();
        endTime = timeDropdown();

        nameField.setText(name);
        descriptionArea.setText(description);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        setStart(start);
        setEnd(end);

        errorLabel.setFont(UiTheme.SMALL);
        errorLabel.setForeground(UiTheme.ERROR);

        int row = 0;
        addRow(row++, ViewEventViewModel.NAME_FIELD_LABEL, nameField);
        addRow(row++, ViewEventViewModel.DESCRIPTION_FIELD_LABEL, new JScrollPane(descriptionArea));
        addRow(row++, ViewEventViewModel.START_DATE_LABEL, startDate.panel);
        addRow(row++, ViewEventViewModel.START_TIME_LABEL, startTime);
        addRow(row++, ViewEventViewModel.END_DATE_LABEL, endDate.panel);
        addRow(row++, ViewEventViewModel.END_TIME_LABEL, endTime);
        addRow(row, "", errorLabel);
    }

    private void addRow(int row, String label, JComponent field) {
        final GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(CELL_GAP, CELL_GAP, CELL_GAP, CELL_GAP);
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.WEST;

        final JLabel heading = new JLabel(label);
        heading.setFont(UiTheme.LABEL);
        heading.setForeground(UiTheme.TEXT);
        constraints.gridx = 0;
        add(heading, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        add(field, constraints);
    }

    /**
     * Makes a list of times every half hour, shown the way the Add Event window shows them.
     */
    private static JComboBox<LocalTime> timeDropdown() {
        final JComboBox<LocalTime> dropdown = new JComboBox<>();
        for (int minutes = 0; minutes < MINUTES_PER_DAY; minutes += MINUTES_PER_SLOT) {
            dropdown.addItem(LocalTime.MIDNIGHT.plusMinutes(minutes));
        }
        dropdown.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof LocalTime) {
                    setText(TIME_FORMAT.format((LocalTime) value));
                }
                return this;
            }
        });
        dropdown.setFont(UiTheme.LABEL);
        return dropdown;
    }

    /**
     * Selects a time, adding it to the list first if it is not on the half hour, so an event made
     * elsewhere at, say, 9:15 keeps its time when only its name is changed.
     */
    private static void selectTime(JComboBox<LocalTime> dropdown, LocalTime time) {
        final LocalTime wanted = time.truncatedTo(ChronoUnit.MINUTES);
        int index = 0;
        while (index < dropdown.getItemCount() && dropdown.getItemAt(index).isBefore(wanted)) {
            index++;
        }
        if (index == dropdown.getItemCount() || !dropdown.getItemAt(index).equals(wanted)) {
            dropdown.insertItemAt(wanted, index);
        }
        dropdown.setSelectedIndex(index);
    }

    /**
     * Shows a message under the fields, for example why the last save did not work.
     *
     * @param message what to show; null or empty clears it
     */
    public void setErrorMessage(String message) {
        errorLabel.setText(message == null || message.isEmpty() ? " " : message);
    }

    /**
     * Returns the name typed.
     *
     * @return the name, exactly as typed
     */
    public String getEventName() {
        return nameField.getText();
    }

    /**
     * Returns the description typed.
     *
     * @return the description, exactly as typed
     */
    public String getDescription() {
        return descriptionArea.getText();
    }

    /**
     * Returns the start chosen.
     *
     * @return the start
     * @throws DateTimeException if the chosen day does not exist
     */
    public LocalDateTime getStart() {
        return LocalDateTime.of(startDate.getDate(), (LocalTime) startTime.getSelectedItem());
    }

    /**
     * Returns the end chosen.
     *
     * @return the end
     * @throws DateTimeException if the chosen day does not exist
     */
    public LocalDateTime getEnd() {
        return LocalDateTime.of(endDate.getDate(), (LocalTime) endTime.getSelectedItem());
    }

    void setEventName(String name) {
        nameField.setText(name);
    }

    void setDescription(String description) {
        descriptionArea.setText(description);
    }

    final void setStart(LocalDateTime start) {
        startDate.setDate(start.toLocalDate());
        selectTime(startTime, start.toLocalTime());
    }

    final void setEnd(LocalDateTime end) {
        endDate.setDate(end.toLocalDate());
        selectTime(endTime, end.toLocalTime());
    }

    /**
     * Picks a day by its parts, which may not make a real date, as a user could.
     */
    void selectStartDay(int year, int month, int day) {
        startDate.select(year, month, day);
    }

    String getErrorText() {
        return errorLabel.getText();
    }

    /**
     * A year, a month and a day to pick, side by side.
     */
    private static final class DateFields {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, DATE_GAP, 0));
        private final JComboBox<Integer> year = new JComboBox<>();
        private final JComboBox<Integer> month = new JComboBox<>();
        private final JComboBox<Integer> day = new JComboBox<>();

        private DateFields(int firstYear, int lastYear) {
            for (int value = firstYear; value <= lastYear; value++) {
                year.addItem(value);
            }
            for (int value = 1; value <= MONTHS; value++) {
                month.addItem(value);
            }
            for (int value = 1; value <= MAX_DAYS; value++) {
                day.addItem(value);
            }
            year.setFont(UiTheme.LABEL);
            month.setFont(UiTheme.LABEL);
            day.setFont(UiTheme.LABEL);

            panel.setOpaque(false);
            panel.add(new JLabel(ViewEventViewModel.YEAR_LABEL));
            panel.add(year);
            panel.add(new JLabel(ViewEventViewModel.MONTH_LABEL));
            panel.add(month);
            panel.add(new JLabel(ViewEventViewModel.DAY_LABEL));
            panel.add(day);
        }

        private void setDate(LocalDate date) {
            select(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
        }

        private void select(int yearValue, int monthValue, int dayValue) {
            year.setSelectedItem(yearValue);
            month.setSelectedItem(monthValue);
            day.setSelectedItem(dayValue);
        }

        /**
         * Returns the day picked.
         *
         * @throws DateTimeException if there is no such day
         */
        private LocalDate getDate() {
            return LocalDate.of((Integer) year.getSelectedItem(), (Integer) month.getSelectedItem(),
                    (Integer) day.getSelectedItem());
        }
    }
}