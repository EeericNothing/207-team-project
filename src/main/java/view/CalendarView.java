package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import interface_adapter.view_calendar.CalendarEventItem;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;

/**
 * The screen that shows one shared calendar: its name, its id, its events and its members.
 *
 * <p>For now the events are a plain list, one line each. It only draws what the view
 * model's state says and redraws when that state changes; it never calls a use case
 * and has no rules of its own.</p>
 */
public class CalendarView extends JPanel implements PropertyChangeListener {

    private static final long serialVersionUID = 1L;
    private static final int GAP = 8;
    private static final int MEMBER_LIST_WIDTH = 180;
    private static final int MEMBER_LIST_HEIGHT = 100;

    private final String viewName;
    private final CalendarViewModel calendarViewModel;

    private final JLabel calendarNameLabel = new JLabel(" ");
    private final JLabel calendarIdLabel = new JLabel(" ", SwingConstants.RIGHT);
    private final DefaultListModel<String> eventListModel = new DefaultListModel<>();
    private final DefaultListModel<String> memberListModel = new DefaultListModel<>();
    private final JLabel statusLabel = new JLabel(" ");

    /**
     * Builds the screen and starts listening to its view model.
     *
     * @param calendarViewModel the state this screen shows
     */
    public CalendarView(CalendarViewModel calendarViewModel) {
        this.calendarViewModel = calendarViewModel;
        this.viewName = calendarViewModel.getViewName();
        calendarViewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout(GAP, GAP));
        setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildList(CalendarViewModel.EVENTS_LABEL, eventListModel, null), BorderLayout.CENTER);
        add(buildList(CalendarViewModel.MEMBERS_LABEL, memberListModel,
                new Dimension(MEMBER_LIST_WIDTH, MEMBER_LIST_HEIGHT)), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        final JPanel header = new JPanel(new BorderLayout(GAP, GAP));
        header.add(calendarNameLabel, BorderLayout.CENTER);
        header.add(calendarIdLabel, BorderLayout.EAST);
        return header;
    }

    private static JPanel buildList(String title, DefaultListModel<String> model, Dimension size) {
        final JPanel panel = new JPanel(new BorderLayout(0, GAP / 2));
        panel.add(new JLabel(title), BorderLayout.NORTH);
        final JScrollPane scrollPane = new JScrollPane(new JList<>(model));
        if (size != null) {
            scrollPane.setPreferredSize(size);
        }
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        statusLabel.setForeground(Color.RED);
        final JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.add(statusLabel, BorderLayout.CENTER);
        return statusBar;
    }

    public String getViewName() {
        return viewName;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        final CalendarState state = calendarViewModel.getState();

        calendarNameLabel.setText(state.getCalendarName());
        calendarIdLabel.setText(state.getCalendarName().isEmpty() ? " "
                : CalendarViewModel.CALENDAR_ID_LABEL + state.getCalendarId());

        eventListModel.clear();
        if (state.getEvents().isEmpty()) {
            eventListModel.addElement(CalendarViewModel.NO_EVENTS_LABEL);
        }
        for (CalendarEventItem item : state.getEvents()) {
            eventListModel.addElement(item.getName() + " (" + item.getTimeLabel() + ")");
        }

        memberListModel.clear();
        for (String memberName : state.getMemberNames()) {
            memberListModel.addElement(memberName);
        }

        statusLabel.setText(state.getErrorMessage() == null ? " " : state.getErrorMessage());
    }

    String getCalendarNameText() {
        return calendarNameLabel.getText();
    }

    String getCalendarIdText() {
        return calendarIdLabel.getText();
    }

    List<String> getEventLines() {
        return toList(eventListModel);
    }

    List<String> getMemberLines() {
        return toList(memberListModel);
    }

    String getStatusText() {
        return statusLabel.getText();
    }

    private static List<String> toList(DefaultListModel<String> model) {
        final List<String> lines = new ArrayList<>();
        for (int i = 0; i < model.getSize(); i++) {
            lines.add(model.getElementAt(i));
        }
        return lines;
    }
}
