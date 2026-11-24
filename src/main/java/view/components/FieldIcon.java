package view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The small outline drawings that sit inside a text field.
 *
 * <p>They are drawn rather than loaded from image files, so there is nothing to ship
 * beside the program and nothing to go blurry: a drawing is made at whatever size it
 * is asked for.</p>
 *
 * <p>Each one draws inside a square of the size it is given, so a caller only has to
 * say where the square's top left corner is.</p>
 */
public enum FieldIcon {

    /** A head and shoulders, for a username. */
    USER {
        @Override
        void draw(Graphics2D g, float size) {
            final float head = size * 0.26f;
            g.draw(new Ellipse2D.Float(size / 2 - head / 2, size * 0.16f, head, head));
            g.draw(new Arc2D.Float(size * 0.18f, size * 0.52f, size * 0.64f, size * 0.62f,
                    0, 180, Arc2D.OPEN));
        }
    },

    /** An envelope, for an email address. */
    EMAIL {
        @Override
        void draw(Graphics2D g, float size) {
            final float left = size * 0.12f;
            final float top = size * 0.24f;
            final float width = size * 0.76f;
            final float height = size * 0.52f;
            g.draw(new RoundRectangle2D.Float(left, top, width, height, size * 0.14f, size * 0.14f));
            g.draw(new Line2D.Float(left + size * 0.04f, top + size * 0.06f,
                    left + width / 2, top + height * 0.6f));
            g.draw(new Line2D.Float(left + width - size * 0.04f, top + size * 0.06f,
                    left + width / 2, top + height * 0.6f));
        }
    },

    /** A padlock, for a password. */
    LOCK {
        @Override
        void draw(Graphics2D g, float size) {
            final float bodyWidth = size * 0.58f;
            final float bodyHeight = size * 0.44f;
            final float bodyLeft = size / 2 - bodyWidth / 2;
            final float bodyTop = size * 0.46f;
            g.draw(new RoundRectangle2D.Float(bodyLeft, bodyTop, bodyWidth, bodyHeight,
                    size * 0.16f, size * 0.16f));
            g.draw(new Arc2D.Float(size * 0.3f, size * 0.2f, size * 0.4f, size * 0.42f,
                    0, 180, Arc2D.OPEN));
        }
    },

    /** An open eye: the password is on show. */
    EYE {
        @Override
        void draw(Graphics2D g, float size) {
            g.draw(new Ellipse2D.Float(size * 0.08f, size * 0.3f, size * 0.84f, size * 0.4f));
            g.draw(new Ellipse2D.Float(size * 0.39f, size * 0.42f, size * 0.22f, size * 0.16f));
        }
    },

    /** An eye with a line through it: the password is hidden. */
    EYE_OFF {
        @Override
        void draw(Graphics2D g, float size) {
            EYE.draw(g, size);
            g.draw(new Line2D.Float(size * 0.16f, size * 0.78f, size * 0.84f, size * 0.22f));
        }
    };

    private static final float STROKE_WIDTH = 1.5f;

    /**
     * Draws this icon with its top left corner at the given point.
     *
     * @param graphics what to draw on
     * @param x        the left edge of the square to draw in
     * @param y        the top edge of the square to draw in
     * @param size     the length of that square's side
     * @param colour   the colour to draw in
     */
    public void paint(Graphics2D graphics, int x, int y, int size, Color colour) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(colour);
        g.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.translate(x, y);
        draw(g, size);
        g.dispose();
    }

    /**
     * Draws this icon inside a square of the given side, starting at the origin.
     *
     * @param g    what to draw on, already translated and set up
     * @param size the length of the square's side
     */
    abstract void draw(Graphics2D g, float size);
}
