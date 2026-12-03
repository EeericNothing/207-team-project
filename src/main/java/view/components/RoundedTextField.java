package view.components;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;

import javax.swing.BorderFactory;
import javax.swing.JTextField;

/**
 * A text field drawn as a lozenge, with an icon inside it and a suggestion in place of
 * a separate label.
 *
 * <p>Swing draws a text field as a sunken rectangle, which is why the screens looked
 * like a program from another decade. The field is told not to paint itself and the
 * shape is drawn here instead; nothing about what a text field <em>does</em> changes,
 * so the forms keep working exactly as they did.</p>
 */
public class RoundedTextField extends JTextField {

    private static final long serialVersionUID = 1L;

    private final transient FieldIcon icon;
    private final String placeholder;

    /**
     * Creates the field.
     *
     * @param icon        the drawing to show inside it, or null for none
     * @param placeholder what to suggest while it is empty, or null for nothing
     */
    public RoundedTextField(FieldIcon icon, String placeholder) {
        this.icon = icon;
        this.placeholder = placeholder;

        setOpaque(false);
        setFont(UiTheme.INPUT);
        setForeground(UiTheme.TEXT);
        setCaretColor(UiTheme.TEXT);
        setBorder(BorderFactory.createEmptyBorder(
                0, textLeft(icon), 0, FieldPainter.TEXT_RIGHT));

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
    }

    /**
     * Returns where the text starts, which is past the icon when there is one.
     *
     * @param icon the icon the field was given, or null
     * @return the gap to leave on the left
     */
    static int textLeft(FieldIcon icon) {
        final int left;
        if (icon == null) {
            left = FieldPainter.ICON_LEFT;
        }
        else {
            left = FieldPainter.ICON_LEFT + FieldPainter.ICON_SIZE + FieldPainter.ICON_GAP;
        }
        return left;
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
    }
}
