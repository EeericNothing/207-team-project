package view.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/**
 * One entry in a list of things to switch between, such as the calendars down the side.
 *
 * <p>The one being looked at is filled in; the rest are only text until the mouse is
 * over them. A list where every entry is drawn as a button makes the reader work out
 * which one they are on, and that is the one thing the list has to say.</p>
 */
public class NavButton extends JToggleButton {

    private static final long serialVersionUID = 1L;

    private static final int HEIGHT = 36;
    private static final int RADIUS = 10;
    private static final int SIDE_PADDING = 12;

    /**
     * Creates the entry.
     *
     * @param text     what it says
     * @param selected whether this is the entry being looked at
     */
    public NavButton(String text, boolean selected) {
        super(text, selected);

        setFont(UiTheme.SMALL_BOLD);
        setHorizontalAlignment(SwingConstants.LEADING);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(0, SIDE_PADDING, 0, SIDE_PADDING));

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(super.getPreferredSize().width, HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (isSelected() || getModel().isRollover()) {
            g.setColor(isSelected() ? UiTheme.ACCENT : UiTheme.SURFACE);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), RADIUS, RADIUS));
        }
        g.dispose();

        setForeground(textColour());
        super.paintComponent(graphics);
    }

    /**
     * Returns the colour the text takes, which is what says the entry is the current one.
     *
     * @return the text colour for this entry's state
     */
    private Color textColour() {
        return isSelected() ? UiTheme.ON_ACCENT : UiTheme.TEXT;
    }
}
