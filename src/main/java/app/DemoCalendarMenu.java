package app;

import java.awt.Component;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;

import entity.User;
import interface_adapter.ViewManagerModel;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.ViewCalendarController;
import use_case.CurrentUserDataAccessInterface;

/**
 * A temporary menu for reaching the calendar screen.
 *
 * <p>Nothing on the logged-in screen lists a user's calendars yet, so this menu opens the
 * sample calendar and goes back. It is also the screen the request comes from, so it is
 * where a failure to open the calendar is shown, because the calendar screen itself
 * never appears when opening fails. Delete it when the real screen that lists calendars
 * exists, which will do the same two things.</p>
 */
final class DemoCalendarMenu {

    private static final String MENU_LABEL = "Calendar";
    private static final String OPEN_LABEL = "Open demo calendar";
    private static final String BACK_LABEL = "Back to logged-in screen";
    private static final String LOG_IN_FIRST = "Log in first to open a calendar.";

    private final ViewCalendarController controller;
    private final CalendarViewModel calendarViewModel;
    private final ViewManagerModel viewManagerModel;
    private final String homeViewName;
    private final CurrentUserDataAccessInterface currentUser;
    private final Component dialogParent;

    /**
     * Creates the menu.
     *
     * @param controller        opens a calendar
     * @param calendarViewModel where a failure to open one is recorded
     * @param viewManagerModel  which screen is showing
     * @param homeViewName      the screen "back" goes to
     * @param currentUser       who is logged in
     * @param dialogParent      what the message boxes appear over
     */
    DemoCalendarMenu(ViewCalendarController controller, CalendarViewModel calendarViewModel,
                     ViewManagerModel viewManagerModel, String homeViewName,
                     CurrentUserDataAccessInterface currentUser, Component dialogParent) {
        this.controller = controller;
        this.calendarViewModel = calendarViewModel;
        this.viewManagerModel = viewManagerModel;
        this.homeViewName = homeViewName;
        this.currentUser = currentUser;
        this.dialogParent = dialogParent;
    }

    /**
     * Builds the menu bar.
     *
     * @return a menu bar with the two items
     */
    JMenuBar build() {
        final JMenuItem open = new JMenuItem(OPEN_LABEL);
        open.addActionListener(event -> openDemoCalendar());
        final JMenuItem back = new JMenuItem(BACK_LABEL);
        back.addActionListener(event -> goBack());

        final JMenu menu = new JMenu(MENU_LABEL);
        menu.add(open);
        menu.add(back);
        final JMenuBar menuBar = new JMenuBar();
        menuBar.add(menu);
        return menuBar;
    }

    private void openDemoCalendar() {
        final User user = currentUser.getCurrentUser();
        if (user == null) {
            JOptionPane.showMessageDialog(dialogParent, LOG_IN_FIRST);
        }
        else {
            controller.execute(DemoCalendarData.CALENDAR_ID);
            final String error = calendarViewModel.getState().getErrorMessage();
            if (error != null) {
                JOptionPane.showMessageDialog(dialogParent, error);
            }
        }
    }

    private void goBack() {
        if (currentUser.getCurrentUser() != null) {
            viewManagerModel.setState(homeViewName);
            viewManagerModel.firePropertyChanged();
        }
    }
}
