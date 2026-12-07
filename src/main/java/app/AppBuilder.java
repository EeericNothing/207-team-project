package app;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

import data_access.FileNotificationFailureDataAccessObject;
import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import data_access.LocalSchedulingDataAccessObject;
import data_access.PlainTextPasswordHasher;
import data_access.ResendEmailGateway;
import data_access.SupabaseCalendarDataAccessObject;
import data_access.SupabaseClient;
import data_access.SupabaseSchedulingDataAccessObject;
import data_access.SupabaseUserDataAccessObject;
import entity.CommonUserFactory;
import entity.SharedCalendar;
import entity.User;
import entity.UserFactory;
import interface_adapter.ApplicationName;
import interface_adapter.ViewManagerModel;
import interface_adapter.availability.AvailabilityController;
import interface_adapter.availability.AvailabilityPresenter;
import interface_adapter.availability.AvailabilityViewModel;
import interface_adapter.create_calendar.CreateCalendarController;
import interface_adapter.create_calendar.CreateCalendarPresenter;
import interface_adapter.create_calendar.CreateCalendarState;
import interface_adapter.create_calendar.CreateCalendarViewModel;
import interface_adapter.filter_availability.FilterAvailabilityController;
import interface_adapter.filter_availability.FilterAvailabilityPresenter;
import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.join_calendar.JoinCalendarController;
import interface_adapter.join_calendar.JoinCalendarPresenter;
import interface_adapter.join_calendar.JoinCalendarViewModel;
import interface_adapter.event.AddEventController;
import interface_adapter.event.AddEventPresenter;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.notify_event.EventNotificationPresenter;
import interface_adapter.notify_event.EventNotificationViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.ViewCalendarController;
import interface_adapter.view_calendar.ViewCalendarPresenter;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.PasswordHasher;
import use_case.SchedulingDataAccessInterface;
import use_case.UserDirectory;
import use_case.add_event.AddEventDataAccessInterface;
import use_case.add_event.AddEventInputBoundary;
import use_case.add_event.AddEventInteractor;
import use_case.add_event.AddEventOutputBoundary;
import use_case.availability.AvailabilityInteractor;
import use_case.create_calendar.CreateCalendarDataAccessInterface;
import use_case.create_calendar.CreateCalendarInteractor;
import use_case.filter_availability.FilterAvailabilityInteractor;
import use_case.join_calendar.JoinCalendarDataAccessInterface;
import use_case.join_calendar.JoinCalendarInteractor;
import use_case.login.LoginUserDataAccessInterface;
import use_case.logout.LogoutUserDataAccessInterface;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInteractor;
import use_case.logout.LogoutOutputBoundary;
import use_case.notify_event.EmailGateway;
import use_case.notify_event.EventNotificationInputBoundary;
import use_case.notify_event.EventNotificationInteractor;
import use_case.notify_event.NotificationFailureDataAccessInterface;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_calendar.MemberCalendarsDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_calendar.ViewCalendarInputBoundary;
import use_case.view_calendar.ViewCalendarInteractor;
import use_case.view_calendar.ViewCalendarOutputBoundary;
import view.AvailabilityView;
import view.CalendarView;
import view.FilterAvailabilityView;
import view.JoinCalendarDialog;
import view.LoggedInView;
import view.LoginView;
import view.SignupView;
import view.ViewManager;

/**
 * Assembles the application.
 *
 * <p>This is the <em>only</em> class in the project that is allowed to instantiate
 * concrete data access objects, interactors, presenters and views. Every other class
 * receives what it needs through its constructor and depends on interfaces only, which
 * is what keeps the Dependency Rule of Clean Architecture intact: swapping the
 * persistence implementation, or the way passwords are stored, is a one-line change
 * here and nowhere else.</p>
 */
public class AppBuilder {

    private static final String TITLE = ApplicationName.NAME;
    private static final int WIDTH = 1240;
    private static final int HEIGHT = 780;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();

    private final UserFactory userFactory = new CommonUserFactory();
    private final PasswordHasher passwordHasher = new PlainTextPasswordHasher();

    /**
     * Where accounts live. One object serves all three use cases, because it
     * implements all three of their interfaces; which object it is, is decided here
     * and nowhere else.
     */
    private final SignupUserDataAccessInterface signupDataAccess;
    private final LoginUserDataAccessInterface loginDataAccess;
    private final LogoutUserDataAccessInterface logoutDataAccess;

    /**
     * The same object again, seen as the one question every other use case will ask of
     * it: who is logged in. A use case that needs the current user takes this.
     */
    private final CurrentUserDataAccessInterface currentUserDataAccess;
    private final UserDirectory userDirectory;
    private final SchedulingDataAccessInterface schedulingDataAccess;
    private final EmailGateway emailGateway;
    private final NotificationFailureDataAccessInterface notificationFailures;

    private SignupView signupView;
    private SignupViewModel signupViewModel;
    private LoginView loginView;
    private LoginViewModel loginViewModel;
    private LoggedInView loggedInView;
    private LoggedInViewModel loggedInViewModel;

    /**
     * Where calendars live: one object per use case, seen only as the interface that use
     * case declares. With Supabase configured they are one Supabase object; without it
     * they are the sample data held in memory.
     */
    private final ViewCalendarDataAccessInterface calendarDataAccess;
    private final CreateCalendarDataAccessInterface createCalendarDataAccess;
    private final JoinCalendarDataAccessInterface joinCalendarDataAccess;
    private final AddEventDataAccessInterface addEventDataAccess;
    private final MemberCalendarsDataAccessInterface memberCalendarsDataAccess;

    /** The sample data, only when Supabase is not configured; null otherwise. */
    private final InMemoryCalendarDataAccessObject demoCalendarStore;
    private CalendarView calendarView;
    private CalendarViewModel calendarViewModel;
    private ViewCalendarController viewCalendarController;
    private AvailabilityView availabilityView;
    private FilterAvailabilityView filterAvailabilityView;
    private EventNotificationViewModel eventNotificationViewModel;
    private EventNotificationInputBoundary eventNotifier;

    /**
     * Chooses where accounts are stored and prepares the window.
     *
     * <p>Accounts go to Supabase when config.properties names a project. Without that
     * file the program runs against storage that lasts only as long as the program,
     * so a teammate who does not have the key can still work on their own screens.</p>
     */
    public AppBuilder() {
        final AppConfig config = AppConfig.load();
        emailGateway = new ResendEmailGateway(config.getEmailApiKey(), config.getEmailFrom());
        notificationFailures = new FileNotificationFailureDataAccessObject(
                Paths.get("data", "notification-failures.jsonl"));
        if (config.hasSupabase()) {
            final SupabaseClient userClient = new SupabaseClient(config.getSupabaseUrl(), config.getSupabaseKey());
            final SupabaseUserDataAccessObject supabase = new SupabaseUserDataAccessObject(userClient, userFactory);
            signupDataAccess = supabase;
            loginDataAccess = supabase;
            logoutDataAccess = supabase;
            currentUserDataAccess = supabase;
            userDirectory = supabase;

            final SupabaseCalendarDataAccessObject supabaseCalendars = new SupabaseCalendarDataAccessObject(
                    new SupabaseClient(config.getSupabaseUrl(), config.getSupabaseKey()));
            calendarDataAccess = supabaseCalendars;
            createCalendarDataAccess = supabaseCalendars;
            joinCalendarDataAccess = supabaseCalendars;
            // The same Supabase adapter stores and loads calendar events.
            addEventDataAccess = supabaseCalendars;
            memberCalendarsDataAccess = supabaseCalendars;
            schedulingDataAccess = new SupabaseSchedulingDataAccessObject(userClient, supabase, supabaseCalendars);
            demoCalendarStore = null;
        }
        else {
            final InMemoryUserDataAccessObject inMemory = new InMemoryUserDataAccessObject();
            signupDataAccess = inMemory;
            loginDataAccess = inMemory;
            logoutDataAccess = inMemory;
            currentUserDataAccess = inMemory;
            userDirectory = inMemory;

            final InMemoryCalendarDataAccessObject demo = DemoCalendarData.seed(LocalDate.now());
            calendarDataAccess = demo;
            createCalendarDataAccess = demo;
            joinCalendarDataAccess = demo;
            addEventDataAccess = demo;
            memberCalendarsDataAccess = userId -> List.of();
            schedulingDataAccess = new LocalSchedulingDataAccessObject(
                    Paths.get("data", "availability.json"), inMemory, inMemory, demo);
            demoCalendarStore = demo;
        }

        new ViewManager(cardPanel, cardLayout, viewManagerModel);
    }

    /**
     * Adds the sign-up screen.
     *
     * @return this builder
     */
    public AppBuilder addSignupView() {
        signupViewModel = new SignupViewModel();
        signupView = new SignupView(signupViewModel);
        cardPanel.add(signupView, signupView.getViewName());
        return this;
    }

    /**
     * Adds the log-in screen.
     *
     * @return this builder
     */
    public AppBuilder addLoginView() {
        loginViewModel = new LoginViewModel();
        loginView = new LoginView(loginViewModel);
        cardPanel.add(loginView, loginView.getViewName());
        return this;
    }

    /**
     * Adds the screen a user reaches once logged in.
     *
     * @return this builder
     */
    public AppBuilder addLoggedInView() {
        loggedInViewModel = new LoggedInViewModel();
        loggedInView = new LoggedInView(loggedInViewModel);
        cardPanel.add(loggedInView, loggedInView.getViewName());
        return this;
    }

    /**
     * Wires the sign-up use case to its screen.
     *
     * @return this builder
     */
    public AppBuilder addSignupUseCase() {
        final SignupOutputBoundary signupPresenter =
                new SignupPresenter(signupViewModel, viewManagerModel, loginViewModel.getViewName());
        final SignupInputBoundary signupInteractor =
                new SignupInteractor(signupDataAccess, signupPresenter, userFactory, passwordHasher);
        signupView.setSignupController(new SignupController(signupInteractor));
        return this;
    }

    /**
     * Wires the log-in use case to its screen. A user who logs in lands on the calendar, so the
     * Calendar View use case has to have been wired first.
     *
     * @return this builder
     */
    public AppBuilder addLoginUseCase() {
        final LoginOutputBoundary basePresenter = new LoginPresenter(loginViewModel, loggedInViewModel,
                viewManagerModel, signupViewModel.getViewName());
        final LoginOutputBoundary loginPresenter;
        if (demoCalendarStore == null) {
            loginPresenter = new ShowPersonalCalendarAfterLogin(basePresenter, this::openPersonalCalendar);
        }
        else {
            loginPresenter = new AdmitToDemoCalendar(
                    new OpenCalendarAfterLogin(basePresenter, viewCalendarController, DemoCalendarData.CALENDAR_ID),
                    demoCalendarStore, currentUserDataAccess);
        }
        final LoginInputBoundary loginInteractor =
                new LoginInteractor(loginDataAccess, loginPresenter, passwordHasher);
        loginView.setLoginController(new LoginController(loginInteractor));
        return this;
    }

    /**
     * Wires the log-out use case to the screens that offer it: the logged-in screen and the
     * calendar screen, which has to have been added first.
     *
     * @return this builder
     */
    public AppBuilder addLogoutUseCase() {
        final LogoutOutputBoundary logoutPresenter =
                new LogoutPresenter(loggedInViewModel, loginViewModel, viewManagerModel);
        final LogoutInputBoundary logoutInteractor =
                new LogoutInteractor(logoutDataAccess, logoutPresenter);
        final LogoutController logoutController = new LogoutController(logoutInteractor);
        loggedInView.setLogoutController(logoutController);
        calendarView.setLogoutAction(() -> {
            resetAvailabilityViews();
            logoutController.execute(loggedInViewModel.getState().getUsername());
        });
        return this;
    }

    /**
     * Wires Use Case 4 (Set Up Own Availability) to its screen and connects it from the calendar view.
     *
     * @return this builder
     */
    public AppBuilder addAvailabilityUseCase() {
        final AvailabilityViewModel viewModel = new AvailabilityViewModel();
        final AvailabilityPresenter presenter = new AvailabilityPresenter(viewModel);
        final AvailabilityController controller = new AvailabilityController(
                new AvailabilityInteractor(currentUserDataAccess, schedulingDataAccess, presenter), presenter);
        availabilityView = new AvailabilityView(viewModel, controller);
        availabilityView.setBackAction(this::showCalendarScreen);
        cardPanel.add(availabilityView, availabilityView.getViewName());
        if (calendarView != null) {
            calendarView.setAvailabilityAction(weekStart -> {
                availabilityView.openWeek(weekStart);
                viewManagerModel.setState(availabilityView.getViewName());
                viewManagerModel.firePropertyChanged();
            });
        }
        return this;
    }

    /**
     * Wires Use Case 15 (Filter Calendars to see user availability) to its screen and calendar view.
     *
     * @return this builder
     */
    public AppBuilder addFilterAvailabilityUseCase() {
        final FilterAvailabilityViewModel viewModel = new FilterAvailabilityViewModel();
        final FilterAvailabilityPresenter presenter = new FilterAvailabilityPresenter(viewModel);
        final FilterAvailabilityController controller = new FilterAvailabilityController(
                new FilterAvailabilityInteractor(currentUserDataAccess, schedulingDataAccess, presenter), presenter);
        filterAvailabilityView = new FilterAvailabilityView(viewModel, controller);
        filterAvailabilityView.setBackAction(this::showCalendarScreen);
        cardPanel.add(filterAvailabilityView, filterAvailabilityView.getViewName());
        if (calendarView != null) {
            calendarView.setFilterAvailabilityAction((activeCalendarId, weekStart) -> {
                filterAvailabilityView.openCalendar(activeCalendarId, weekStart);
                viewManagerModel.setState(filterAvailabilityView.getViewName());
                viewManagerModel.firePropertyChanged();
            });
        }
        return this;
    }

    /**
     * Wires Use Case 16 (Notify When Event Details Change) for event modification and cancellation flows.
     *
     * @return this builder
     */
    public AppBuilder addEventNotificationUseCase() {
        eventNotificationViewModel = new EventNotificationViewModel();
        final EventNotificationPresenter presenter = new EventNotificationPresenter(eventNotificationViewModel);
        eventNotifier = new EventNotificationInteractor(
                userDirectory, emailGateway, notificationFailures, presenter);
        return this;
    }

    /**
     * Returns the assembled event notification boundary (Use Case 16) for event mutation interactors.
     *
     * @return the event notification input boundary, or null if not yet added
     */
    public EventNotificationInputBoundary getEventNotifier() {
        return eventNotifier;
    }

    /**
     * Returns the view model reporting recent event notification outcomes.
     *
     * @return the event notification view model, or null if not yet added
     */
    public EventNotificationViewModel getEventNotificationViewModel() {
        return eventNotificationViewModel;
    }

    private void showCalendarScreen() {
        if (calendarViewModel != null) {
            viewManagerModel.setState(calendarViewModel.getViewName());
            viewManagerModel.firePropertyChanged();
        }
    }

    private void resetAvailabilityViews() {
        if (availabilityView != null) {
            availabilityView.reset();
        }
        if (filterAvailabilityView != null) {
            filterAvailabilityView.reset();
        }
    }

    /**
     * Adds the screen that shows one shared calendar.
     *
     * @return this builder
     */
    public AppBuilder addCalendarView() {
        calendarViewModel = new CalendarViewModel();
        calendarView = new CalendarView(calendarViewModel);
        cardPanel.add(calendarView, calendarView.getViewName());
        return this;
    }

    /**
     * Wires the Calendar View use case to its screen.
     *
     * @return this builder
     */
    public AppBuilder addViewCalendarUseCase() {
        final ViewCalendarOutputBoundary viewCalendarPresenter =
                new ViewCalendarPresenter(calendarViewModel, viewManagerModel);
        final ViewCalendarInputBoundary viewCalendarInteractor =
                new ViewCalendarInteractor(calendarDataAccess, currentUserDataAccess, viewCalendarPresenter);
        viewCalendarController = new ViewCalendarController(viewCalendarInteractor);
        calendarView.setSidebarActions(this::showPersonalCalendar, viewCalendarController::execute,
                this::showCreateCalendarDialog, this::showJoinCalendarDialog);
        calendarViewModel.addPropertyChangeListener(event -> refreshCalendarSidebar());
        return this;
    }

    public AppBuilder addAddEventUseCase() {
        final AddEventOutputBoundary addEventPresenter =
                new AddEventPresenter(calendarViewModel, viewCalendarController);

        final AddEventInputBoundary addEventInteractor =
                new AddEventInteractor(
                        addEventDataAccess,
                        currentUserDataAccess,
                        addEventPresenter
                );

        calendarView.setAddEventController(
                new AddEventController(addEventInteractor)
        );

        return this;
    }

    private void showPersonalCalendar() {
        calendarViewModel.setState(new CalendarState());
        calendarViewModel.firePropertyChanged();
    }

    private void openPersonalCalendar() {
        showPersonalCalendar();
        viewManagerModel.setState(calendarViewModel.getViewName());
        viewManagerModel.firePropertyChanged();
    }

    private void refreshCalendarSidebar() {
        final User user = currentUserDataAccess.getCurrentUser();
        if (demoCalendarStore != null) {
            calendarView.setSharedCalendars(user == null
                    ? Map.of() : demoCalendarStore.getCalendarsForMember(user.getId()));
            return;
        }
        final Map<Integer, String> calendars = new LinkedHashMap<>();
        if (user != null) {
            try {
                for (SharedCalendar calendar : memberCalendarsDataAccess.getCalendarsForMember(user.getId())) {
                    calendars.put(calendar.getCalendarId(), calendar.getCalendarName());
                }
            }
            catch (DataAccessException exception) {
                // The sidebar stays empty rather than breaking the screen; opening a calendar reports its own errors.
                calendars.clear();
            }
        }
        calendarView.setSharedCalendars(calendars);
    }

    private void showCreateCalendarDialog() {
        final JTextField name = new JTextField(20);
        final JPasswordField password = new JPasswordField(20);
        final JLabel error = new JLabel();
        final JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel("Calendar name"));
        form.add(name);
        form.add(new JLabel("Calendar password"));
        form.add(password);
        form.add(error);

        final CreateCalendarViewModel createViewModel = new CreateCalendarViewModel();
        createViewModel.addPropertyChangeListener(event -> error.setText(createViewModel.getState().getErrorMessage()));
        final CreateCalendarPresenter presenter = new CreateCalendarPresenter(createViewModel);
        final CreateCalendarController controller = new CreateCalendarController(
                new CreateCalendarInteractor(currentUserDataAccess, createCalendarDataAccess, passwordHasher, presenter));

        final Object[] options = {"Create", "Cancel"};
        while (JOptionPane.showOptionDialog(calendarView, form, "Create calendar",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]) == 0) {
            final char[] enteredPassword = password.getPassword();
            try {
                controller.execute(name.getText(), new String(enteredPassword));
            }
            finally {
                Arrays.fill(enteredPassword, '\0');
            }
            final CreateCalendarState state = createViewModel.getState();
            if (state.getCalendarId() != null) {
                final User user = currentUserDataAccess.getCurrentUser();
                if (demoCalendarStore != null) {
                    demoCalendarStore.saveUsername(user.getId(), user.getUsername());
                }
                viewCalendarController.execute(state.getCalendarId());
                break;
            }
        }
        password.setText("");
    }

    private void showJoinCalendarDialog() {
        final User user = currentUserDataAccess.getCurrentUser();
        if (demoCalendarStore != null && user != null) {
            demoCalendarStore.saveUsername(user.getId(), user.getUsername());
        }
        final JoinCalendarViewModel viewModel = new JoinCalendarViewModel();
        final JoinCalendarPresenter presenter = new JoinCalendarPresenter(viewCalendarController, viewModel);
        final JoinCalendarController controller = new JoinCalendarController(
                new JoinCalendarInteractor(currentUserDataAccess, joinCalendarDataAccess, passwordHasher, presenter));
        new JoinCalendarDialog(controller, viewModel).show(calendarView);
    }

    /**
     * Creates the window that hosts every view.
     *
     * @return the application window, not yet visible
     */
    public JFrame build() {
        final JFrame application = new JFrame(TITLE);
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        application.setSize(WIDTH, HEIGHT);
        application.setLocationRelativeTo(null);
        application.setLayout(new BorderLayout());
        application.add(cardPanel, BorderLayout.CENTER);

        viewManagerModel.setState(signupView.getViewName());
        viewManagerModel.firePropertyChanged();

        return application;
    }
}
