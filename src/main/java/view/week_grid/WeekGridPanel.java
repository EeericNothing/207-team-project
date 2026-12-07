package view.week_grid;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import javax.swing.JPanel;
import javax.swing.Scrollable;

import interface_adapter.view_calendar.CalendarEventItem;
import interface_adapter.view_calendar.CalendarViewModel;
import view.components.UiTheme;

/**
 * Draws one week of a calendar as a grid: a column for each day, a row for each hour, and
 * a block for each event.
 *
 * <p>It draws what it is given and reports clicks on events to its listeners. Every
 * measurement comes from {@link GridGeometry} and every decision about which events fall
 * in the week from {@link WeekWindow}, so this class is only the painting.</p>
 */
public class WeekGridPanel extends JPanel implements Scrollable {

    private static final long serialVersionUID = 1L;

    private static final int GUTTER_WIDTH = 56;
    private static final int HEADER_HEIGHT = 32;
    private static final int HOUR_HEIGHT = 48;
    private static final int PREFERRED_WIDTH = 760;
    private static final int TEXT_PADDING = 4;
    private static final int HOURS = 24;
    private static final int SLOTS_PER_DAY = 48;
    private static final int SLOT_MINUTES = 30;
    private static final int HOVER_OFFSET = 14;
    // The grid is drawn in the application's own colours, which live in UiTheme and
    // only there, so that the calendar and the screens around it stay one program.
    private static final Color HOVER_BACKGROUND = UiTheme.TODAY_TINT;
    private static final Color GRID_LINE = UiTheme.GRID_LINE;
    private static final Color TODAY_TINT = UiTheme.TODAY_TINT;
    private static final Color TEXT_COLOR = UiTheme.TEXT;
    private static final Color[] BLOCK_COLORS = UiTheme.EVENT_COLOURS;
    private static final Color[] HEATMAP_COLORS = UiTheme.HEATMAP_COLOURS;
    private static final DateTimeFormatter DAY_HEADING = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH);

    private final List<EventSelectionListener> listeners = new ArrayList<>();

    private WeekWindow week;
    private LocalDate today;
    private List<CalendarEventItem> items = new ArrayList<>();
    private List<LaidOutBlock> blocks = new ArrayList<>();
    private int[] heatmapCounts;
    private int heatmapSelectedCount;
    private List<List<String>> heatmapFreeMembers = Collections.emptyList();
    private String hoverText;
    private Point hoverPoint = new Point();

    /**
     * Creates a grid showing the given week.
     *
     * @param week  the week to show
     * @param today the day to highlight
     */
    public WeekGridPanel(WeekWindow week, LocalDate today) {
        this.week = week;
        this.today = today;
        setBackground(UiTheme.SURFACE);
        setFont(UiTheme.SMALL);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                clickAt(event.getX(), event.getY());
            }

            @Override
            public void mouseExited(MouseEvent event) {
                hoverAt(-1, -1);
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                hoverAt(event.getX(), event.getY());
            }
        });
    }

    /**
     * Shows a different week.
     *
     * @param week the week to show
     */
    public void setWeek(WeekWindow week) {
        this.week = week;
        layOutBlocks();
    }

    /**
     * Sets the events to draw. Only the parts that fall in the shown week are drawn.
     *
     * @param items the calendar's events, in order of start time
     */
    public void setItems(List<CalendarEventItem> items) {
        this.items = new ArrayList<>(items);
        layOutBlocks();
    }

    /**
     * Sets the day to highlight.
     *
     * @param today today's date
     */
    public void setToday(LocalDate today) {
        this.today = today;
        repaint();
    }

    /**
     * Displays a Use Case 15 availability heatmap overlay behind the week's events.
     *
     * @param freeCounts        336 half-hour counts of free selected members
     * @param selectedCount     number of members currently selected in the filter
     * @param freeMembersBySlot names of free members per half-hour slot (for hover tooltips)
     */
    public void setAvailabilityHeatmap(int[] freeCounts, int selectedCount,
                                       List<List<String>> freeMembersBySlot) {
        if (freeCounts == null || freeCounts.length != WeekWindow.DAYS * SLOTS_PER_DAY) {
            clearAvailabilityHeatmap();
            return;
        }
        this.heatmapCounts = freeCounts.clone();
        this.heatmapSelectedCount = selectedCount;
        this.heatmapFreeMembers = freeMembersBySlot == null ? Collections.emptyList() : freeMembersBySlot;
        repaint();
    }

    /**
     * Removes any active availability heatmap overlay.
     */
    public void clearAvailabilityHeatmap() {
        this.heatmapCounts = null;
        this.heatmapSelectedCount = 0;
        this.heatmapFreeMembers = Collections.emptyList();
        repaint();
    }

    /**
     * Returns whether an availability heatmap is currently displayed.
     *
     * @return true if a heatmap is active
     */
    public boolean hasAvailabilityHeatmap() {
        return heatmapCounts != null;
    }

    /**
     * Returns the blocks being drawn.
     *
     * @return a read-only list, in drawing order
     */
    public List<LaidOutBlock> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    /**
     * Adds someone to tell when an event is clicked.
     *
     * @param listener who to tell
     */
    public void addEventSelectionListener(EventSelectionListener listener) {
        listeners.add(listener);
    }

    private void layOutBlocks() {
        blocks = OverlapLanes.layOut(week.blocksFor(items));
        repaint();
    }

    /**
     * Describes the event under a point, so a block clipped by a narrow lane can still be read in full.
     *
     * @param x the x position
     * @param y the y position
     * @return the event's name and time, or null if no event is there
     */
    String tooltipAt(int x, int y) {
        final Optional<String> eventTip = geometry().blockAt(x, y, blocks)
                .map(laidOut -> laidOut.getBlock().getName() + " (" + laidOut.getBlock().getTimeLabel() + ")");
        if (eventTip.isPresent()) {
            return eventTip.get();
        }
        return heatmapTooltipAt(x, y);
    }

    private String heatmapTooltipAt(int x, int y) {
        if (heatmapCounts == null || heatmapSelectedCount <= 0) {
            return null;
        }
        final GridGeometry geometry = geometry();
        if (x < geometry.getGutterWidth() || y < geometry.getHeaderHeight()) {
            return null;
        }
        final int day = (x - geometry.getGutterWidth()) / Math.max(1, geometry.getColumnWidth());
        final int slot = (y - geometry.getHeaderHeight()) * 2 / HOUR_HEIGHT;
        if (day < 0 || day >= WeekWindow.DAYS || slot < 0 || slot >= SLOTS_PER_DAY) {
            return null;
        }
        final int index = day * SLOTS_PER_DAY + slot;
        final int count = heatmapCounts[index];
        if (count <= 0) {
            return null;
        }
        final String base = "Free: " + count + "/" + heatmapSelectedCount;
        if (index < heatmapFreeMembers.size() && !heatmapFreeMembers.get(index).isEmpty()) {
            return base + " (" + String.join(", ", heatmapFreeMembers.get(index)) + ")";
        }
        return base;
    }

    /**
     * Handles the pointer being over a point: remembers the event there, if any, and shows its details
     * next to the pointer. The details are painted by this panel instead of by a Swing tooltip, so they
     * look and behave the same on every platform.
     *
     * @param x the x position
     * @param y the y position
     */
    void hoverAt(int x, int y) {
        hoverText = tooltipAt(x, y);
        hoverPoint = new Point(x, y);
        setCursor(hoverText == null ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        repaint();
    }

    /**
     * Returns the details currently shown for the event under the pointer.
     *
     * @return the text, or null if the pointer is not over an event
     */
    String getHoverText() {
        return hoverText;
    }

    private void drawHoverBox(Graphics2D g) {
        final FontMetrics metrics = g.getFontMetrics();
        final int boxWidth = metrics.stringWidth(hoverText) + 2 * TEXT_PADDING;
        final int boxHeight = metrics.getHeight() + 2 * TEXT_PADDING;
        final int x = Math.max(0, Math.min(hoverPoint.x + HOVER_OFFSET, getWidth() - boxWidth));
        final int y = Math.max(0, Math.min(hoverPoint.y + HOVER_OFFSET, getHeight() - boxHeight));
        g.setColor(HOVER_BACKGROUND);
        g.fillRect(x, y, boxWidth, boxHeight);
        g.setColor(TEXT_COLOR);
        g.drawRect(x, y, boxWidth, boxHeight);
        g.drawString(hoverText, x + TEXT_PADDING, y + TEXT_PADDING + metrics.getAscent());
    }

    /**
     * Handles a click at a point: if it is over an event, tells the listeners.
     *
     * @param x the x position
     * @param y the y position
     */
    void clickAt(int x, int y) {
        final Optional<LaidOutBlock> clicked = geometry().blockAt(x, y, blocks);
        if (clicked.isPresent()) {
            final int eventId = clicked.get().getBlock().getEventId();
            for (EventSelectionListener listener : new ArrayList<>(listeners)) {
                listener.eventSelected(eventId);
            }
        }
    }

    private GridGeometry geometry() {
        return new GridGeometry(getWidth(), GUTTER_WIDTH, HEADER_HEIGHT, HOUR_HEIGHT);
    }

    /**
     * Returns the height of one hour, so a screen can scroll to a time of day.
     *
     * @return the height in pixels
     */
    public static int getHourHeight() {
        return HOUR_HEIGHT;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(PREFERRED_WIDTH, new GridGeometry(PREFERRED_WIDTH, GUTTER_WIDTH, HEADER_HEIGHT,
                HOUR_HEIGHT).totalHeight());
    }

    /**
     * {@inheritDoc}
     *
     * <p>The week is as wide as the window allows rather than a fixed width. A day is a
     * column, and seven columns are always all of the week: there is nothing to the side
     * to scroll to, so scrolling sideways would only ever hide part of the week.</p>
     */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return HOUR_HEIGHT / 2;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        final GridGeometry geometry = geometry();
        drawDayColumns(g, geometry);
        drawHeatmap(g, geometry);
        drawHourLines(g, geometry);
        for (LaidOutBlock block : blocks) {
            drawBlock(g, geometry.boundsOf(block), block.getBlock());
        }
        if (blocks.isEmpty() && heatmapCounts == null) {
            drawCentered(g, geometry, CalendarViewModel.NO_EVENTS_THIS_WEEK_LABEL);
        }
        drawDayHeadings(g, geometry);
        if (hoverText != null) {
            drawHoverBox(g);
        }
        g.dispose();
    }

    /**
     * Draws which day each column is, in a band that stays put while the day scrolls.
     *
     * <p>A grid of a whole day does not fit on screen, so the hours are scrolled through.
     * Headings drawn once at the top would scroll away with them, leaving seven columns
     * that no longer say which day they are. The band is drawn last, over everything
     * else, at the top of whatever part of the grid is on show.</p>
     *
     * @param g        what to draw on
     * @param geometry where the columns and the band are
     */
    private void drawDayHeadings(Graphics2D g, GridGeometry geometry) {
        final int top = getVisibleRect().y;
        final int height = geometry.getHeaderHeight();
        final FontMetrics metrics = g.getFontMetrics();

        g.setColor(getBackground());
        g.fillRect(0, top, getWidth(), height);

        for (int day = 0; day < WeekWindow.DAYS; day++) {
            final int x = geometry.columnX(day);
            if (week.dayAt(day).equals(today)) {
                g.setColor(TODAY_TINT);
                g.fillRect(x, top, geometry.getColumnWidth(), height);
            }
            g.setColor(GRID_LINE);
            g.drawLine(x, top, x, top + height);

            g.setColor(TEXT_COLOR);
            final String heading = DAY_HEADING.format(week.dayAt(day));
            g.drawString(heading, x + (geometry.getColumnWidth() - metrics.stringWidth(heading)) / 2,
                    top + height / 2 + metrics.getAscent() / 2);
        }

        g.setColor(GRID_LINE);
        final int right = geometry.columnX(WeekWindow.DAYS);
        g.drawLine(right, top, right, top + height);
        g.drawLine(0, top + height, getWidth(), top + height);
    }

    private void drawDayColumns(Graphics2D g, GridGeometry geometry) {
        for (int day = 0; day < WeekWindow.DAYS; day++) {
            final int x = geometry.columnX(day);
            if (week.dayAt(day).equals(today)) {
                g.setColor(TODAY_TINT);
                g.fillRect(x, 0, geometry.getColumnWidth(), geometry.totalHeight());
            }
            g.setColor(GRID_LINE);
            g.drawLine(x, 0, x, geometry.totalHeight());
        }
        g.setColor(GRID_LINE);
        final int right = geometry.columnX(WeekWindow.DAYS);
        g.drawLine(right, 0, right, geometry.totalHeight());
    }

    private void drawHeatmap(Graphics2D g, GridGeometry geometry) {
        if (heatmapCounts == null || heatmapSelectedCount <= 0) {
            return;
        }
        final int cellHeight = HOUR_HEIGHT / 2;
        final int cellWidth = geometry.getColumnWidth();
        for (int day = 0; day < WeekWindow.DAYS; day++) {
            final int x = geometry.columnX(day);
            for (int slot = 0; slot < SLOTS_PER_DAY; slot++) {
                final int count = heatmapCounts[day * SLOTS_PER_DAY + slot];
                if (count > 0) {
                    final int y = geometry.yOf(slot * SLOT_MINUTES);
                    g.setColor(heatmapColor(count, heatmapSelectedCount));
                    g.fillRect(x + 1, y, Math.max(0, cellWidth - 1), cellHeight);
                }
            }
        }
    }

    private static Color heatmapColor(int count, int total) {
        final double ratio = Math.min(1.0, (double) count / Math.max(1, total));
        final int idx = Math.min(HEATMAP_COLORS.length - 1,
                (int) Math.floor(ratio * HEATMAP_COLORS.length));
        return HEATMAP_COLORS[idx];
    }

    private void drawHourLines(Graphics2D g, GridGeometry geometry) {
        final FontMetrics metrics = g.getFontMetrics();
        final int right = geometry.columnX(WeekWindow.DAYS);
        for (int hour = 0; hour <= HOURS; hour++) {
            final int y = geometry.yOf(hour * 60);
            g.setColor(GRID_LINE);
            g.drawLine(geometry.getGutterWidth(), y, right, y);
            if (hour < HOURS) {
                g.setColor(TEXT_COLOR);
                g.drawString(String.format("%02d:00", hour), TEXT_PADDING, y + metrics.getAscent());
            }
        }
    }

    private static void drawBlock(Graphics2D g, Rectangle bounds, DayBlock block) {
        g.setColor(BLOCK_COLORS[Math.floorMod(block.getEventId(), BLOCK_COLORS.length)]);
        g.fill(bounds);
        g.setColor(TEXT_COLOR);
        g.setStroke(new BasicStroke(1f));
        g.draw(bounds);

        final FontMetrics metrics = g.getFontMetrics();
        final Graphics2D clipped = (Graphics2D) g.create();
        clipped.clipRect(bounds.x + 1, bounds.y + 1, bounds.width - 2, bounds.height - 2);
        int baseline = bounds.y + metrics.getAscent() + 1;
        clipped.drawString(block.getName(), bounds.x + TEXT_PADDING, baseline);
        baseline += metrics.getHeight();
        clipped.drawString(block.getTimeLabel(), bounds.x + TEXT_PADDING, baseline);
        clipped.dispose();
    }

    private static void drawCentered(Graphics2D g, GridGeometry geometry, String message) {
        final FontMetrics metrics = g.getFontMetrics();
        final int width = geometry.columnX(WeekWindow.DAYS) - geometry.getGutterWidth();
        g.setColor(Color.GRAY);
        g.drawString(message, geometry.getGutterWidth() + (width - metrics.stringWidth(message)) / 2,
                geometry.yOf(8 * 60));
    }
}
