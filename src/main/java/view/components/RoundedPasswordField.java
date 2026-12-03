package view.components;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JPasswordField;

/**
 * A password field drawn as a lozenge, with a padlock inside it and an eye on the right
 * that shows what was typed.
 *
 * <p>The eye is there because the sign-up form asks for the same password twice, and
 * someone who mistypes both has no way of seeing why they are being refused.</p>
 */
public class RoundedPasswordField extends JPasswordField {

    private static final long serialVersionUID = 1L;

    /** The side of the square the eye is drawn in. */
    private static final int EYE_SIZE = 20;

    /** How far the eye sits from the right edge. */
    private static final int EYE_RIGHT = 20;

    /** How far either side of the eye still counts as a click on it. */
    private static final int EYE_SLACK = 8;

    private final transient FieldIcon icon = FieldIcon.LOCK;
    private final String placeholder;
    private final char hiddenWith;

    private boolean showing;

    /**
     * Creates the field, with the password hidden.
     *
     * @param placeholder what to suggest while it is empty, or null for nothing
     */
    public RoundedPasswordField(String placeholder) {
        this.placeholder = placeholder;
        this.hiddenWith = getEchoChar();

        setOpaque(false);
        setFont(UiTheme.INPUT);
        setForeground(UiTheme.TEXT);
        setCaretColor(UiTheme.TEXT);
        setBorder(BorderFactory.createEmptyBorder(
                0, RoundedTextField.textLeft(icon), 0, EYE_RIGHT + EYE_SIZE + FieldPainter.ICON_GAP));

        addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent event) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (eyeArea().contains(event.getPoint())) {
                    toggleShowing();
                }
            }
        });

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                final boolean onEye = eyeArea().contains(event.getPoint());
                setCursor(Cursor.getPredefinedCursor(
                        onEye ? Cursor.HAND_CURSOR : Cursor.TEXT_CURSOR));
            }
        });
    }

    /**
     * Shows the password if it was hidden, and hides it if it was showing.
     */
    private void toggleShowing() {
        showing = !showing;
        setEchoChar(showing ? (char) 0 : hiddenWith);
        repaint();
    }

    /**
     * Returns where the eye is, which is also where a click counts as pressing it.
     *
     * @return the area the eye occupies
     */
    private Rectangle eyeArea() {
        return new Rectangle(
                getWidth() - EYE_RIGHT - EYE_SIZE - EYE_SLACK,
                (getHeight() - EYE_SIZE) / 2 - EYE_SLACK,
                EYE_SIZE + 2 * EYE_SLACK,
                EYE_SIZE + 2 * EYE_SLACK);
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
        FieldPainter.paintBackground(this, (Graphics2D) graphics, icon);
        super.paintComponent(graphics);
        FieldPainter.paintPlaceholder(this, (Graphics2D) graphics, placeholder);

        final FieldIcon eye = showing ? FieldIcon.EYE : FieldIcon.EYE_OFF;
        eye.paint((Graphics2D) graphics,
                getWidth() - EYE_RIGHT - EYE_SIZE, (getHeight() - EYE_SIZE) / 2,
                EYE_SIZE, UiTheme.TEXT_MUTED);
    }
}
