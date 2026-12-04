package view.components;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

/**
 * The white panel a form sits on.
 *
 * <p>The design it is taken from is a phone screen, where the form fills the width of
 * the device. On a window that can be any size, letting a form stretch across a wide
 * monitor would leave fields a foot long, so the form keeps a readable width and the
 * card is what holds it there.</p>
 *
 * <p>Its children are stacked from the top, so a screen adds them in the order they
 * are read.</p>
 */
public class Card extends JPanel {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an empty card.
     */
    public Card() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(
                UiTheme.CARD_PADDING, UiTheme.CARD_PADDING,
                UiTheme.CARD_PADDING, UiTheme.CARD_PADDING));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(UiTheme.CARD_WIDTH, super.getPreferredSize().height);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(UiTheme.CARD_WIDTH, super.getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiTheme.SURFACE);
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                UiTheme.CARD_RADIUS, UiTheme.CARD_RADIUS));
        g.dispose();

        super.paintComponent(graphics);
    }
}
