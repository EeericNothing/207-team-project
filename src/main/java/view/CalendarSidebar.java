package view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/**
 * Shows the calendar switcher and the actions for creating and joining a calendar.
 */
public final class CalendarSidebar extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int GAP = 8;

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

        setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        add(new JLabel("Calendars"), BorderLayout.NORTH);

        final JPanel list = new JPanel(new BorderLayout());
        list.add(calendarButtons, BorderLayout.NORTH);
        final JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        add(scrollPane, BorderLayout.CENTER);

        final JPanel actions = new JPanel(new GridLayout(0, 1, 0, GAP));
        final JButton create = new JButton("Create calendar");
        create.addActionListener(event -> showCreateDialog.run());
        final JButton join = new JButton("Join calendar");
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
        final JToggleButton button = new JToggleButton(name, active);
        button.setHorizontalAlignment(SwingConstants.LEADING);
        button.addActionListener(event -> {
            button.setSelected(active);
            openCalendar.run();
        });
        calendarButtons.add(button);
    }
}
