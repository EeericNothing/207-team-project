package view.components;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

/**
 * The filled button that performs a screen's one action.
 *
 * <p>There is at most one of these on a screen. Everything else a screen offers is a
 * link, so that what the form is <em>for</em> is never in competition with a way of
 * leaving it.</p>
 */
public class PrimaryButton extends JButton {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the button.
     *
     * @param text what it says
     */
    public PrimaryButton(String text) {
        super(text);

        setFont(UiTheme.BUTTON);
        setForeground(UiTheme.ON_ACCENT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(super.getPreferredSize().width, UiTheme.FIELD_HEIGHT);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, UiTheme.FIELD_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(fillColour());
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                UiTheme.FIELD_RADIUS, UiTheme.FIELD_RADIUS));
        g.dispose();

        super.paintComponent(graphics);
    }

    /**
     * Returns the colour to fill with, which says whether the button is being pressed.
     *
     * @return the fill colour for the button's current state
     */
    private java.awt.Color fillColour() {
        java.awt.Color colour = UiTheme.ACCENT;
        if (getModel().isPressed()) {
            colour = UiTheme.ACCENT_PRESSED;
        }
        else if (getModel().isRollover()) {
            colour = UiTheme.ACCENT_HOVER;
        }
        return colour;
    }
}
