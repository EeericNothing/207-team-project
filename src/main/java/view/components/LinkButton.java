package view.components;

import java.awt.Cursor;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * A button that looks like a piece of text.
 *
 * <p>It is a button rather than a label with a mouse listener so that it can still be
 * reached with the keyboard and announced as something that can be pressed. Only its
 * appearance is given up, not what it is.</p>
 */
public class LinkButton extends JButton {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the link.
     *
     * @param text what it says
     */
    public LinkButton(String text) {
        super(text);

        setFont(UiTheme.SMALL_BOLD);
        setForeground(UiTheme.TEXT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setMargin(null);
        setBorder(BorderFactory.createEmptyBorder());
    }
}
