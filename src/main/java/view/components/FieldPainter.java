package view.components;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.text.JTextComponent;

/**
 * The drawing a rounded text field needs, in one place.
 *
 * <p>A password field is a text field in Swing's own hierarchy, so the two cannot share
 * a parent of ours. Rather than write the same painting twice and let the two drift
 * apart, both call in here.</p>
 */
final class FieldPainter {

    /** The side of the square an icon is drawn in. */
    static final int ICON_SIZE = 18;

    /** How far the icon sits from the left edge. */
    static final int ICON_LEFT = 18;

    /** The gap between the icon and the text. */
    static final int ICON_GAP = 12;

    /** How far the text stays from the right edge when nothing else is there. */
    static final int TEXT_RIGHT = 18;

    private static final float BORDER_WIDTH = 1.4f;

    private FieldPainter() {
    }

    /**
     * Fills the field's rounded shape, outlines it, and draws its icon.
     *
     * @param field    the field being painted
     * @param graphics what to paint on
     * @param icon     the icon to draw inside it, or null for none
     */
    static void paintBackground(JTextComponent field, Graphics2D graphics, FieldIcon icon) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        final float inset = BORDER_WIDTH / 2;
        final RoundRectangle2D.Float shape = new RoundRectangle2D.Float(
                inset, inset,
                field.getWidth() - BORDER_WIDTH, field.getHeight() - BORDER_WIDTH,
                UiTheme.FIELD_RADIUS, UiTheme.FIELD_RADIUS);

        g.setColor(UiTheme.FIELD);
        g.fill(shape);

        g.setColor(field.isFocusOwner() ? UiTheme.BORDER_FOCUSED : UiTheme.BORDER);
        g.setStroke(new java.awt.BasicStroke(BORDER_WIDTH));
        g.draw(shape);
        g.dispose();

        if (icon != null) {
            icon.paint(graphics, ICON_LEFT, (field.getHeight() - ICON_SIZE) / 2, ICON_SIZE,
                    field.isFocusOwner() ? UiTheme.TEXT : UiTheme.TEXT_MUTED);
        }
    }

    /**
     * Draws the suggestion shown while the field is empty.
     *
     * <p>It is drawn after the field's own text so that it sits above the background,
     * and only while the field is empty, so it never hides what was typed.</p>
     *
     * @param field       the field being painted
     * @param graphics    what to paint on
     * @param placeholder the words to show, or null for none
     */
    static void paintPlaceholder(JTextComponent field, Graphics2D graphics, String placeholder) {
        if (placeholder != null && field.getDocument().getLength() == 0) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(UiTheme.PLACEHOLDER);
            g.setFont(field.getFont());

            final int baseline = (field.getHeight() - g.getFontMetrics().getHeight()) / 2
                    + g.getFontMetrics().getAscent();
            g.drawString(placeholder, field.getInsets().left, baseline);
            g.dispose();
        }
    }
}
