package view.components;

import java.awt.Component;
import java.awt.Dimension;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;

/**
 * The small pieces a form is assembled from: its wording and its spacing.
 *
 * <p>These exist so that a screen reads as the form it is. Without them each heading
 * would carry three lines setting its font, its colour and how it lines up, and the
 * shape of the screen would be buried in them.</p>
 */
public final class Form {

    private Form() {
    }

    /**
     * Creates the screen's heading.
     *
     * @param text what it says
     * @return the heading
     */
    public static JLabel title(String text) {
        return text(text, UiTheme.TITLE, UiTheme.TEXT);
    }

    /**
     * Creates the sentence under the heading.
     *
     * @param text what it says
     * @return the sentence
     */
    public static JLabel subtitle(String text) {
        return text(text, UiTheme.SUBTITLE, UiTheme.TEXT_MUTED);
    }

    /**
     * Creates the name of a field, to go above it.
     *
     * @param text what it says
     * @return the label
     */
    public static JLabel fieldLabel(String text) {
        return text(text, UiTheme.LABEL, UiTheme.TEXT);
    }

    /**
     * Creates the line that reports what the user has to fix.
     *
     * <p>It starts with a space rather than nothing so that it already takes up a
     * line's height. A line that appeared only once there was something to say would
     * push the whole form down the moment the user made a mistake.</p>
     *
     * @return the error line, saying nothing
     */
    public static JLabel errorLine() {
        return text(" ", UiTheme.SMALL, UiTheme.ERROR);
    }

    /**
     * Creates vertical space.
     *
     * @param height how much, in pixels
     * @return the space
     */
    public static Component gap(int height) {
        return Box.createRigidArea(new Dimension(0, height));
    }

    /**
     * Lines a component up with the left edge of the form.
     *
     * <p>A stack of components in Swing is centred unless each one says otherwise, so
     * every piece of a form has to be told this.</p>
     *
     * @param component the component to line up
     * @param <T>       its type
     * @return the same component
     */
    public static <T extends JComponent> T alignLeft(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    /**
     * Creates a piece of text in the given font and colour.
     *
     * @param content what it says
     * @param font    the font to draw it in
     * @param colour  the colour to draw it in
     * @return the text
     */
    private static JLabel text(String content, java.awt.Font font, java.awt.Color colour) {
        final JLabel label = new JLabel(content);
        label.setFont(font);
        label.setForeground(colour);
        return alignLeft(label);
    }
}
