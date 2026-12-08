package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Window;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.time.LocalTime;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JDialog;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityState;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import view.components.SecondaryButton;
import view.components.UiTheme;
import view.week_grid.EventSelectionListener;
import view.week_grid.LaidOutBlock;
import view.week_grid.WeekGridPanel;
import view.week_grid.WeekWindow;
import interface_adapter.event.AddEventController;

/**
 * The screen that shows one shared calendar: its name, its id, a week of its events as a
 * grid, and its members.
 *
 * <p>It only draws what the view model's state says and redraws when that state changes;
 * it never calls a use case and has no rules of its own. Which week is on show is the one
 * thing it remembers itself, because moving between weeks changes only what is drawn, not
 * what is stored. Opening a calendar shows the week that holds today.</p>
 */
public class CalendarView extends JPanel implements PropertyChangeListener {

    private static final long serialVersionUID = 1L;
    private static final int GAP = 8;
    private static final int PADDING = 20;
    private static final int MEMBER_LIST_WIDTH = 180;
    private static final int MEMBER_LIST_HEIGHT = 100;
    private static final int FIRST_HOUR_SHOWN = 7;

    private final String viewName;
    private final CalendarViewModel calendarViewModel;
    private final Clock clock;

    private final JLabel calendarNameLabel = new JLabel(" ");
    private final JLabel calendarIdLabel = new JLabel(" ", SwingConstants.RIGHT);
    private final JLabel weekLabel = new JLabel(" ", SwingConstants.CENTER);
    private final DefaultListModel<String> memberListModel = new DefaultListModel<>();
    private final JButton logOutButton = new SecondaryButton(CalendarViewModel.LOGOUT_LABEL);
    private final JButton leaveCalendarButton = new SecondaryButton(CalendarViewModel.LEAVE_CALENDAR_LABEL);
    private final JButton editAvailabilityButton = new SecondaryButton("Edit availability");
    private final JButton filterButton = new SecondaryButton(FilterAvailabilityViewModel.FILTER_BUTTON_LABEL);
    private final JPopupMenu filterMenu = new JPopupMenu();
    private final JButton addEventButton = new SecondaryButton("Add Event");
    private AddEventController addEventController;
    private FilterAvailabilityController filterAvailabilityController;
    private FilterAvailabilityViewModel filterAvailabilityViewModel;
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel notificationStatus = new JLabel(" ");
    private final WeekGridPanel weekGrid;
    private final JScrollPane gridScrollPane;
    private final CalendarSidebar sidebar;

    private Map<Integer, String> sharedCalendars = Map.of();
    private Runnable openPersonalCalendar = () -> { };
    private IntConsumer openSharedCalendar = id -> { };
    private Runnable showCreateDialog = () -> { };
    private Runnable showJoinDialog = () -> { };
    private Consumer<LocalDate> openEditAvailability;
    private IntConsumer leaveCalendar;
    private Runnable refreshAction = () -> { };

    private WeekWindow week;
    private Integer shownCalendarId;

    /**
     * Builds the screen and starts listening to its view model.
     *
     * @param calendarViewModel the state this screen shows
     */
    public CalendarView(CalendarViewModel calendarViewModel) {
        this(calendarViewModel, Clock.systemDefaultZone());
    }

    /**
     * Builds the screen with a clock of the caller's choosing, so tests can decide what today is.
     *
     * @param calendarViewModel the state this screen shows
     * @param clock             tells what day it is
     */
    public CalendarView(CalendarViewModel calendarViewModel, Clock clock) {
        this.calendarViewModel = calendarViewModel;
        this.clock = clock;
        this.viewName = calendarViewModel.getViewName();
        calendarViewModel.addPropertyChangeListener(this);

        this.week = WeekWindow.containing(today());
        this.weekGrid = new WeekGridPanel(week, today());
        this.gridScrollPane = new JScrollPane(weekGrid);
        gridScrollPane.getVerticalScrollBar().setUnitIncrement(WeekGridPanel.getHourHeight() / 2);
        // The day headings are drawn at the top of whatever is on show, so the whole
        // visible grid has to be repainted as it scrolls rather than shifted in place.
        gridScrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        weekLabel.setText(week.getLabel());
        sidebar = new CalendarSidebar(
                () -> openPersonalCalendar.run(),
                id -> openSharedCalendar.accept(id),
                () -> showCreateDialog.run(),
                () -> showJoinDialog.run());

        calendarNameLabel.setFont(UiTheme.HEADING);
        calendarNameLabel.setForeground(UiTheme.TEXT);
        calendarIdLabel.setFont(UiTheme.SMALL);
        calendarIdLabel.setForeground(UiTheme.TEXT_MUTED);
        weekLabel.setFont(UiTheme.SMALL_BOLD);
        weekLabel.setForeground(UiTheme.TEXT);

        setLayout(new BorderLayout(PADDING, PADDING));
        setBackground(UiTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
        add(buildTop(), BorderLayout.NORTH);
        add(sidebar, BorderLayout.WEST);
        add(framed(gridScrollPane), BorderLayout.CENTER);
        add(buildMembers(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);
        scrollToMorning();
    }

    /**
     * Puts a scrolling area on a white surface with a quiet outline, so that it reads as
     * one panel rather than as a sunken hole in the window.
     *
     * @param scrollPane the area to frame
     * @return the framed area
     */
    private static JScrollPane framed(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scrollPane.getViewport().setBackground(UiTheme.SURFACE);
        scrollPane.setBackground(UiTheme.SURFACE);
        return scrollPane;
    }

    /**
     * Creates a panel that lets what is behind it show through.
     *
     * @param layout how to arrange its contents
     * @return the panel
     */
    private static JPanel clearPanel(java.awt.LayoutManager layout) {
        final JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private JPanel buildTop() {
        final JPanel header = clearPanel(new BorderLayout(PADDING, PADDING));
        header.add(calendarNameLabel, BorderLayout.CENTER);
        final JPanel headerActions = clearPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        leaveCalendarButton.setVisible(false);
        leaveCalendarButton.addActionListener(event -> confirmLeaveCalendar());
        editAvailabilityButton.setVisible(false);
        editAvailabilityButton.addActionListener(event -> {
            if (openEditAvailability != null) {
                openEditAvailability.accept(week.getStart());
            }
        });
        filterButton.setVisible(false);
        filterButton.addActionListener(event -> openFilterDropdown());
        headerActions.add(calendarIdLabel);
        headerActions.add(editAvailabilityButton);
        headerActions.add(filterButton);
        headerActions.add(leaveCalendarButton);
        headerActions.add(logOutButton);
        header.add(headerActions, BorderLayout.EAST);

        final JButton previous = new SecondaryButton(CalendarViewModel.PREVIOUS_WEEK_LABEL);
        previous.addActionListener(event -> showPreviousWeek());
        final JButton thisWeek = new SecondaryButton(CalendarViewModel.THIS_WEEK_LABEL);
        thisWeek.addActionListener(event -> showThisWeek());
        final JButton next = new SecondaryButton(CalendarViewModel.NEXT_WEEK_LABEL);
        next.addActionListener(event -> showNextWeek());
        final JPanel buttons = clearPanel(new FlowLayout(FlowLayout.LEFT, GAP / 2, 0));
        buttons.add(previous);
        buttons.add(thisWeek);
        buttons.add(next);

        final JPanel navigation = clearPanel(new BorderLayout(PADDING, PADDING));
        navigation.add(buttons, BorderLayout.WEST);
        navigation.add(weekLabel, BorderLayout.CENTER);

        final JPanel top = clearPanel(new BorderLayout(PADDING, PADDING));
        top.add(header, BorderLayout.NORTH);
        top.add(navigation, BorderLayout.CENTER);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, GAP, 0));
        return top;
    }

    private JPanel buildMembers() {
        final JPanel panel = new JPanel(new BorderLayout(0, GAP / 2));

        final JPanel heading = new JPanel(new BorderLayout(0, GAP / 2));
        heading.add(addEventButton, BorderLayout.NORTH);
        heading.add(new JLabel(CalendarViewModel.MEMBERS_LABEL), BorderLayout.SOUTH);

        addEventButton.addActionListener(event -> showAddEventWindow());

        panel.add(heading, BorderLayout.NORTH);

        heading.setFont(UiTheme.LABEL);
        heading.setForeground(UiTheme.TEXT);
        panel.add(heading, BorderLayout.NORTH);

        final JList<String> members = new JList<>(memberListModel);
        members.setFont(UiTheme.SMALL);
        members.setForeground(UiTheme.TEXT);
        members.setBackground(UiTheme.SURFACE);
        members.setBorder(BorderFactory.createEmptyBorder(GAP / 2, GAP, GAP / 2, GAP));

        final JScrollPane scrollPane = framed(new JScrollPane(members));
        scrollPane.setPreferredSize(new Dimension(MEMBER_LIST_WIDTH, MEMBER_LIST_HEIGHT));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private void showAddEventWindow() {
        final Window owner = SwingUtilities.getWindowAncestor(this);
        final JDialog dialog = new JDialog(
                owner, "Add Event",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);

        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        final JPanel form = new JPanel(new java.awt.GridBagLayout());
        form.setBackground(UiTheme.SURFACE);
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        final java.awt.GridBagConstraints constraints =
                new java.awt.GridBagConstraints();

        constraints.insets = new java.awt.Insets(7, 7, 7, 7);
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;

        final JTextField nameField = new JTextField(24);
        final JTextArea descriptionArea = new JTextArea(4, 24);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        final JScrollPane descriptionScroll = new JScrollPane(descriptionArea);

        // Separate date fields for start and end.
        final DateFields startDate = createDateFields(today());
        final DateFields endDate = createDateFields(today());

        // Time dropdowns, with 30-minute intervals.
        final JComboBox<String> startTime = createTimeDropdown();
        final JComboBox<String> endTime = createTimeDropdown();

        startTime.setSelectedItem("9:00 AM");
        endTime.setSelectedItem("10:00 AM");

        addFormRow(form, constraints, 0, "Event name:", nameField);
        addFormRow(form, constraints, 1, "Description:", descriptionScroll);
        addFormRow(form, constraints, 2, "Start date:", startDate.panel);
        addFormRow(form, constraints, 3, "Start time:", startTime);
        addFormRow(form, constraints, 4, "End date:", endDate.panel);
        addFormRow(form, constraints, 5, "End time:", endTime);

        final JPanel actionButtons =
                new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        actionButtons.setOpaque(false);

        final JButton saveButton = new SecondaryButton("Save");
        final JButton discardButton = new SecondaryButton("Discard");

        saveButton.addActionListener(event -> {
            if (addEventController == null) {
                statusLabel.setText("Event creation is not available.");
                return;
            }

            try {
                final LocalDate startDateValue = startDate.getDate();
                final LocalDate endDateValue = endDate.getDate();

                final LocalTime startTimeValue = LocalTime.parse(
                        (String) Objects.requireNonNull(startTime.getSelectedItem()),
                        java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH));

                final LocalTime endTimeValue = LocalTime.parse(
                        (String) Objects.requireNonNull(endTime.getSelectedItem()),
                        java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH));

                final LocalDateTime start =
                        LocalDateTime.of(startDateValue, startTimeValue);

                final LocalDateTime end =
                        LocalDateTime.of(endDateValue, endTimeValue);

                if (!end.isAfter(start)) {
                    JOptionPane.showMessageDialog(
                            dialog,
                            "The end date and time must be after the start date and time.",
                            "Invalid event time",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                final CalendarState state = calendarViewModel.getState();
                state.setEventCreationSucceeded(false);

                addEventController.execute(
                        state.getCalendarId(),
                        nameField.getText(),
                        descriptionArea.getText(),
                        start,
                        end
                );

                if (state.isEventCreationSucceeded()) {
                    dialog.dispose();
                }
                else if (state.getErrorMessage() != null) {
                    JOptionPane.showMessageDialog(
                            dialog,
                            state.getErrorMessage(),
                            "Could not add event",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
            catch (DateTimeException | NullPointerException exception) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Please select a valid date and time.",
                        "Invalid date or time",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        discardButton.addActionListener(event -> dialog.dispose());

        actionButtons.add(saveButton);
        actionButtons.add(discardButton);

        constraints.gridx = 0;
        constraints.gridy = 6;
        constraints.gridwidth = 2;
        constraints.anchor = java.awt.GridBagConstraints.EAST;
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;

        form.add(actionButtons, constraints);

        dialog.setContentPane(form);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }


    private JComboBox<String> createTimeDropdown() {
        final JComboBox<String> dropdown = new JComboBox<>();

        final java.time.format.DateTimeFormatter formatter =
                java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH);

        for (int hour = 0; hour < 24; hour++) {
            for (int minute = 0; minute < 60; minute += 30) {
                final LocalTime time = LocalTime.of(hour, minute);
                dropdown.addItem(time.format(formatter));
            }
        }

        dropdown.setFont(UiTheme.LABEL);
        return dropdown;
    }

    private DateFields createDateFields(LocalDate initialDate) {
        final int currentYear = today().getYear();

        final JComboBox<Integer> year = new JComboBox<>();
        final JComboBox<Integer> month = new JComboBox<>();
        final JComboBox<Integer> day = new JComboBox<>();

        // Allow dates from five years ago to five years ahead.
        for (int y = currentYear - 5; y <= currentYear + 5; y++) {
            year.addItem(y);
        }

        for (int m = 1; m <= 12; m++) {
            month.addItem(m);
        }

        for (int d = 1; d <= 31; d++) {
            day.addItem(d);
        }

        // Automatically populate the current year, month and day.
        year.setSelectedItem(currentYear);
        month.setSelectedItem(initialDate.getMonthValue());
        day.setSelectedItem(initialDate.getDayOfMonth());

        year.setFont(UiTheme.LABEL);
        month.setFont(UiTheme.LABEL);
        day.setFont(UiTheme.LABEL);

        final JPanel datePanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 5, 0));
        datePanel.setOpaque(false);

        datePanel.add(new JLabel("Year"));
        datePanel.add(year);

        datePanel.add(new JLabel("Month"));
        datePanel.add(month);

        datePanel.add(new JLabel("Day"));
        datePanel.add(day);

        return new DateFields(datePanel, year, month, day);
    }

    private static final class DateFields {
        private final JPanel panel;
        private final JComboBox<Integer> year;
        private final JComboBox<Integer> month;
        private final JComboBox<Integer> day;

        private DateFields(
                JPanel panel,
                JComboBox<Integer> year,
                JComboBox<Integer> month,
                JComboBox<Integer> day) {

            this.panel = panel;
            this.year = year;
            this.month = month;
            this.day = day;
        }

        private LocalDate getDate() {
            Integer selectedYear = (Integer) year.getSelectedItem();
            Integer selectedMonth = (Integer) month.getSelectedItem();
            Integer selectedDay = (Integer) day.getSelectedItem();

            if (selectedYear == null
                    || selectedMonth == null
                    || selectedDay == null) {
                throw new IllegalStateException("Please select a complete date.");
            }

            return LocalDate.of(
                    selectedYear,
                    selectedMonth,
                    selectedDay);
        }
    }

    private void addFormRow(
            JPanel form,
            java.awt.GridBagConstraints constraints,
            int row,
            String label,
            java.awt.Component component) {

        constraints.gridy = row;
        constraints.gridwidth = 1;
        constraints.weightx = 0;

        constraints.gridx = 0;
        constraints.anchor = java.awt.GridBagConstraints.WEST;

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(UiTheme.LABEL);
        fieldLabel.setForeground(UiTheme.TEXT);

        form.add(fieldLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;

        form.add(component, constraints);
    }

    private JPanel buildStatusBar() {
        statusLabel.setFont(UiTheme.SMALL);
        statusLabel.setForeground(UiTheme.ERROR);
        final JPanel statusBar = clearPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createEmptyBorder(GAP, 0, 0, 0));
        statusBar.add(statusLabel, BorderLayout.CENTER);
        notificationStatus.setFont(UiTheme.SMALL);
        statusBar.add(notificationStatus, BorderLayout.SOUTH);
        return statusBar;
    }

    /**
     * Shows delivery failures separately so calendar reloads cannot hide a failed failure-log write.
     *
     * @param summary latest notification outcome, or an empty string to clear it
     * @param failed whether any attendee could not be notified
     */
    public void setNotificationSummary(String summary, boolean failed) {
        notificationStatus.setText(summary.isEmpty() ? " " : summary);
        notificationStatus.setForeground(failed ? UiTheme.ERROR : UiTheme.TEXT_MUTED);
    }

    private void scrollToMorning() {
        SwingUtilities.invokeLater(() -> gridScrollPane.getViewport().setViewPosition(
                new Point(0, FIRST_HOUR_SHOWN * WeekGridPanel.getHourHeight())));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    public String getViewName() {
        return viewName;
    }

    /**
     * Sets what happens when the user presses Log out.
     *
     * @param action what to do; the screen does not know how logging out works
     */
    public void setLogoutAction(Runnable action) {
        for (java.awt.event.ActionListener old : logOutButton.getActionListeners()) {
            logOutButton.removeActionListener(old);
        }
        logOutButton.addActionListener(event -> action.run());
    }

    /**
     * Adds someone to tell when an event on the grid is clicked.
     *
     * @param listener who to tell
     */
    public void addEventSelectionListener(EventSelectionListener listener) {
        weekGrid.addEventSelectionListener(listener);
    }

    /**
     * Sets what happens when the state says the calendar on show is out of date.
     *
     * @param action reloads the calendar on show; the screen does not know how
     */
    public void setRefreshAction(Runnable action) {
        refreshAction = action;
    }

    public void setAddEventController(AddEventController controller) {
        this.addEventController = controller;
    }

    /**
     * Connects the Edit availability button (Use Case 4) to open the availability editor.
     *
     * @param action receives the first day of the currently displayed week
     */
    public void setEditAvailabilityAction(Consumer<LocalDate> action) {
        this.openEditAvailability = action;
        editAvailabilityButton.setVisible(action != null);
    }

    /**
     * Connects the top-bar Filter dropdown (Use Case 15) to compute and draw the availability heatmap.
     *
     * @param controller controller executing Use Case 15
     * @param viewModel  view model supplying filtered heatmap counts and member options
     */
    public void setAvailabilityFilter(FilterAvailabilityController controller,
                                      FilterAvailabilityViewModel viewModel) {
        this.filterAvailabilityController = controller;
        this.filterAvailabilityViewModel = viewModel;
        if (viewModel != null) {
            viewModel.addPropertyChangeListener(evt -> applyAvailabilityHeatmap());
        }
        updateFilterButtonVisibility(calendarViewModel.getState());
    }

    private void updateFilterButtonVisibility(CalendarState state) {
        filterButton.setVisible(filterAvailabilityController != null && !state.getCalendarName().isEmpty());
    }

    private void openFilterDropdown() {
        if (filterAvailabilityController == null || filterAvailabilityViewModel == null) {
            return;
        }
        final CalendarState calState = calendarViewModel.getState();
        if (calState.getCalendarName().isEmpty()) {
            return;
        }
        final FilterAvailabilityState filterState = filterAvailabilityViewModel.getState();
        if (!filterState.isActive()
                || !Objects.equals(filterState.getCalendarId(), calState.getCalendarId())
                || !Objects.equals(filterState.getWeekStart(), week.getStart())) {
            filterAvailabilityController.execute(calState.getCalendarId(), week.getStart(), null, false);
        }
        rebuildFilterMenu();
        filterMenu.show(filterButton, 0, filterButton.getHeight());
    }

    private void rebuildFilterMenu() {
        filterMenu.removeAll();
        if (filterAvailabilityViewModel == null) {
            return;
        }
        final FilterAvailabilityState state = filterAvailabilityViewModel.getState();
        if (!state.isActive() || state.getMembers().isEmpty()) {
            final JMenuItem empty = new JMenuItem("No calendar members available");
            empty.setEnabled(false);
            filterMenu.add(empty);
            return;
        }

        final Map<Integer, JCheckBoxMenuItem> memberItems = new LinkedHashMap<>();
        final JCheckBoxMenuItem allFreeItem = new JCheckBoxMenuItem(
                FilterAvailabilityViewModel.ALL_FREE_OPTION_LABEL, state.isOnlyAllSelectedFree());

        final Runnable applySelection = () -> {
            final Set<Integer> chosen = new HashSet<>();
            memberItems.forEach((id, item) -> {
                if (item.isSelected()) {
                    chosen.add(id);
                }
            });
            filterAvailabilityController.execute(
                    state.getCalendarId(), week.getStart(), chosen, allFreeItem.isSelected());
        };

        for (Map.Entry<Integer, String> entry : state.getMembers().entrySet()) {
            final JCheckBoxMenuItem item = new JCheckBoxMenuItem(
                    entry.getValue(), state.getSelectedMemberIds().contains(entry.getKey()));
            memberItems.put(entry.getKey(), item);
            item.addActionListener(event -> applySelection.run());
            filterMenu.add(item);
        }
        filterMenu.addSeparator();
        allFreeItem.addActionListener(event -> applySelection.run());
        filterMenu.add(allFreeItem);

        final JMenuItem clearItem = new JMenuItem(FilterAvailabilityViewModel.CLEAR_FILTER_LABEL);
        clearItem.addActionListener(event -> filterAvailabilityViewModel.clear());
        filterMenu.add(clearItem);
    }

    private void applyAvailabilityHeatmap() {
        if (filterAvailabilityViewModel == null) {
            return;
        }
        final FilterAvailabilityState state = filterAvailabilityViewModel.getState();
        if (state.getErrorMessage() != null) {
            weekGrid.clearAvailabilityHeatmap();
            statusLabel.setText(state.getErrorMessage());
        }
        else if (state.isActive()
                && Objects.equals(state.getCalendarId(), calendarViewModel.getState().getCalendarId())
                && Objects.equals(state.getWeekStart(), week.getStart())) {
            weekGrid.setAvailabilityHeatmap(
                    state.getFreeCounts(), state.getSelectedMemberIds().size(), state.getFreeMembersBySlot());
            if (state.getSelectedMemberIds().isEmpty()) {
                statusLabel.setText("Availability filter active: no people selected.");
            }
            else {
                final String suffix = state.isOnlyAllSelectedFree() ? " (all free only)" : "";
                statusLabel.setText("Showing availability heatmap for "
                        + state.getSelectedMemberIds().size() + " selected member(s)" + suffix + ".");
            }
        }
        else {
            weekGrid.clearAvailabilityHeatmap();
            statusLabel.setText(" ");
        }
    }

    /**
     * Sets the action to call after the user confirms leaving a shared calendar.
     *
     * @param action receives the ID of the calendar the user chose to leave
     */
    public void setLeaveCalendarAction(IntConsumer action) {
        leaveCalendar = action;
    }

    private void confirmLeaveCalendar() {
        final CalendarState state = calendarViewModel.getState();
        final int calendarId = state.getCalendarId();
        final Object[] options = {"Cancel", "Leave"};
        final int choice = JOptionPane.showOptionDialog(this,
                new Object[]{"Leave " + state.getCalendarName() + "?",
                    "You’ll also leave its events.",
                    "If you’re the last member, the calendar will be deleted."},
                "Leave calendar", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);
        if (choice == 1) {
            if (leaveCalendar == null) {
                JOptionPane.showMessageDialog(this, "Leaving a calendar is not available yet.",
                        "Leave calendar", JOptionPane.INFORMATION_MESSAGE);
            }
            else {
                leaveCalendar.accept(calendarId);
            }
        }
    }

    /**
     * Connects sidebar actions to the application's navigation and dialogs.
     *
     * @param openPersonal opens the personal calendar
     * @param openShared opens the selected shared calendar by ID
     * @param showCreate opens the create calendar dialog
     * @param showJoin opens the join calendar dialog
     */
    public void setSidebarActions(Runnable openPersonal, IntConsumer openShared,
                                  Runnable showCreate, Runnable showJoin) {
        openPersonalCalendar = openPersonal;
        openSharedCalendar = openShared;
        showCreateDialog = showCreate;
        showJoinDialog = showJoin;
    }

    /**
     * Updates the shared calendars available in the sidebar.
     *
     * @param calendars calendar IDs and names in display order
     */
    public void setSharedCalendars(Map<Integer, String> calendars) {
        sharedCalendars = new LinkedHashMap<>(calendars);
        refreshSidebar(calendarViewModel.getState());
    }

    private void refreshSidebar(CalendarState state) {
        if (state.getCalendarName().isEmpty()) {
            sidebar.showCalendars(sharedCalendars, null);
        }
        else {
            final Map<Integer, String> calendars = new LinkedHashMap<>(sharedCalendars);
            calendars.putIfAbsent(state.getCalendarId(), state.getCalendarName());
            sidebar.showCalendars(calendars, state.getCalendarId());
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final CalendarState state = calendarViewModel.getState();
        refreshSidebar(state);

        if (!Objects.equals(shownCalendarId, state.getCalendarId())) {
            shownCalendarId = state.getCalendarId();
            week = WeekWindow.containing(today());
            weekGrid.setToday(today());
            weekGrid.setWeek(week);
            if (filterAvailabilityViewModel != null) {
                filterAvailabilityViewModel.clear();
            }
        }
        weekGrid.setItems(state.getEvents());
        weekLabel.setText(week.getLabel());

        calendarNameLabel.setText(state.getCalendarName().isEmpty() ? CalendarViewModel.MY_CALENDAR_LABEL
                : state.getCalendarName());
        addEventButton.setVisible(!state.getCalendarName().isEmpty());
        leaveCalendarButton.setVisible(!state.getCalendarName().isEmpty());
        updateFilterButtonVisibility(state);
        calendarIdLabel.setText(state.getCalendarName().isEmpty() ? " "
                : CalendarViewModel.CALENDAR_ID_LABEL + state.getCalendarId());

        memberListModel.clear();
        for (String memberName : state.getMemberNames()) {
            memberListModel.addElement(memberName);
        }

        statusLabel.setText(state.getErrorMessage() == null ? " " : state.getErrorMessage());
        refreshAvailabilityFilter();
        refreshIfRequested(state);
    }

    /**
     * Reloads the calendar once if the state asks for it. The request is taken off the state
     * first, so a reload that fails cannot ask for itself again, and the message that explained
     * the reload is put back afterwards because a successful reload clears it.
     */
    private void refreshIfRequested(CalendarState state) {
        if (state.isRefreshRequested()) {
            state.setRefreshRequested(false);
            final String message = state.getErrorMessage();
            refreshAction.run();
            if (message != null) {
                statusLabel.setText(message);
            }
        }
    }

    void pressLogOut() {
        logOutButton.doClick();
    }

    void showPreviousWeek() {
        showWeek(week.previous());
    }

    void showThisWeek() {
        showWeek(WeekWindow.containing(today()));
    }

    void showNextWeek() {
        showWeek(week.next());
    }

    private void showWeek(WeekWindow newWeek) {
        week = newWeek;
        weekGrid.setWeek(week);
        weekLabel.setText(week.getLabel());
        refreshAvailabilityFilter();
    }

    /** Recomputes an active filter after availability or event attendance changes. */
    public void refreshAvailabilityFilter() {
        if (filterAvailabilityController != null && filterAvailabilityViewModel != null) {
            final FilterAvailabilityState filterState = filterAvailabilityViewModel.getState();
            if (filterState.isActive() && filterState.getCalendarId() != null) {
                filterAvailabilityController.execute(
                        filterState.getCalendarId(),
                        week.getStart(),
                        filterState.getSelectedMemberIds(),
                        filterState.isOnlyAllSelectedFree());
            }
        }
    }

    boolean isHeatmapVisible() {
        return weekGrid.hasAvailabilityHeatmap();
    }

    boolean isAddEventVisible() {
        return addEventButton.isVisible();
    }

    String getCalendarNameText() {
        return calendarNameLabel.getText();
    }

    String getCalendarIdText() {
        return calendarIdLabel.getText();
    }

    String getWeekLabelText() {
        return weekLabel.getText();
    }

    List<LaidOutBlock> getDisplayedBlocks() {
        return weekGrid.getBlocks();
    }

    List<String> getMemberLines() {
        final List<String> lines = new ArrayList<>();
        for (int i = 0; i < memberListModel.getSize(); i++) {
            lines.add(memberListModel.getElementAt(i));
        }
        return lines;
    }

    String getStatusText() {
        return statusLabel.getText();
    }
}
