package view;

import java.awt.BorderLayout;
import java.awt.Color;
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
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import view.week_grid.EventSelectionListener;
import view.week_grid.LaidOutBlock;
import view.week_grid.WeekGridPanel;
import view.week_grid.WeekWindow;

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
    private final JButton logOutButton = new JButton(CalendarViewModel.LOGOUT_LABEL);
    private final JButton addEventButton = new JButton("Add Event");
    private final JLabel statusLabel = new JLabel(" ");
    private final WeekGridPanel weekGrid;
    private final JScrollPane gridScrollPane;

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
        weekLabel.setText(week.getLabel());

        setLayout(new BorderLayout(GAP, GAP));
        setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        add(buildTop(), BorderLayout.NORTH);
        add(gridScrollPane, BorderLayout.CENTER);
        add(buildMembers(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);
        scrollToMorning();
    }

    private JPanel buildTop() {
        final JPanel header = new JPanel(new BorderLayout(GAP, GAP));
        header.add(calendarNameLabel, BorderLayout.CENTER);
        final JPanel idAndLogOut = new JPanel(new BorderLayout(GAP, GAP));
        idAndLogOut.add(calendarIdLabel, BorderLayout.CENTER);
        idAndLogOut.add(logOutButton, BorderLayout.EAST);
        header.add(idAndLogOut, BorderLayout.EAST);

        final JButton previous = new JButton(CalendarViewModel.PREVIOUS_WEEK_LABEL);
        previous.addActionListener(event -> showPreviousWeek());
        final JButton thisWeek = new JButton(CalendarViewModel.THIS_WEEK_LABEL);
        thisWeek.addActionListener(event -> showThisWeek());
        final JButton next = new JButton(CalendarViewModel.NEXT_WEEK_LABEL);
        next.addActionListener(event -> showNextWeek());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP / 2, 0));
        buttons.add(previous);
        buttons.add(thisWeek);
        buttons.add(next);

        final JPanel navigation = new JPanel(new BorderLayout(GAP, GAP));
        navigation.add(buttons, BorderLayout.WEST);
        navigation.add(weekLabel, BorderLayout.CENTER);

        final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
        top.add(header, BorderLayout.NORTH);
        top.add(navigation, BorderLayout.CENTER);
        return top;
    }

    private JPanel buildMembers() {
        final JPanel panel = new JPanel(new BorderLayout(0, GAP / 2));
        panel.add(new JLabel(CalendarViewModel.MEMBERS_LABEL), BorderLayout.NORTH);
        final JScrollPane scrollPane = new JScrollPane(new JList<>(memberListModel));
        scrollPane.setPreferredSize(new Dimension(MEMBER_LIST_WIDTH, MEMBER_LIST_HEIGHT));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        statusLabel.setForeground(Color.RED);
        final JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.add(statusLabel, BorderLayout.CENTER);
        return statusBar;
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

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final CalendarState state = calendarViewModel.getState();

        if (!Objects.equals(shownCalendarId, state.getCalendarId())) {
            shownCalendarId = state.getCalendarId();
            week = WeekWindow.containing(today());
            weekGrid.setToday(today());
            weekGrid.setWeek(week);
        }
        weekGrid.setItems(state.getEvents());
        weekLabel.setText(week.getLabel());

        calendarNameLabel.setText(state.getCalendarName());
        calendarIdLabel.setText(state.getCalendarName().isEmpty() ? " "
                : CalendarViewModel.CALENDAR_ID_LABEL + state.getCalendarId());

        memberListModel.clear();
        for (String memberName : state.getMemberNames()) {
            memberListModel.addElement(memberName);
        }

        statusLabel.setText(state.getErrorMessage() == null ? " " : state.getErrorMessage());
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
