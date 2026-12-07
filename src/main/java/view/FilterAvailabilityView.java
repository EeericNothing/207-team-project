package view;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityState;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import use_case.availability.AvailabilityWeek;
import view.components.SecondaryButton;

/** UC15's member drop-down and read-only heat map. */
public class FilterAvailabilityView extends JPanel {
    private static final long serialVersionUID = 1L;
    private final FilterAvailabilityViewModel model;
    private final FilterAvailabilityController controller;
    private final AvailabilityGrid grid = new AvailabilityGrid();
    private final JTextField calendarId = new JTextField(6);
    private final JTextField week = new JTextField(LocalDate.now().toString(), 10);
    private final JLabel status = new JLabel("Choose a shared calendar and load its members.");
    private final JButton filters = new JButton("People");
    private final JButton backButton = new SecondaryButton("Back to calendar");
    private final JPopupMenu menu = new JPopupMenu();
    private final Map<Integer, JCheckBoxMenuItem> members = new LinkedHashMap<>();
    private Runnable backAction;
    private String loadedCalendar;
    private String loadedWeek;
    private int revision;

    public FilterAvailabilityView(FilterAvailabilityViewModel model, FilterAvailabilityController controller) {
        super(new BorderLayout());
        this.model = model;
        this.controller = controller;
        final JPanel top = new JPanel();
        final JButton load = new JButton("Load members");
        backButton.setVisible(false);
        backButton.addActionListener(event -> {
            if (backAction != null) {
                backAction.run();
            }
        });
        top.add(backButton);
        top.add(new JLabel("Calendar ID"));
        top.add(calendarId);
        top.add(new JLabel("First day"));
        top.add(week);
        top.add(load);
        top.add(filters);
        filters.setEnabled(false);
        load.addActionListener(event -> {
            loadedCalendar = calendarId.getText();
            loadedWeek = week.getText();
            controller.execute(loadedCalendar, loadedWeek, null);
        });
        filters.addActionListener(event -> menu.show(filters, 0, filters.getHeight()));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(grid), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        model.addPropertyChangeListener(event -> update());
    }

    public String getViewName() {
        return model.getViewName();
    }

    public void setBackAction(Runnable action) {
        this.backAction = action;
        backButton.setVisible(action != null);
    }

    public void openCalendar(Integer activeCalendarId, LocalDate firstDay) {
        final LocalDate target = firstDay == null ? LocalDate.now() : firstDay;
        week.setText(target.toString());
        if (activeCalendarId != null) {
            loadedCalendar = Integer.toString(activeCalendarId);
            loadedWeek = target.toString();
            calendarId.setText(loadedCalendar);
            controller.execute(loadedCalendar, loadedWeek, null);
        }
        else {
            calendarId.setText("");
            status.setText("Choose a shared calendar and load its members.");
        }
    }

    public void reset() {
        model.setState(new FilterAvailabilityState());
        revision = 0;
        members.clear();
        menu.removeAll();
        filters.setEnabled(false);
        calendarId.setText("");
        week.setText(LocalDate.now().toString());
        grid.showCounts(LocalDate.now(), new int[AvailabilityWeek.SLOT_COUNT], 0);
        status.setText(model.getState().getMessage());
    }

    private void update() {
        final FilterAvailabilityState state = model.getState();
        status.setText(state.getMessage());
        filters.setEnabled(state.isValid());
        if (!state.isValid()) {
            menu.setVisible(false);
            grid.showCounts(LocalDate.now(), new int[AvailabilityWeek.SLOT_COUNT], 0);
        }
        else if (revision != state.getRevision()) {
            revision = state.getRevision();
            menu.removeAll();
            members.clear();
            state.getMembers().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                final JCheckBoxMenuItem member = new JCheckBoxMenuItem(entry.getValue(),
                        state.getSelectedIds().contains(entry.getKey()));
                members.put(entry.getKey(), member);
                menu.add(member);
                member.addActionListener(event -> apply());
            });
            grid.showCounts(LocalDate.parse(state.getFirstDay()), state.getCounts(), state.getSelectedIds().size());
        }
    }

    private void apply() {
        final Set<Integer> selected = new HashSet<>();
        members.forEach((id, item) -> {
            if (item.isSelected()) {
                selected.add(id);
            }
        });
        controller.execute(loadedCalendar, loadedWeek, selected);
    }
}
