package mods;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import java.awt.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.UIResource;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.text.JTextComponent;

/**
 * The one look of the whole game: palette, fonts and controls. Brasfoot colors each screen on its own, for dozens of different
 * backgrounds. PatchTransfers sends those calls here, where every color becomes the tone of the theme with the same meaning.
 */
public final class Theme {
    /** A color of the theme. It goes through the calls below untouched. */
    private static final class Tone extends Color { Tone(int rgb) { super(rgb); } }
    /** A color that is information (a club, a position, a league zone) and therefore is never replaced. */
    private static final class Data extends Color { Data(int rgb) { super(rgb); } }

    // Surfaces, from the window up.
    public static final Color BG = new Tone(0x14191b), SURFACE = new Tone(0x1e2527), STRIPE = new Tone(0x222a2c);
    public static final Color RAISED = new Tone(0x2a3335), RAISED_HOVER = new Tone(0x354042), FIELD = new Tone(0x171d1f);
    public static final Color LINE = new Tone(0x333e40), EDGE = new Tone(0x5d6f6a), SELECTED = new Tone(0x3a4b36);
    // Text and meaning. Each one is readable over every surface above.
    public static final Color TEXT = new Tone(0xeef3ef), MUTED = new Tone(0xa9b6b0), FAINT = new Tone(0x7f8d87);
    public static final Color ACCENT = new Tone(0xafe35b), ACCENT_HOVER = new Tone(0xc1ee78), ACCENT_PRESSED = new Tone(0x97c948), ON_ACCENT = new Tone(0x14191b);
    public static final Color WARNING = new Tone(0xf4c475), DANGER = new Tone(0xff9f98), INFO = new Tone(0x8ec9f5);
    public static final Color DANGER_DEEP = new Tone(0x6b3231), DANGER_HOVER = new Tone(0x854140);

    /** Every text uses one of these sizes. */
    public static final int CAPTION = 12, BODY = 13, CONTROL = 14, HEADING = 16, SECTION = 20, TITLE = 24, NUMBER = 28;
    private static final Map<Integer, Font> FONTS = new ConcurrentHashMap<>();
    private static final Map<Integer, Color> TEXTS = new ConcurrentHashMap<>(), SURFACES = new ConcurrentHashMap<>();
    private static boolean installed;

    private Theme() {}

    /** Called before the first window exists. Brasfoot's own attempts to change the controls are discarded afterwards. */
    public static void install() {
        if (installed) return;
        installed = true;
        // The native library is only for window borders, which this game does not have.
        System.setProperty("flatlaf.useNativeLibrary", "false");
        System.setProperty("flatlaf.useWindowDecorations", "false");
        Map<String, String> tones = new HashMap<>();
        Object[] all = { "bg", BG, "surface", SURFACE, "raised", RAISED, "raisedHover", RAISED_HOVER, "field", FIELD, "line", LINE, "edge", EDGE,
            "selected", SELECTED, "text", TEXT, "muted", MUTED, "faint", FAINT, "accent", ACCENT, "accentHover", ACCENT_HOVER, "accentPressed", ACCENT_PRESSED,
            "onAccent", ON_ACCENT, "danger", DANGER, "dangerDeep", DANGER_DEEP, "dangerHover", DANGER_HOVER };
        for (int i = 0; i < all.length; i += 2) tones.put("@" + all[i], String.format("#%06x", ((Color) all[i + 1]).getRGB() & 0xffffff));
        FlatLaf.setGlobalExtraDefaults(tones);
        FlatLaf.registerCustomDefaultsSource("mods", Theme.class.getClassLoader());
        FlatLaf.setPreferredFontFamily("Segoe UI");
        FlatLaf.setPreferredSemiboldFontFamily("Segoe UI Semibold");
        FlatDarkLaf.setup();
        RepaintManager.setCurrentManager(new Painter());
        Font text = font(CONTROL, false);
        for (String key : new String[] { "defaultFont", "Button.font", "ComboBox.font", "TextField.font", "Label.font", "CheckBox.font", "RadioButton.font", "List.font", "MenuItem.font", "Spinner.font", "TabbedPane.font", "TextArea.font" })
            UIManager.put(key, new javax.swing.plaf.FontUIResource(text));
        for (String key : new String[] { "Table.font", "Tree.font", "ToolTip.font", "ProgressBar.font" }) UIManager.put(key, new javax.swing.plaf.FontUIResource(font(BODY, false)));
        UIManager.put("TableHeader.font", new javax.swing.plaf.FontUIResource(font(CAPTION, true)));
        ToolTipManager.sharedInstance().setInitialDelay(350);
        ToolTipManager.sharedInstance().setDismissDelay(15000);
        // Menus and lists live inside the window, like everything else.
        JPopupMenu.setDefaultLightWeightPopupEnabled(true);
    }

    public static Font font(int size, boolean strong) {
        return FONTS.computeIfAbsent(strong ? -size : size, k -> new Font(strong ? "Segoe UI Semibold" : "Segoe UI", Font.PLAIN, size));
    }

    // ------------------------------------------------------------------ colors

    /** Keeps a color that is information: the theme will not touch it. */
    public static Color data(Color color) { return color == null || color instanceof Data || color instanceof Tone ? color : new Data(color.getRGB()); }
    static boolean isData(Color color) { return color instanceof Data; }
    static boolean isTone(Color color) { return color instanceof Tone; }

    /** The tone of the theme that says what Brasfoot meant with a text color. */
    public static Color text(Color color) {
        if (color == null || color instanceof Tone || color instanceof Data || color instanceof UIResource) return color;
        return TEXTS.computeIfAbsent(color.getRGB(), rgb -> {
            float[] h = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
            // Black, white and the very dark shades were plain text over some light or dark background.
            if (h[1] < .2f || h[2] < .25f) return h[1] < .2f && h[2] > .35f && h[2] < .78f ? MUTED : TEXT;
            float hue = h[0] * 360;
            // Its dark blue was the normal text of many lists.
            return hue < 18 || hue >= 335 ? DANGER : hue < 70 ? WARNING : hue < 165 ? ACCENT : h[2] < .6f ? TEXT : INFO;
        });
    }

    /** Backgrounds only tell whether something is highlighted; everything else is a surface. */
    static Color surface(Color color) {
        if (color == null || color instanceof Tone || color instanceof Data || color instanceof UIResource) return color;
        return SURFACES.computeIfAbsent(color.getRGB(), rgb -> {
            float[] h = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
            return h[1] > .45f && h[2] > .8f && h[0] * 360 > 40 && h[0] * 360 < 75 ? SELECTED : SURFACE;
        });
    }

    /** The same color, seen through: 255 is solid. */
    public static Color tint(Color c, int alpha) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha); }
    public static double contrast(Color a, Color b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }
    private static double luminance(Color c) { return .2126 * linear(c.getRed()) + .7152 * linear(c.getGreen()) + .0722 * linear(c.getBlue()); }
    private static double linear(int channel) { double v = channel / 255d; return v <= .03928 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4); }

    /** The club's own text color when it can be read over the club's background; otherwise the closest of light or dark. */
    public static Color over(Color background, Color wanted) {
        if (wanted != null && contrast(background, wanted) >= 4.5) return data(wanted);
        return contrast(background, TEXT) >= contrast(background, ON_ACCENT) ? TEXT : ON_ACCENT;
    }

    // ------------------------------------------------------------------ Brasfoot's styling calls (see PatchTransfers)

    public static void setForeground(Component c, Color color) {
        Color mine = text(color);
        if (!isData(mine) && c instanceof AbstractButton) return;
        c.setForeground(mine); legible(c);
    }
    public static void setBackground(Component c, Color color) {
        Color mine = surface(color);
        // The look gives these a background, which also says whether they are enabled, focused or under the mouse.
        if (!isData(mine) && (c instanceof AbstractButton || c instanceof JTextComponent || c instanceof JComboBox || c instanceof JSpinner || c instanceof JTable || c instanceof JTableHeader
            || c instanceof JScrollPane || c instanceof JProgressBar || c instanceof JList || c instanceof JTree || c instanceof JToolBar)) return;
        c.setBackground(mine); legible(c);
    }
    /** Club colors, position colors and color samples reach the screen as they are. */
    public static void setDataForeground(Component c, Color color) { c.setForeground(data(color)); legible(c); }
    public static void setDataBackground(Component c, Color color) { c.setBackground(data(color)); legible(c); }
    private static void legible(Component c) {
        // Renderers are painted by Tables, which knows the color of each row.
        if (!(c instanceof JLabel) || c instanceof TableCellRenderer || !c.isBackgroundSet() || !c.isForegroundSet()) return;
        Color back = c.getBackground(), front = c.getForeground();
        if (isData(back) && front != null && contrast(back, front) < 4.5) c.setForeground(over(back, null));
    }

    /** Same role, one family: bold becomes semibold and the sizes snap to the scale above. */
    public static void setFont(Component c, Font font) { c.setFont(font(font)); }
    static Font font(Font font) {
        if (font == null || font instanceof UIResource || font.getFamily().startsWith("Segoe UI")) return font;
        int size = font.getSize();
        return font(size <= 11 ? CAPTION : size <= 13 ? BODY : size == 14 ? CONTROL : size <= 17 ? HEADING : size <= 22 ? SECTION : size <= 26 ? TITLE : NUMBER, font.isBold());
    }

    /** Lines around native components belong to the old look; spacing is kept. */
    public static void setBorder(JComponent c, Border border) {
        if (border == null || border instanceof EmptyBorder || border instanceof UIResource || border.getClass().getName().startsWith("mods.")) { c.setBorder(border); return; }
        if (border instanceof TitledBorder) { TitledBorder t = (TitledBorder) border; t.setTitleColor(MUTED); t.setTitleFont(font(CAPTION, true)); t.setBorder(new LineBorder(LINE)); c.setBorder(t); return; }
        c.setBorder(c instanceof TableCellRenderer || c instanceof ListCellRenderer ? null : BorderFactory.createEmptyBorder(1, 1, 1, 1));
    }

    public static void setIcon(Component c, Icon icon) {
        Icon mine = Icons.replace(icon);
        if (c instanceof JLabel) ((JLabel) c).setIcon(mine); else if (c instanceof AbstractButton) ((AbstractButton) c).setIcon(mine);
    }

    /** The table look decides these. */
    public static void setRowHeight(JTable table, int height) { Tables.rowHeight(table, height); }
    public static void ignoreColor(Component c, Color color) { /* The theme already has one. */ }
    public static void ignoreFlag(Component c, boolean flag) { /* The theme already has one. */ }
    public static void ignoreLookAndFeel(String name) { /* Brasfoot would switch every control back to the old look. */ }
    public static Object ignoreDefault(Object key, Object value) { return null; }

    public static void ignoreIcon(Component c, Icon icon) { /* The icon in use changes its own color. */ }
    public static void ignoreSpacing(Component c, Dimension spacing) { /* The rows of the theme have no gaps. */ }
}
