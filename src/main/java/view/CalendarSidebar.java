package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;

import view.components.NavButton;
import view.components.SecondaryButton;
import view.components.UiTheme;

/**
 * Shows the calendar switcher and the actions for creating and joining a calendar.
 */
public final class CalendarSidebar extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int GAP = 8;
    private static final int WIDTH = 190;
    private static final String HEADING = "Calendars";
    private static final String CREATE_LABEL = "Create calendar";
    private static final String JOIN_LABEL = "Join calendar";

    private final JPanel calendarButtons = new JPanel(new GridLayout(0, 1, 0, GAP));
    private final Runnable openPersonalCalendar;
    private final IntConsumer openSharedCalendar;

    /**
     * Builds the sidebar with callbacks for its navigation and dialog actions.
     *
     * @param openPersonalCalendar opens the user's personal calendar
     * @param openSharedCalendar opens the shared calendar with the selected ID
     * @param showCreateDialog opens the create calendar dialog
     * @param showJoinDialog opens the join calendar dialog
     */
    public CalendarSidebar(Runnable openPersonalCalendar, IntConsumer openSharedCalendar,
                           Runnable showCreateDialog, Runnable showJoinDialog) {
        super(new BorderLayout(0, GAP));
        this.openPersonalCalendar = openPersonalCalendar;
        this.openSharedCalendar = openSharedCalendar;

        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, 0));
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, GAP));

        final JLabel heading = new JLabel(HEADING);
        heading.setFont(UiTheme.LABEL);
        heading.setForeground(UiTheme.TEXT);
        heading.setBorder(BorderFactory.createEmptyBorder(0, GAP, GAP / 2, 0));
        add(heading, BorderLayout.NORTH);

        calendarButtons.setOpaque(false);
        final JPanel list = new JPanel(new BorderLayout());
        list.setOpaque(false);
        list.add(calendarButtons, BorderLayout.NORTH);
        final JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        add(scrollPane, BorderLayout.CENTER);

        final JPanel actions = new JPanel(new GridLayout(0, 1, 0, GAP / 2));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(GAP, 0, 0, 0));
        final JButton create = new SecondaryButton(CREATE_LABEL);
        create.addActionListener(event -> showCreateDialog.run());
        final JButton join = new SecondaryButton(JOIN_LABEL);
        join.addActionListener(event -> showJoinDialog.run());
        actions.add(create);
        actions.add(join);
        add(actions, BorderLayout.SOUTH);

        showCalendars(Map.of(), null);
    }

    /**
     * Refreshes the sidebar from the current calendar list and active view.
     *
     * @param calendars shared calendar IDs and names in display order
     * @param activeCalendarId the active shared calendar ID, or null for the personal calendar
     */
    public void showCalendars(Map<Integer, String> calendars, Integer activeCalendarId) {
        calendarButtons.removeAll();
        addCalendarButton("My calendar", activeCalendarId == null, openPersonalCalendar);
        calendars.forEach((id, name) ->
                addCalendarButton(name, id.equals(activeCalendarId), () -> openSharedCalendar.accept(id)));
        calendarButtons.revalidate();
        calendarButtons.repaint();
    }

    private void addCalendarButton(String name, boolean active, Runnable openCalendar) {
        final JToggleButton button = new NavButton(name, active);
        button.addActionListener(event -> {
            button.setSelected(active);
            openCalendar.run();
        });
        calendarButtons.add(button);
    }
}
