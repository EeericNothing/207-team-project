package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.sun.net.httpserver.HttpServer;

import interface_adapter.filter_availability.FilterAvailabilityViewModel;
import interface_adapter.view_calendar.CalendarState;
import interface_adapter.view_calendar.CalendarViewModel;
import interface_adapter.view_event.ViewEventViewModel;
import view.CalendarView;
import view.EditAvailabilityView;
import view.LoginView;
import view.SignupView;
import view.components.AvailabilityGrid;
import view.week_grid.GridGeometry;
import view.week_grid.WeekGridPanel;

/** Real windows, pointer/keyboard input and production wiring against disposable PostgreSQL. */
class DesktopJourneyIT {
    private final Path evidence = Path.of("target", "desktop-journey");
    private Robot robot;
    private AppBuilder builder;
    private JFrame frame;
    private HttpServer proxy;
    private String step = "startup";

    @Test
    @Timeout(value = 180, unit = TimeUnit.SECONDS)
    void twoPeopleUseEveryMvpFeatureThroughTheVisibleApplication() throws Exception {
        final String backend = System.getProperty("overlap.integration.url");
        assertNotNull(backend, "This journey requires the disposable PostgREST service.");
        assertTrue(List.of("localhost", "127.0.0.1").contains(URI.create(backend).getHost()));
        final String url = startSupabasePathProxy(backend);
        robot = new Robot();
        robot.setAutoDelay(35);
        frame = edt(() -> {
            builder = new AppBuilder(new AppConfig(url, "disposable-test-key"));
            final JFrame app = builder.addSignupView().addLoginView().addLoggedInView().addCalendarView()
                    .addSignupUseCase().addViewCalendarUseCase().addViewEventUseCase()
                    .addJoinLeaveEventUseCases().addDeleteEventUseCase().addModifyEventUseCase()
                    .addAddEventUseCase().addSetAvailabilityUseCase().addFilterAvailabilityUseCase()
                    .addLoginUseCase().addLogoutUseCase().build();
            app.setVisible(true);
            return app;
        });
        final String suffix = UUID.randomUUID().toString().substring(0, 8);
        final String alice = "gui-alice-" + suffix;
        final String bob = "gui-bob-" + suffix;
        final String calendarName = "GUI Team " + suffix;
        register(alice);
        login(alice);
        step = "create shared calendar";
        click("Create calendar");
        final Window create = dialog("Create calendar");
        type(fields(create).get(0), calendarName);
        type(fields(create).get(1), "pw");
        click("Create");
        await(() -> calendar().getCalendarName().equals(calendarName));
        final int calendarId = edt(() -> calendar().getCalendarId());
        assertTrue(calendarId > 0);
        markTodayFree();

        step = "add event";
        addEvent("GUI planning");
        await(() -> calendar().getEvents().size() == 1);
        openEvent();
        step = "edit event and cancel an edit";
        click("Edit event");
        final Window edit = dialog("Edit event");
        type(fields(edit).get(0), "Discarded edit");
        click("Cancel");
        assertEquals("GUI planning", edt(() -> event().getState().getName()));
        click("Edit event");
        type(fields(dialog("Edit event")).get(0), "GUI revised");
        click("Save");
        await(() -> event().getState().getName().equals("GUI revised"));
        screenshot("01-author-event");
        click("Close");
        click("Log out");
        click("Sign up");
        register(bob);
        login(bob);

        step = "join shared calendar";
        click("Join calendar");
        final Window join = dialog("Join calendar");
        type(fields(join).get(0), Integer.toString(calendarId));
        type(fields(join).get(1), "pw");
        click("Join");
        await(() -> calendar().getCalendarId() == calendarId);
        assertEquals(1, edt(() -> calendar().getEvents().size()));
        markTodayFree();
        step = "filter members";
        click("Filter");
        await(() -> filter().getState().isActive());
        final int slot = (LocalDate.now().getDayOfWeek().getValue() - 1) * 48 + 18;
        assertEquals(1, edt(() -> filter().getState().getFreeCounts()[slot]));
        click(FilterAvailabilityViewModel.ALL_FREE_OPTION_LABEL);
        assertEquals(0, edt(() -> filter().getState().getFreeCounts()[slot]));
        click("Filter");
        click(alice);
        assertEquals(1, edt(() -> filter().getState().getSelectedMemberIds().size()));
        assertEquals(1, edt(() -> filter().getState().getFreeCounts()[slot]));
        click("Filter");
        click("Clear availability filter");
        assertFalse(edt(() -> filter().getState().isActive()));
        click("Filter");
        robot.keyPress(KeyEvent.VK_ESCAPE);
        robot.keyRelease(KeyEvent.VK_ESCAPE);
        screenshot("02-member-filter");
        openEvent();
        assertFalse(edt(() -> event().getState().isAttending()));
        step = "join event";
        click("Join");
        await(() -> event().getState().isAttending());
        assertEquals(2, edt(() -> event().getState().getAttendeeNames().size()));
        click("Close");
        assertEquals(0, edt(() -> filter().getState().getFreeCounts()[slot]));

        step = "view and leave personal event";
        click("My calendar");
        await(() -> calendar().getCalendarId() == 0);
        assertEquals(1, edt(() -> calendar().getEvents().size()));
        openEvent();
        assertEquals("GUI revised", edt(() -> event().getState().getName()));
        click("Leave");
        await(() -> !event().getState().isOpen());
        await(() -> calendar().getEvents().isEmpty());
        click(calendarName);
        await(() -> calendar().getCalendarId() == calendarId);
        leaveCalendar();
        click("Log out");
        login(alice);
        click(calendarName);
        await(() -> calendar().getCalendarId() == calendarId);
        assertEquals(1, edt(() -> calendar().getMemberNames().size()));
        assertEquals("GUI revised", edt(() -> calendar().getEvents().get(0).getName()));

        step = "author leaves and cancels event";
        openEvent();
        click("Leave");
        await(() -> !event().getState().isOpen() && calendar().getEvents().isEmpty());
        addEvent("GUI delete me");
        openEvent();
        step = "delete event with confirmation";
        click("Delete event");
        dialog("Delete event");
        click("Yes");
        await(() -> calendar().getEvents().isEmpty());
        leaveCalendar();
        screenshot("03-final-personal-calendar");
        click("Log out");
        await(() -> field(builder, "loginView", LoginView.class).isShowing());
        System.out.println("DESKTOP JOURNEY PASSED: UC1-UC15 through visible windows and real mouse/keyboard input.");
    }

    private void register(String name) throws Exception {
        step = "signup " + name;
        final SignupView signup = edt(() -> field(builder, "signupView", SignupView.class));
        type(field(signup, "usernameInputField", JTextField.class), name);
        type(field(signup, "emailInputField", JTextField.class), name + "@example.com");
        type(field(signup, "passwordInputField", JTextField.class), "pw");
        type(field(signup, "repeatPasswordInputField", JTextField.class), "pw");
        click("Create Account");
        await(() -> field(builder, "loginView", LoginView.class).isShowing());
    }

    private void login(String name) throws Exception {
        step = "login " + name;
        final LoginView login = edt(() -> field(builder, "loginView", LoginView.class));
        type(field(login, "usernameInputField", JTextField.class), name);
        type(field(login, "passwordInputField", JTextField.class), "pw");
        click("Log In");
        await(() -> field(builder, "calendarView", CalendarView.class).isShowing());
    }

    private void markTodayFree() throws Exception {
        step = "edit, cancel and save availability";
        click("Edit availability");
        final EditAvailabilityView editor = edt(() -> field(builder, "editAvailabilityView", EditAvailabilityView.class));
        final AvailabilityGrid grid = field(editor, "grid", AvailabilityGrid.class);
        final int column = LocalDate.now().getDayOfWeek().getValue();
        clickCell(grid, 18, column);
        click("Cancel changes");
        assertFalse(edt(() -> grid.copyDraft()[(column - 1) * 48 + 18]));
        clickCell(grid, 18, column);
        clickCell(grid, 19, column);
        click("Save");
        click("Back to calendar");
        click("Edit availability");
        assertTrue(edt(() -> grid.copyDraft()[(column - 1) * 48 + 18]));
        assertTrue(edt(() -> grid.copyDraft()[(column - 1) * 48 + 19]));
        click("Back to calendar");
    }

    private void addEvent(String name) throws Exception {
        step = "add event " + name;
        click("Add Event");
        type(fields(dialog("Add Event")).get(0), name);
        click("Save");
        await(() -> calendar().getEvents().size() == 1);
    }

    private void leaveCalendar() throws Exception {
        step = "leave calendar";
        click("Leave calendar");
        dialog("Leave calendar");
        click("Leave");
        await(() -> calendar().getCalendarId() == 0);
    }

    private void openEvent() throws Exception {
        step = "open event from calendar grid";
        final WeekGridPanel grid = edt(() -> field(field(builder, "calendarView", CalendarView.class),
                "weekGrid", WeekGridPanel.class));
        final Point point = edt(() -> {
            final GridGeometry geometry = new GridGeometry(grid.getWidth(), 56, 32, 48);
            final Rectangle rect = new Rectangle(geometry.columnX(LocalDate.now().getDayOfWeek().getValue() - 1),
                    geometry.yOf(9 * 60), geometry.getColumnWidth(), 48);
            grid.scrollRectToVisible(rect);
            final Point position = grid.getLocationOnScreen();
            position.translate(rect.x + rect.width / 2, rect.y + rect.height / 2);
            return position;
        });
        clickPoint(point);
        await(() -> event().getState().isOpen());
        dialog(edt(() -> event().getState().getName()));
    }

    private void clickCell(JTable table, int row, int column) throws Exception {
        final Point point = edt(() -> {
            final Rectangle cell = table.getCellRect(row, column, true);
            table.scrollRectToVisible(cell);
            final Point position = table.getLocationOnScreen();
            position.translate(cell.x + cell.width / 2, cell.y + cell.height / 2);
            return position;
        });
        clickPoint(point);
    }

    private void click(String text) throws Exception {
        final AbstractButton button = edt(() -> {
            final Window[] windows = Window.getWindows();
            for (int i = windows.length - 1; i >= 0; i--) {
                final List<AbstractButton> buttons = components(windows[i], AbstractButton.class);
                for (AbstractButton candidate : buttons) {
                    if (candidate.isShowing() && candidate.isEnabled() && text.equals(candidate.getText())) {
                        return candidate;
                    }
                }
            }
            throw new AssertionError("No visible enabled button: " + text + " during " + step);
        });
        click(button);
    }

    private void click(Component component) throws Exception {
        clickPoint(edt(() -> {
            final Point point = component.getLocationOnScreen();
            point.translate(component.getWidth() / 2, component.getHeight() / 2);
            return point;
        }));
    }

    private void clickPoint(Point point) {
        robot.mouseMove(point.x, point.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
    }

    private void type(JTextField field, String value) throws Exception {
        click(field);
        await(field::isFocusOwner);
        robot.delay(150);
        if (!edt(field::isFocusOwner)) {
            click(field);
            await(field::isFocusOwner);
        }
        robot.keyPress(KeyEvent.VK_CONTROL);
        robot.keyPress(KeyEvent.VK_A);
        robot.keyRelease(KeyEvent.VK_A);
        robot.keyRelease(KeyEvent.VK_CONTROL);
        for (char character : value.toCharArray()) {
            final boolean shift = Character.isUpperCase(character) || character == '@';
            final int key = character == '@' ? KeyEvent.VK_2
                    : KeyEvent.getExtendedKeyCodeForChar(Character.toUpperCase(character));
            if (shift) {
                robot.keyPress(KeyEvent.VK_SHIFT);
            }
            robot.keyPress(key);
            robot.keyRelease(key);
            if (shift) {
                robot.keyRelease(KeyEvent.VK_SHIFT);
            }
        }
        robot.waitForIdle();
        assertEquals(value, edt(field::getText), "Keyboard input during " + step + "; focus owner: "
                + edt(() -> KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner()));
    }

    private Window dialog(String title) throws Exception {
        await(() -> Arrays.stream(Window.getWindows()).anyMatch(window -> window.isShowing()
                && window instanceof Dialog && title.equals(((Dialog) window).getTitle())));
        return edt(() -> Arrays.stream(Window.getWindows()).filter(window -> window.isShowing()
                && window instanceof Dialog && title.equals(((Dialog) window).getTitle())).reduce((a, b) -> b)
                .orElseThrow());
    }

    private List<JTextField> fields(Window window) throws Exception {
        return edt(() -> components(window, JTextField.class));
    }

    private static <T> List<T> components(Component root, Class<T> type) {
        final List<T> result = new ArrayList<>();
        if (type.isInstance(root)) {
            result.add(type.cast(root));
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                result.addAll(components(child, type));
            }
        }
        return result;
    }

    private CalendarState calendar() {
        return field(builder, "calendarViewModel", CalendarViewModel.class).getState();
    }

    private ViewEventViewModel event() {
        return field(builder, "viewEventViewModel", ViewEventViewModel.class);
    }

    private FilterAvailabilityViewModel filter() {
        return field(builder, "filterAvailabilityViewModel", FilterAvailabilityViewModel.class);
    }

    private void await(BooleanSupplier condition) throws Exception {
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            if (edt(condition::getAsBoolean)) {
                return;
            }
            Thread.sleep(40);
        }
        throw new AssertionError("Timed out during " + step);
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        final FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static <T> T field(Object object, String name, Class<T> type) {
        try {
            final Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(object));
        }
        catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    /** Routes the normal /rest/v1 URL to PostgREST, without replacing any application adapter. */
    private String startSupabasePathProxy(String backend) throws Exception {
        final HttpClient transport = HttpClient.newHttpClient();
        proxy = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        proxy.createContext("/rest/v1/", exchange -> {
            try {
                final String path = exchange.getRequestURI().toString().substring("/rest/v1".length());
                final HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(backend + path))
                        .method(exchange.getRequestMethod(),
                                HttpRequest.BodyPublishers.ofByteArray(exchange.getRequestBody().readAllBytes()));
                for (String header : List.of("Content-Type", "Prefer", "apikey")) {
                    final String value = exchange.getRequestHeaders().getFirst(header);
                    if (value != null) {
                        request.header(header, value);
                    }
                }
                final HttpResponse<byte[]> response = transport.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(response.statusCode(), response.body().length == 0 ? -1 : response.body().length);
                exchange.getResponseBody().write(response.body());
            }
            catch (Exception exception) {
                exchange.sendResponseHeaders(500, -1);
            }
            finally {
                exchange.close();
            }
        });
        proxy.start();
        return "http://127.0.0.1:" + proxy.getAddress().getPort();
    }

    private void screenshot(String name) throws Exception {
        Files.createDirectories(evidence);
        ImageIO.write(robot.createScreenCapture(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize())),
                "png", evidence.resolve(name + ".png").toFile());
    }

    @AfterEach
    void closeWindowsAndRecordTheLastStep() throws Exception {
        System.out.println("Desktop journey last step: " + step);
        edt(() -> {
            System.out.println("Focus owner: "
                    + KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner());
            for (Window window : Window.getWindows()) {
                if (window.isShowing()) {
                    System.out.println("Visible window: " + window.getClass().getName()
                            + " focused=" + window.isFocused() + " active=" + window.isActive()
                            + " title=" + (window instanceof Dialog ? ((Dialog) window).getTitle() : "application"));
                    for (JTextField field : components(window, JTextField.class)) {
                        System.out.println("Text field: showing=" + field.isShowing()
                                + " focusable=" + field.isFocusable() + " enabled=" + field.isEnabled()
                                + " bounds=" + field.getBounds());
                    }
                }
            }
            return null;
        });
        if (robot != null) {
            screenshot("last-state");
        }
        edt(() -> {
            for (Window window : Window.getWindows()) {
                window.dispose();
            }
            return null;
        });
        if (proxy != null) {
            proxy.stop(0);
        }
    }
}
