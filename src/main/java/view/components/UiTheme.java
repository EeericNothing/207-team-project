package view.components;

import java.awt.Color;
import java.awt.Font;

/**
 * Every colour, font and measurement the screens are drawn with.
 *
 * <p>Nothing outside this class may name a colour or a size. That is what makes the
 * look changeable: deciding the program should be darker, or the corners less round,
 * is an edit here and nowhere else. A view that hard-codes a colour quietly takes that
 * away, so none of them do.</p>
 *
 * <p>The fonts are asked for by family name rather than shipped with the program. A
 * family that is missing is not an error: Java answers with the closest match it has,
 * so the screens still draw on a machine that has none of them.</p>
 */
public final class UiTheme {

    /**
     * The families to draw with, best first.
     *
     * <p>Inter is what the design was drawn in, Segoe UI is what Windows has, and the
     * rest cover the machines the team works on. Java walks past the ones that are
     * missing.</p>
     *
     * <p>This is declared before the fonts on purpose. Fields are initialised in the
     * order they are written, so a list declared after them would still be null when
     * the first font asked for it.</p>
     */
    private static final String[] FAMILIES = {"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Arial"};

    /** The page behind the card. */
    public static final Color BACKGROUND = new Color(0xF2F3F5);

    /** The card the form sits on. */
    public static final Color SURFACE = Color.WHITE;

    /** The inside of a text field. */
    public static final Color FIELD = Color.WHITE;

    /** The line around a text field at rest. */
    public static final Color BORDER = new Color(0xE3E5E9);

    /** The line around the text field being typed in. */
    public static final Color BORDER_FOCUSED = new Color(0x1C1C1E);

    /** Headings and anything the eye should land on first. */
    public static final Color TEXT = new Color(0x1C1C1E);

    /** Explanations, labels and anything secondary. */
    public static final Color TEXT_MUTED = new Color(0x8A8D93);

    /** Text in a field nobody has typed into yet. */
    public static final Color PLACEHOLDER = new Color(0xA8ABB2);

    /** The filled button that performs the screen's one action. */
    public static final Color ACCENT = new Color(0x1C1C1E);

    /** That button while the mouse is over it. */
    public static final Color ACCENT_HOVER = new Color(0x3A3A3C);

    /** That button while it is being pressed. */
    public static final Color ACCENT_PRESSED = new Color(0x000000);

    /** Text on the filled button. */
    public static final Color ON_ACCENT = Color.WHITE;

    /** Something the user has to fix. */
    public static final Color ERROR = new Color(0xD93025);

    /** The lines ruling a calendar grid. */
    public static final Color GRID_LINE = new Color(0xE3E5E9);

    /** The wash over the column for today. */
    public static final Color TODAY_TINT = new Color(0xFFF8E1);

    /** Selected free availability slot in the UC4 editor. */
    public static final Color AVAILABILITY_FREE = new Color(0xC8E6C9);

    /** Attended event marker tint in the UC4 editor. */
    public static final Color AVAILABILITY_EVENT = new Color(0xFFE0B2);

    /** Heatmap ramp from least to most available members in UC15. */
    public static final Color[] HEATMAP_COLOURS = {
        new Color(0xE8F5E9),
        new Color(0xC8E6C9),
        new Color(0xA5D6A7),
        new Color(0x81C784),
        new Color(0x66BB6A),
    };

    /** Success feedback text. */
    public static final Color SUCCESS = new Color(0x1E7E34);

    /**
     * The colours an event is drawn in, chosen by its identifier.
     *
     * <p>They are pale on purpose: the writing on an event has to stay readable, and a
     * week with a dozen events should not look like a paint chart.</p>
     */
    public static final Color[] EVENT_COLOURS = {
        new Color(0xBBDEFB),
        new Color(0xC8E6C9),
        new Color(0xFFE0B2),
        new Color(0xE1BEE7),
        new Color(0xB2EBF2),
    };

    /** The screen's heading. */
    public static final Font TITLE = font(Font.BOLD, 28);

    /** The heading of a screen that is a workspace rather than a form. */
    public static final Font HEADING = font(Font.BOLD, 20);

    /** The sentence under the heading. */
    public static final Font SUBTITLE = font(Font.PLAIN, 14);

    /** The name of a field, above it. */
    public static final Font LABEL = font(Font.BOLD, 13);

    /** What the user types, and what a field suggests. */
    public static final Font INPUT = font(Font.PLAIN, 15);

    /** The filled button. */
    public static final Font BUTTON = font(Font.BOLD, 15);

    /** The error line, and the footer that offers the other screen. */
    public static final Font SMALL = font(Font.PLAIN, 13);

    /** The clickable half of that footer. */
    public static final Font SMALL_BOLD = font(Font.BOLD, 13);

    /** How round a text field or button is: half its height makes a lozenge. */
    public static final int FIELD_RADIUS = 26;

    /** How round the card is. */
    public static final int CARD_RADIUS = 24;

    /** The height of a text field and of the filled button. */
    public static final int FIELD_HEIGHT = 52;

    /** How far the card's contents stay from its edge. */
    public static final int CARD_PADDING = 36;

    /** The width of the card, and so of the form inside it. */
    public static final int CARD_WIDTH = 420;

    /** The gap between a label and the field under it. */
    public static final int GAP_TIGHT = 8;

    /** The gap between one field and the next label. */
    public static final int GAP = 18;

    /** The gap before and after the part of the screen that stands alone. */
    public static final int GAP_WIDE = 28;

    private UiTheme() {
    }

    /**
     * Returns the first of the preferred families that this machine has.
     *
     * @param style Font.PLAIN or Font.BOLD
     * @param size  the size in points
     * @return a font in the best available family
     */
    private static Font font(int style, int size) {
        Font chosen = new Font(Font.SANS_SERIF, style, size);
        for (String family : FAMILIES) {
            final Font candidate = new Font(family, style, size);
            if (candidate.getFamily().equalsIgnoreCase(family)) {
                chosen = candidate;
                break;
            }
        }
        return chosen;
    }
}
