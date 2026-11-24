package view.components;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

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

    /** How wide the inside of a card is, which is as wide as a message may be drawn. */
    private static final int INNER_WIDTH = UiTheme.CARD_WIDTH - 2 * UiTheme.CARD_PADDING;

    /** How much room a wrapped line leaves at its right edge, to survive rounding. */
    private static final int WRAP_SLACK = 8;

    /** How many lines of a message the form keeps room for. */
    private static final int ERROR_LINES = 2;

    /**
     * Creates the line that reports what the user has to fix.
     *
     * <p>Its height is fixed at two lines whether or not there is anything to say.
     * Room that appeared only when something went wrong would push the whole form
     * down at the worst moment, and the messages are sentences, not words: the longest
     * of them does not fit on one line inside a card.</p>
     *
     * @return the error line, saying nothing
     */
    public static JTextArea errorLine() {
        final JTextArea line = new JTextArea(" ");
        line.setFont(UiTheme.SMALL);
        line.setForeground(UiTheme.ERROR);

        // It is a text area only because a text area knows how to break a sentence
        // across lines. Everything that makes it an editor is turned off.
        line.setEditable(false);
        line.setFocusable(false);
        line.setOpaque(false);
        line.setLineWrap(true);
        line.setWrapStyleWord(true);

        // A word is broken onto the next line only once it no longer fits, and the
        // measurement that decides that is not quite the measurement used to draw it.
        // Without this margin the last word of a line is drawn a few pixels past the
        // edge and loses its final letter.
        line.setMargin(new Insets(0, 0, 0, WRAP_SLACK));

        final Dimension size = new Dimension(
                INNER_WIDTH, line.getFontMetrics(UiTheme.SMALL).getHeight() * ERROR_LINES);
        line.setMinimumSize(size);
        line.setPreferredSize(size);
        line.setMaximumSize(size);
        return alignLeft(line);
    }

    /**
     * Puts a message on an error line, or clears it.
     *
     * <p>The message is given to the label as HTML so that a sentence too long for the
     * card is broken across lines rather than cut off at the edge.</p>
     *
     * @param line    the line created by {@link #errorLine()}
     * @param message what to say, or null for nothing
     */
    public static void showError(JTextArea line, String message) {
        line.setText(message == null ? " " : message);
    }

    /**
     * Creates the line at the foot of a form that offers the other screen.
     *
     * <p>It is the one part of a form that is centred, which is what marks it as not
     * being part of the form above it.</p>
     *
     * @param prompt what to say before the link
     * @param link   the link itself
     * @return the line
     */
    public static JComponent footer(String prompt, JComponent link) {
        final JLabel prompted = text(prompt, UiTheme.SMALL, UiTheme.TEXT_MUTED);

        final JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        row.setOpaque(false);
        row.add(prompted);
        row.add(link);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return alignLeft(row);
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
