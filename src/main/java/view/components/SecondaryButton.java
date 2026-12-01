package view.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * An outlined button, for the things a screen offers besides its main action.
 *
 * <p>Moving between weeks and leaving the program are not what the calendar screen is
 * for, so they are drawn quietly. Only the one button that performs a screen's purpose
 * is filled, which is what makes it findable.</p>
 */
public class SecondaryButton extends JButton {

    private static final long serialVersionUID = 1L;

    private static final float BORDER_WIDTH = 1.4f;
    private static final int HEIGHT = 34;
    private static final int SIDE_PADDING = 16;

    /**
     * Creates the button.
     *
     * @param text what it says
     */
    public SecondaryButton(String text) {
        super(text);

        setFont(UiTheme.SMALL_BOLD);
        setForeground(UiTheme.TEXT);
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

        final float inset = BORDER_WIDTH / 2;
        final RoundRectangle2D.Float shape = new RoundRectangle2D.Float(
                inset, inset, getWidth() - BORDER_WIDTH, getHeight() - BORDER_WIDTH,
                getHeight(), getHeight());

        g.setColor(fillColour());
        g.fill(shape);
        g.setColor(getModel().isRollover() ? UiTheme.BORDER_FOCUSED : UiTheme.BORDER);
        g.setStroke(new java.awt.BasicStroke(BORDER_WIDTH));
        g.draw(shape);
        g.dispose();

        super.paintComponent(graphics);
    }

    /**
     * Returns the colour to fill with, which says whether the button is being pressed.
     *
     * @return the fill colour for the button's current state
     */
    private Color fillColour() {
        return getModel().isPressed() ? UiTheme.BACKGROUND : UiTheme.SURFACE;
    }
}
