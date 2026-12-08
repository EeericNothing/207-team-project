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

import data_access.FileAvailabilityDataAccessObject;
import data_access.FileNotificationFailureLog;
import data_access.InMemoryCalendarDataAccessObject;
import data_access.InMemoryUserDataAccessObject;
import data_access.PlainTextPasswordHasher;
import data_access.ResendEmailService;
import data_access.SupabaseAvailabilityDataAccessObject;
import data_access.SupabaseCalendarDataAccessObject;
import data_access.SupabaseClient;
import data_access.SupabaseUserDataAccessObject;
import entity.CommonUserFactory;
import entity.SharedCalendar;
import entity.User;
import entity.UserFactory;
import interface_adapter.ApplicationName;
import interface_adapter.ViewManagerModel;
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
import interface_adapter.leave_calendar.LeaveCalendarController;
import interface_adapter.leave_calendar.LeaveCalendarPresenter;
import interface_adapter.event.AddEventController;
import interface_adapter.event.AddEventPresenter;
import interface_adapter.event.DeleteEventController;
import interface_adapter.event.DeleteEventPresenter;
import interface_adapter.event.EventViewModel;
import interface_adapter.event.JoinEventController;
import interface_adapter.event.JoinEventPresenter;
import interface_adapter.event.LeaveEventController;
import interface_adapter.event.LeaveEventPresenter;
import interface_adapter.event.ModifyEventController;
import interface_adapter.event.ModifyEventPresenter;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.notify_event.NotifyEventPresenter;
import interface_adapter.notify_event.NotifyEventViewModel;
import interface_adapter.set_availability.SetAvailabilityController;
import interface_adapter.set_availability.SetAvailabilityPresenter;
import interface_adapter.set_availability.SetAvailabilityViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.ViewCalendarController;
import interface_adapter.view_calendar.ViewCalendarPresenter;
import interface_adapter.view_calendar.ViewMyCalendarController;
import interface_adapter.view_event.ViewEventController;
import interface_adapter.view_event.ViewEventPresenter;
import interface_adapter.view_event.ViewEventViewModel;
import use_case.CurrentUserDataAccessInterface;
import use_case.DataAccessException;
import use_case.PasswordHasher;
import use_case.add_event.AddEventDataAccessInterface;
import use_case.add_event.AddEventInputBoundary;
import use_case.add_event.AddEventInteractor;
import use_case.add_event.AddEventOutputBoundary;
import use_case.create_calendar.CreateCalendarDataAccessInterface;
import use_case.create_calendar.CreateCalendarInteractor;
import use_case.filter_availability.FilterAvailabilityDataAccessInterface;
import use_case.filter_availability.FilterAvailabilityInteractor;
import use_case.delete_event.DeleteEventDataAccessInterface;
import use_case.delete_event.DeleteEventInteractor;
import use_case.join_event.JoinEventDataAccessInterface;
import use_case.join_event.JoinEventInteractor;
import use_case.join_calendar.JoinCalendarDataAccessInterface;
import use_case.join_calendar.JoinCalendarInteractor;
import use_case.leave_calendar.LeaveCalendarDataAccessInterface;
import use_case.leave_calendar.LeaveCalendarInteractor;
import use_case.login.LoginUserDataAccessInterface;
import use_case.leave_event.LeaveEventDataAccessInterface;
import use_case.leave_event.LeaveEventInteractor;
import use_case.logout.LogoutUserDataAccessInterface;
import use_case.modify_event.ModifyEventDataAccessInterface;
import use_case.modify_event.ModifyEventInteractor;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInteractor;
import use_case.logout.LogoutOutputBoundary;
import use_case.notify_event.EmailServiceInterface;
import use_case.notify_event.NotificationFailureLogInterface;
import use_case.notify_event.NotifyEventInputBoundary;
import use_case.notify_event.NotifyEventInteractor;
import use_case.notify_event.NotifyEventUserDataAccessInterface;
import use_case.set_availability.SetAvailabilityDataAccessInterface;
import use_case.set_availability.SetAvailabilityInteractor;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_calendar.MemberCalendarsDataAccessInterface;
import use_case.view_calendar.ViewCalendarDataAccessInterface;
import use_case.view_calendar.ViewCalendarInputBoundary;
import use_case.view_calendar.ViewCalendarInteractor;
import use_case.view_calendar.ViewCalendarOutputBoundary;
import use_case.view_calendar.ViewMyCalendarDataAccessInterface;
import use_case.view_calendar.ViewMyCalendarInputBoundary;
import use_case.view_calendar.ViewMyCalendarInteractor;
import use_case.view_event.ViewEventDataAccessInterface;
import use_case.view_event.ViewEventInputBoundary;
import use_case.view_event.ViewEventInteractor;
import use_case.view_event.ViewEventOutputBoundary;
import view.CalendarView;
import view.EditAvailabilityView;
import view.EventDialog;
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
    private final NotifyEventUserDataAccessInterface notifyUserDataAccess;
    private final SetAvailabilityDataAccessInterface setAvailabilityDataAccess;
    private final FilterAvailabilityDataAccessInterface filterAvailabilityDataAccess;
    private final EmailServiceInterface emailService;
    private final NotificationFailureLogInterface notificationFailureLog;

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
    private final ViewMyCalendarDataAccessInterface myCalendarDataAccess;
    private final CreateCalendarDataAccessInterface createCalendarDataAccess;
    private final JoinCalendarDataAccessInterface joinCalendarDataAccess;
    private final LeaveCalendarDataAccessInterface leaveCalendarDataAccess;
    private final AddEventDataAccessInterface addEventDataAccess;
    private final MemberCalendarsDataAccessInterface memberCalendarsDataAccess;

    /** Where Event View reads events, calendars and usernames from. */
    private final ViewEventDataAccessInterface viewEventDataAccess;

    /** Where Join Event and Leave Event read and change events. */
    private final JoinEventDataAccessInterface joinEventDataAccess;
    private final LeaveEventDataAccessInterface leaveEventDataAccess;

    /** Where Delete Event reads and removes events. */
    private final DeleteEventDataAccessInterface deleteEventDataAccess;

    /** Where Modify Event reads and changes events. */
    private final ModifyEventDataAccessInterface modifyEventDataAccess;

    /** The sample data, only when Supabase is not configured; null otherwise. */
    private final InMemoryCalendarDataAccessObject demoCalendarStore;
    private CalendarView calendarView;
    private CalendarViewModel calendarViewModel;
    private ViewCalendarController viewCalendarController;
    private EditAvailabilityView editAvailabilityView;
    private FilterAvailabilityViewModel filterAvailabilityViewModel;
    private NotifyEventViewModel notifyEventViewModel;
    private NotifyEventInputBoundary eventNotifier;
    private ViewMyCalendarController viewMyCalendarController;
    private ViewEventViewModel viewEventViewModel;
    private ViewEventController viewEventController;
    private EventDialog eventDialog;

    /** What joining, leaving, editing and deleting an event report to; the event dialog listens to it. */
    private final EventViewModel eventViewModel = new EventViewModel();

    /**
     * Chooses where accounts are stored and prepares the window.
     *
     * <p>Accounts go to Supabase when config.properties names a project. Without that
     * file the program runs against storage that lasts only as long as the program,
     * so a teammate who does not have the key can still work on their own screens.</p>
     */
    public AppBuilder() {
        this(AppConfig.load(), null, null);
    }

    AppBuilder(AppConfig config, EmailServiceInterface emailOverride, NotificationFailureLogInterface failureOverride) {
        emailService = emailOverride == null
                ? new ResendEmailService(config.getEmailApiKey(), config.getEmailFrom()) : emailOverride;
        notificationFailureLog = failureOverride == null ? new FileNotificationFailureLog(
                Paths.get("data", "notification-failures.jsonl")) : failureOverride;
        if (config.hasSupabase()) {
            final SupabaseClient userClient = new SupabaseClient(config.getSupabaseUrl(), config.getSupabaseKey());
            final SupabaseUserDataAccessObject supabase = new SupabaseUserDataAccessObject(userClient, userFactory);
            signupDataAccess = supabase;
            loginDataAccess = supabase;
            logoutDataAccess = supabase;
            currentUserDataAccess = supabase;
            notifyUserDataAccess = supabase;

            final SupabaseCalendarDataAccessObject supabaseCalendars = new SupabaseCalendarDataAccessObject(
                    new SupabaseClient(config.getSupabaseUrl(), config.getSupabaseKey()));
            calendarDataAccess = supabaseCalendars;
            myCalendarDataAccess = supabaseCalendars;
            createCalendarDataAccess = supabaseCalendars;
            joinCalendarDataAccess = supabaseCalendars;
            leaveCalendarDataAccess = supabaseCalendars;
            // The same Supabase adapter stores and loads calendar events.
            addEventDataAccess = supabaseCalendars;
            memberCalendarsDataAccess = supabaseCalendars;

            final SupabaseAvailabilityDataAccessObject supabaseAvailability =
                    new SupabaseAvailabilityDataAccessObject(userClient, supabaseCalendars);
            setAvailabilityDataAccess = supabaseAvailability;
            filterAvailabilityDataAccess = supabaseAvailability;
            viewEventDataAccess = supabaseCalendars;
            joinEventDataAccess = supabaseCalendars;
            leaveEventDataAccess = supabaseCalendars;
            deleteEventDataAccess = supabaseCalendars;
            modifyEventDataAccess = supabaseCalendars;
            demoCalendarStore = null;
        }
        else {
            final InMemoryUserDataAccessObject inMemory = new InMemoryUserDataAccessObject();
            signupDataAccess = inMemory;
            loginDataAccess = inMemory;
            logoutDataAccess = inMemory;
            currentUserDataAccess = inMemory;
            notifyUserDataAccess = inMemory;

            final InMemoryCalendarDataAccessObject demo = DemoCalendarData.seed(LocalDate.now());
            calendarDataAccess = demo;
            myCalendarDataAccess = demo;
            createCalendarDataAccess = demo;
            joinCalendarDataAccess = demo;
            leaveCalendarDataAccess = demo;
            addEventDataAccess = demo;
            memberCalendarsDataAccess = userId -> List.of();

            final FileAvailabilityDataAccessObject localAvailability = new FileAvailabilityDataAccessObject(
                    Paths.get("data", "availability.json"), inMemory, inMemory, demo);
            setAvailabilityDataAccess = localAvailability;
            filterAvailabilityDataAccess = localAvailability;
            viewEventDataAccess = demo;
            joinEventDataAccess = demo;
            leaveEventDataAccess = demo;
            deleteEventDataAccess = demo;
            modifyEventDataAccess = demo;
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
            resetAvailabilityState();
            logoutController.execute(loggedInViewModel.getState().getUsername());
        });
        return this;
    }

    /**
     * Wires Use Case 4 (Set Up Own Availability) to its screen and connects it from the calendar view.
     *
     * @return this builder
     */
    public AppBuilder addSetAvailabilityUseCase() {
        final SetAvailabilityViewModel viewModel = new SetAvailabilityViewModel();
        final SetAvailabilityPresenter presenter = new SetAvailabilityPresenter(viewModel);
        final SetAvailabilityController controller = new SetAvailabilityController(
                new SetAvailabilityInteractor(currentUserDataAccess, setAvailabilityDataAccess, presenter));
        editAvailabilityView = new EditAvailabilityView(viewModel, controller);
        editAvailabilityView.setBackAction(this::showCalendarScreen);
        cardPanel.add(editAvailabilityView, editAvailabilityView.getViewName());
        if (calendarView != null) {
            calendarView.setEditAvailabilityAction(weekStart -> {
                editAvailabilityView.openPeriod(weekStart);
                viewManagerModel.setState(editAvailabilityView.getViewName());
                viewManagerModel.firePropertyChanged();
            });
        }
        return this;
    }

    /**
     * Wires Use Case 15 (Filter Calendars to see user availability) directly into the calendar screen.
     *
     * @return this builder
     */
    public AppBuilder addFilterAvailabilityUseCase() {
        filterAvailabilityViewModel = new FilterAvailabilityViewModel();
        final FilterAvailabilityPresenter presenter =
                new FilterAvailabilityPresenter(filterAvailabilityViewModel);
        final FilterAvailabilityController controller = new FilterAvailabilityController(
                new FilterAvailabilityInteractor(currentUserDataAccess, filterAvailabilityDataAccess, presenter));
        if (calendarView != null) {
            calendarView.setAvailabilityFilter(controller, filterAvailabilityViewModel);
        }
        return this;
    }

    /**
     * Wires Use Case 16 (Notify When Event Details Change) for event editing and cancellation flows.
     *
     * @return this builder
     */
    public AppBuilder addNotifyEventUseCase() {
        if (eventNotifier != null) {
            return this;
        }
        notifyEventViewModel = new NotifyEventViewModel();
        notifyEventViewModel.addPropertyChangeListener(event -> {
            if (calendarView != null) {
                final interface_adapter.notify_event.NotifyEventState summary = notifyEventViewModel.getState();
                calendarView.setNotificationSummary(summary.getSummaryMessage(),
                        !summary.getFailedAttendees().isEmpty());
            }
        });
        final NotifyEventPresenter presenter = new NotifyEventPresenter(notifyEventViewModel);
        eventNotifier = new NotifyEventInteractor(
                notifyUserDataAccess, emailService, notificationFailureLog, presenter);
        return this;
    }

    /**
     * Returns the Use Case 16 notification boundary so event-editing/cancellation interactors can invoke it.
     *
     * @return the event notification input boundary, creating it once if needed
     */
    public NotifyEventInputBoundary getEventNotifier() {
        addNotifyEventUseCase();
        return eventNotifier;
    }

    /**
     * Returns the view model holding the latest Use Case 16 notification summary.
     *
     * @return the notification view model, or null if not yet wired
     */
    public NotifyEventViewModel getNotifyEventViewModel() {
        return notifyEventViewModel;
    }

    private void showCalendarScreen() {
        calendarView.refreshAvailabilityFilter();
        if (calendarViewModel != null) {
            viewManagerModel.setState(calendarViewModel.getViewName());
            viewManagerModel.firePropertyChanged();
        }
    }

    private void resetAvailabilityState() {
        if (editAvailabilityView != null) {
            editAvailabilityView.reset();
        }
        if (filterAvailabilityViewModel != null) {
            filterAvailabilityViewModel.clear();
        }
        if (notifyEventViewModel != null) {
            notifyEventViewModel.setState(new interface_adapter.notify_event.NotifyEventState());
            notifyEventViewModel.firePropertyChanged();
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
        final ViewMyCalendarInputBoundary viewMyCalendarInteractor =
                new ViewMyCalendarInteractor(myCalendarDataAccess, currentUserDataAccess, viewCalendarPresenter);
        viewMyCalendarController = new ViewMyCalendarController(viewMyCalendarInteractor);
        calendarView.setSidebarActions(this::showPersonalCalendar, viewCalendarController::execute,
                this::showCreateCalendarDialog, this::showJoinCalendarDialog);
        calendarViewModel.addPropertyChangeListener(event -> refreshCalendarSidebar());
        final LeaveCalendarPresenter leavePresenter =
                new LeaveCalendarPresenter(calendarViewModel, this::showPersonalCalendar);
        final LeaveCalendarInteractor leaveInteractor =
                new LeaveCalendarInteractor(currentUserDataAccess, leaveCalendarDataAccess,
                        leavePresenter, getEventNotifier());
        final LeaveCalendarController leaveController = new LeaveCalendarController(leaveInteractor);
        calendarView.setLeaveCalendarAction(leaveController::execute);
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

    /**
     * Wires the Event View use case: clicking an event on the calendar opens it in a dialog, and a
     * calendar that is found to be out of date reloads itself. The Calendar View use case has to
     * have been wired first.
     *
     * @return this builder
     */
    public AppBuilder addViewEventUseCase() {
        viewEventViewModel = new ViewEventViewModel();
        eventDialog = new EventDialog(calendarView, viewEventViewModel);
        calendarView.setRefreshAction(
                this::reloadShownCalendar);

        final ViewEventOutputBoundary viewEventPresenter =
                new ViewEventPresenter(viewEventViewModel, calendarViewModel);
        final ViewEventInputBoundary viewEventInteractor =
                new ViewEventInteractor(viewEventDataAccess, currentUserDataAccess, viewEventPresenter);
        viewEventController = new ViewEventController(viewEventInteractor);
        calendarView.addEventSelectionListener(this::openEvent);

        eventViewModel.addPropertyChangeListener(new RefreshEventDialogAfterAction(eventViewModel,
                viewEventViewModel, eventDialog::close, this::openEvent, this::reloadCalendar));
        return this;
    }

    /**
     * Wires the Join Event and Leave Event use cases to the one button in the event dialog. The
     * button joins while the user is not attending and leaves while they are, and the dialog and
     * calendar are brought up to date afterwards (see {@link #addViewEventUseCase()}). The Event
     * View use case has to have been wired first.
     *
     * @return this builder
     */
    public AppBuilder addJoinLeaveEventUseCases() {
        final JoinEventController joinEventController = new JoinEventController(
                new JoinEventInteractor(joinEventDataAccess, currentUserDataAccess,
                        new JoinEventPresenter(eventViewModel)));
        final LeaveEventController leaveEventController = new LeaveEventController(
                new LeaveEventInteractor(leaveEventDataAccess, currentUserDataAccess,
                        new LeaveEventPresenter(eventViewModel), getEventNotifier()));
        eventDialog.setJoinAction(joinEventController::execute);
        eventDialog.setLeaveAction(leaveEventController::execute);
        return this;
    }

    /**
     * Wires the Delete Event use case to the Delete button in the event dialog, which only the
     * author of an event sees. The Event View use case has to have been wired first.
     *
     * @return this builder
     */
    public AppBuilder addDeleteEventUseCase() {
        final DeleteEventController deleteEventController = new DeleteEventController(
                new DeleteEventInteractor(deleteEventDataAccess, currentUserDataAccess,
                        new DeleteEventPresenter(eventViewModel), getEventNotifier()));
        eventDialog.setDeleteAction(deleteEventController::execute);
        return this;
    }

    /**
     * Wires the Modify Event use case to the Edit button in the event dialog, which only the
     * author of an event sees. After a successful edit the dialog shows the event's new details
     * and the calendar behind it reloads (see {@link #addViewEventUseCase()}). The Event View use
     * case has to have been wired first.
     *
     * @return this builder
     */
    public AppBuilder addModifyEventUseCase() {
        final ModifyEventController modifyEventController = new ModifyEventController(
                new ModifyEventInteractor(modifyEventDataAccess, currentUserDataAccess,
                        new ModifyEventPresenter(eventViewModel), getEventNotifier()));
        eventDialog.setEditAction(modifyEventController::execute);
        return this;
    }

    private void openEvent(int eventId) {
        viewEventController.execute(eventId, calendarViewModel.getState().getCalendarId());
    }

    /**
     * Asks the calendar screen to reload itself, the same way an out-of-date event does. A message
     * given here is shown again once the reload has finished.
     */
    private void reloadCalendar(String message) {
        final CalendarState calendarState = calendarViewModel.getState();
        calendarState.setErrorMessage(message);
        calendarState.setRefreshRequested(true);
        calendarViewModel.firePropertyChanged();
    }

    private void showPersonalCalendar() {
        calendarViewModel.setState(new CalendarState());
        calendarViewModel.firePropertyChanged();
        viewMyCalendarController.execute();
    }

    private void reloadShownCalendar() {
        final int calendarId = calendarViewModel.getState().getCalendarId();
        if (calendarId == ViewMyCalendarInteractor.MY_CALENDAR_ID) {
            viewMyCalendarController.execute();
        }
        else {
            viewCalendarController.execute(calendarId);
        }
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
                new CreateCalendarInteractor(currentUserDataAccess, createCalendarDataAccess,
                        passwordHasher, presenter));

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
