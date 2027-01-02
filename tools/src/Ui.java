package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.text.Normalizer;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.text.JTextComponent;

/**
 * The pieces every screen is made of. Brasfoot's own components keep their listeners and data: a screen takes them from the
 * native panel ({@link #field}), gives them a role (title, primary, input...) and puts them in a new layout (row, col, card...).
 */
public final class Ui {
    private Ui() {}

    // ------------------------------------------------------------------ layout

    public static JPanel panel(LayoutManager layout) { JPanel p = new JPanel(layout); p.setOpaque(false); return p; }
    /** Children side by side, centered vertically. An Integer among them is extra space; {@link #fill} pushes the rest to the end. */
    public static JPanel row(int gap, Object... parts) { return add(panel(new Flex(false, gap)), false, parts); }
    /** Children one below the other, as wide as the column. */
    public static JPanel col(int gap, Object... parts) { return add(panel(new Flex(true, gap)), true, parts); }
    private static JPanel add(JPanel p, boolean vertical, Object... parts) {
        for (Object part : parts) if (part instanceof Integer) p.add(vertical ? space(0, (Integer) part) : space((Integer) part, 0)); else if (part != null) p.add((Component) part);
        return p;
    }
    /** Equal columns; every line is as tall as its tallest child. */
    public static JPanel grid(int columns, int gapX, int gapY, Component... parts) { JPanel p = panel(new Cells(columns, gapX, gapY)); for (Component c : parts) if (c != null) p.add(c); return p; }
    /** A component that only pushes its neighbors apart. */
    public static JComponent fill() { return grow(space(0, 0)); }
    public static JComponent space(int width, int height) { JComponent c = new JComponent() {}; c.setPreferredSize(new Dimension(width, height)); c.setMinimumSize(new Dimension(0, 0)); return c; }
    public static <T extends JComponent> T grow(T c) { return grow(c, 1); }
    public static <T extends JComponent> T grow(T c, double weight) { c.putClientProperty(Flex.GROW, weight); return c; }
    public static <T extends JComponent> T width(T c, int width) { c.putClientProperty(Flex.WIDTH, width); return c; }
    public static <T extends JComponent> T height(T c, int height) { c.putClientProperty(Flex.HEIGHT, height); return c; }
    /** "fill", "start", "center" or "end", across the direction of the row or column. */
    public static <T extends JComponent> T align(T c, String where) { c.putClientProperty(Flex.ALIGN, where); return c; }
    public static <T extends JComponent> T pad(T c, int top, int left, int bottom, int right) { c.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right)); return c; }

    private static final class Cells implements LayoutManager {
        final int columns, gapX, gapY;
        Cells(int columns, int gapX, int gapY) { this.columns = columns; this.gapX = gapX; this.gapY = gapY; }
        private List<Component> shown(Container p) { List<Component> l = new ArrayList<>(); for (Component c : p.getComponents()) if (c.isVisible()) l.add(c); return l; }
        private int line(List<Component> all, int from, int width) { int h = 0; for (int i = from; i < Math.min(all.size(), from + columns); i++) h = Math.max(h, Flex.wanted(all.get(i), width).height); return h; }
        public Dimension preferredLayoutSize(Container p) {
            List<Component> all = shown(p); Insets in = p.getInsets(); int w = 0, h = 0;
            for (Component c : all) w = Math.max(w, Flex.wanted(c, 0).width);
            for (int i = 0; i < all.size(); i += columns) h += line(all, i, 0) + (i > 0 ? gapY : 0);
            return new Dimension(w * columns + gapX * (columns - 1) + in.left + in.right, h + in.top + in.bottom);
        }
        public Dimension minimumLayoutSize(Container p) { Dimension d = preferredLayoutSize(p); return new Dimension(Math.min(d.width, 40 * columns), d.height); }
        public void layoutContainer(Container p) {
            List<Component> all = shown(p); Insets in = p.getInsets(); double w = (p.getWidth() - in.left - in.right - gapX * (columns - 1)) / (double) columns;
            int y = in.top, rows = (all.size() + columns - 1) / columns, free = 0;
            for (int i = 0; i < all.size(); i += columns) free += line(all, i, (int) w) + (i > 0 ? gapY : 0);
            // Cards marked to grow share the height that is left.
            boolean grows = false; for (Component c : all) if (c instanceof JComponent && ((JComponent) c).getClientProperty(Flex.GROW) != null) grows = true;
            free = grows ? Math.max(0, p.getHeight() - in.top - in.bottom - free) : 0;
            for (int i = 0; i < all.size(); i += columns) {
                int h = line(all, i, (int) w) + free / Math.max(1, rows);
                for (int k = i; k < Math.min(all.size(), i + columns); k++) { int x = in.left + (int) Math.round((k - i) * (w + gapX)); all.get(k).setBounds(x, y, in.left + (int) Math.round((k - i) * (w + gapX) + w) - x, h); }
                y += h + gapY;
            }
        }
        public void addLayoutComponent(String name, Component c) {}
        public void removeLayoutComponent(Component c) {}
    }

    // ------------------------------------------------------------------ surfaces

    /** A rounded surface. Never put one inside another: separate the parts of a card with space or {@link #line}. */
    public static class Card extends JPanel {
        private Color color = Theme.SURFACE, edge; private int arc = 12;
        public Card(LayoutManager layout) { super(layout); setOpaque(false); }
        public Card color(Color c) { color = c; repaint(); return this; }
        public Card edge(Color c) { edge = c; repaint(); return this; }
        public Card arc(int a) { arc = a; return this; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = Icons.smooth(g); a.setColor(color); a.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), arc, arc));
            if (edge != null) { a.setColor(edge); a.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, arc, arc)); }
            a.dispose();
        }
        /** Tables and pictures inside follow the rounded corners. Java writes heavier letters under a round clip, so it covers the corners alone. */
        @Override protected void paintChildren(Graphics g) {
            Insets in = getInsets(); int w = getWidth(), h = getHeight(), r = arc / 2 + 1;
            if (in.top >= 6 && in.left >= 4 || w < 2 * r || h < 2 * r) { super.paintChildren(g); return; }
            part(g, 0, r, w, h - 2 * r, null); part(g, r, 0, w - 2 * r, r, null); part(g, r, h - r, w - 2 * r, r, null);
            Shape round = new RoundRectangle2D.Double(0, 0, w, h, arc, arc); for (int i = 0; i < 4; i++) part(g, i % 2 * (w - r), i / 2 * (h - r), r, r, round);
        }
        private void part(Graphics g, int x, int y, int w, int h, Shape round) {
            if (!g.hitClip(x, y, w, h)) return;
            Graphics2D a = (Graphics2D) g.create(); a.clipRect(x, y, w, h); if (round != null) a.clip(round); super.paintChildren(a); a.dispose();
        }
    }
    public static Card card(int gap, Object... parts) { Card c = new Card(new Flex(true, gap)); add(c, true, parts); return pad(c, 16, 18, 16, 18); }
    /** A card with its title and, at the right end of the same line, whatever belongs to it. */
    public static Card card(String title, JComponent beside, Object... parts) {
        Card c = card(12); c.add(row(10, heading(title), fill(), beside)); add(c, true, parts); return c;
    }
    /** A card without padding for a table or list, which scrolls inside it. */
    public static Card sheet(JComponent body) { Card c = new Card(new BorderLayout()); c.add(body); return c; }
    public static Card sheet(JComponent head, JComponent body) { Card c = new Card(new BorderLayout()); c.add(pad(row(10, grow(head)), 14, 18, 12, 18), BorderLayout.NORTH); c.add(body); return c; }
    public static JComponent line() { JComponent c = new JComponent() { @Override protected void paintComponent(Graphics g) { g.setColor(Theme.LINE); g.fillRect(0, 0, getWidth(), getHeight()); } }; c.setPreferredSize(new Dimension(1, 1)); return c; }
    public static JScrollPane scroll(JComponent body) {
        JScrollPane s = new JScrollPane(body); s.setBorder(BorderFactory.createEmptyBorder()); s.setOpaque(false); s.getViewport().setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(24); s.getHorizontalScrollBar().setUnitIncrement(24); return s;
    }
    /** A column that scrolls vertically and always has the width of its place. */
    public static JScrollPane scrollColumn(JComponent body) { JPanel p = new Column(); p.add(body); JScrollPane s = scroll(p); s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER); return s; }
    private static final class Column extends JPanel implements Scrollable {
        Column() { super(new BorderLayout()); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - 40; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height; }
    }
    /** Brasfoot's own scroll pane, without its border and with the scroll bars of the theme. */
    public static JScrollPane clean(JScrollPane s) {
        s.setBorder(BorderFactory.createEmptyBorder()); s.setViewportBorder(null); s.setOpaque(false); s.getViewport().setOpaque(false); s.setColumnHeaderView(s.getColumnHeader() == null ? null : s.getColumnHeader().getView());
        s.getVerticalScrollBar().setUnitIncrement(24); s.setPreferredSize(null); s.setMinimumSize(new Dimension(60, 60)); return s;
    }

    // ------------------------------------------------------------------ text

    /** Draws text exactly as the labels do. Components without a look and feel of their own, such as ours, do not know how Windows smooths letters. */
    static void write(JComponent owner, Graphics g, String s, int x, int y) {
        Object smoothing = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (smoothing instanceof Map) ((Graphics2D) g).addRenderingHints((Map<?, ?>) smoothing);
        com.formdev.flatlaf.ui.FlatUIUtils.drawString(owner, g, s, x, y);
    }
    /** The text, or its beginning when there is no room for all of it. */
    static String shorten(FontMetrics m, String s, int width) {
        if (m.stringWidth(s) <= width) return s;
        int n = s.length(); while (n > 0 && m.stringWidth(s.substring(0, n).trim() + "…") > width) n--;
        return n == 0 ? "" : s.substring(0, n).trim() + "…";
    }
    /** "J. Calleri" when there is no room for "Jonathan Calleri". */
    static String brief(FontMetrics m, String name, int width) {
        int last = name.lastIndexOf(' '); return shorten(m, last < 0 || m.stringWidth(name) <= width ? name : name.charAt(0) + ". " + name.substring(last + 1), width);
    }
    /** How wide a text is painted: with the zoom of Windows, some letters take more room than their font says. */
    static int painted(Component c, String s) {
        int said = c.getFontMetrics(c.getFont()).stringWidth(s); GraphicsConfiguration screen = c.getGraphicsConfiguration(); if (screen == null) screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        double zoom = screen.getDefaultTransform().getScaleX(); if (zoom == 1 || s.isEmpty()) return said;
        java.awt.font.FontRenderContext real = new java.awt.font.FontRenderContext(java.awt.geom.AffineTransform.getScaleInstance(zoom, zoom), RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        return Math.max(said, (int) Math.ceil(c.getFont().getStringBounds(s, real).getWidth()));
    }
    private static <T extends JLabel> T text(T l, int size, boolean strong, Color color) { l.setOpaque(false); l.setBorder(null); l.setFont(Theme.font(size, strong)); l.setForeground(color); l.setPreferredSize(null); l.setMaximumSize(null); l.setMinimumSize(null); l.setHorizontalAlignment(SwingConstants.LEADING); l.setIconTextGap(8); return l; }
    /** Name of a page. */
    public static JLabel title(String s) { return title(new JLabel(s)); }
    public static <T extends JLabel> T title(T l) { return text(l, Theme.TITLE, true, Theme.TEXT); }
    /** Name of a part of a page. */
    public static JLabel heading(String s) { return heading(new JLabel(s)); }
    public static <T extends JLabel> T heading(T l) { return text(l, Theme.HEADING, true, Theme.TEXT); }
    public static JLabel text(String s) { return text(new JLabel(s)); }
    public static <T extends JLabel> T text(T l) { return text(l, Theme.CONTROL, false, Theme.TEXT); }
    public static JLabel strong(String s) { return strong(new JLabel(s)); }
    public static <T extends JLabel> T strong(T l) { return text(l, Theme.CONTROL, true, Theme.TEXT); }
    /** The name of a person, which gets shorter by itself when the room is small. */
    public static JLabel person(String name) { return strong(new Person(name == null ? "-" : name)); }
    static final class Person extends JLabel {
        private String shown;
        private Person(String name) { super(name); }
        @Override public String getText() { return shown != null ? shown : super.getText(); }
        String fitting() { Insets in = getInsets(); return brief(getFontMetrics(getFont()), super.getText(), getWidth() - in.left - in.right - (getIcon() == null ? 0 : getIcon().getIconWidth() + getIconTextGap())); }
        @Override protected void paintComponent(Graphics g) { shown = fitting(); super.paintComponent(g); shown = null; }
    }
    public static JLabel muted(String s) { return muted(new JLabel(s)); }
    public static <T extends JLabel> T muted(T l) { return text(l, Theme.BODY, false, Theme.MUTED); }
    /** A figure that deserves attention, such as a score or a balance. */
    public static <T extends JLabel> T number(T l) { return text(l, Theme.NUMBER, true, Theme.TEXT); }
    public static <T extends JLabel> T size(T l, int size, boolean strong) { l.setFont(Theme.font(size, strong)); return l; }
    public static <T extends JComponent> T color(T c, Color color) { c.setForeground(color); return c; }
    public static <T extends JLabel> T center(T l) { l.setHorizontalAlignment(SwingConstants.CENTER); return l; }
    public static <T extends JLabel> T right(T l) { l.setHorizontalAlignment(SwingConstants.TRAILING); return l; }
    public static <T extends JLabel> T icon(T l, String icon, int size) { l.setIcon(Icons.of(icon, size)); return l; }

    /** Text that wraps to the width it gets. */
    public static Paragraph paragraph(String s) { return new Paragraph(s); }
    /** Shows, wrapped, whatever Brasfoot writes in one of its labels. */
    public static Paragraph paragraph(JLabel source) {
        Paragraph p = new Paragraph(plain(source.getText())); p.setVisible(source.isVisible());
        source.addPropertyChangeListener("text", e -> p.setText(plain((String) e.getNewValue())));
        source.addComponentListener(new ComponentAdapter() { @Override public void componentShown(ComponentEvent e) { p.setVisible(true); } @Override public void componentHidden(ComponentEvent e) { p.setVisible(false); } });
        return p;
    }
    /** The text without the HTML Brasfoot uses to break lines. */
    public static String plain(String html) {
        if (html == null) return "";
        if (!html.trim().toLowerCase().startsWith("<html")) return html;
        return html.replaceAll("\\s*\\n\\s*", " ").replaceAll("(?i)<br\\s*/?>|</p>", "\n").replaceAll("<[^>]*>", "").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replaceAll("[ \\t]+", " ").replaceAll(" ?\\n ?", "\n").trim();
    }
    public static final class Paragraph extends JComponent implements Flex.Flowing {
        private String text; private int hint = 420; private boolean centered;
        Paragraph(String text) { this.text = text == null ? "" : text; setFont(Theme.font(Theme.CONTROL, false)); setForeground(Theme.MUTED); }
        public String getText() { return text; }
        public void setText(String s) { text = s == null ? "" : s; getAccessibleContext(); revalidate(); repaint(); }
        /** The width it asks for when nobody gives one. */
        public Paragraph hint(int width) { hint = width; return this; }
        public Paragraph centered() { centered = true; return this; }
        private List<String> lines(int width) {
            List<String> out = new ArrayList<>();
            for (String block : text.split("\n", -1)) {
                StringBuilder line = new StringBuilder();
                for (String word : block.split(" ")) { if (line.length() > 0 && painted(this, line + " " + word) > width) { out.add(line.toString()); line.setLength(0); } if (line.length() > 0) line.append(' '); line.append(word); }
                out.add(line.toString());
            }
            return out;
        }
        private int lineHeight() { return Math.round(getFontMetrics(getFont()).getHeight() * 1.12f); }
        @Override public int heightFor(int width) { Insets in = getInsets(); return lines(Math.max(40, width - in.left - in.right)).size() * lineHeight() + in.top + in.bottom; }
        @Override public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) return super.getPreferredSize();
            Insets in = getInsets(); int w = 0, limit = getWidth() > 0 ? getWidth() - in.left - in.right : hint;
            for (String l : lines(limit)) w = Math.max(w, painted(this, l) + 1);
            return new Dimension(Math.min(w, limit) + in.left + in.right, heightFor(limit + in.left + in.right));
        }
        @Override public Dimension getMinimumSize() { return new Dimension(40, lineHeight()); }
        @Override public void setBounds(int x, int y, int w, int h) { boolean wider = w != getWidth(); super.setBounds(x, y, w, h); if (wider && heightFor(w) != h) SwingUtilities.invokeLater(this::revalidate); }
        @Override protected void paintComponent(Graphics g) {
            g.setFont(getFont()); g.setColor(getForeground()); Insets in = getInsets(); FontMetrics m = g.getFontMetrics(); int y = in.top + (lineHeight() - m.getHeight()) / 2 + m.getAscent();
            int width = Math.max(40, getWidth() - in.left - in.right);
            for (String l : lines(width)) { write(this, g, l, in.left + (centered ? Math.max(0, (width - painted(this, l)) / 2) : 0), y); y += lineHeight(); }
        }
    }

    // ------------------------------------------------------------------ controls

    private static <T extends AbstractButton> T button(T b, String style, String text, String icon) {
        if (text != null) b.setText(text);
        // A border that already has a style would pass it on to every other button.
        b.putClientProperty("FlatLaf.styleClass", null); b.putClientProperty("JButton.buttonType", "quiet".equals(style) ? "borderless" : null); b.setBorder(null); b.updateUI();
        b.setOpaque(false); b.setForeground(UIManager.getColor("Button.foreground")); b.setBackground(UIManager.getColor("Button.background")); b.setFont(Theme.font(Theme.CONTROL, true)); b.setContentAreaFilled(true); b.setBorderPainted(true); b.setFocusPainted(true); b.setRolloverEnabled(true);
        b.setRolloverIcon(null); b.setPressedIcon(null); b.setDisabledIcon(null); b.setSelectedIcon(null); b.setPreferredSize(null); b.setMinimumSize(null); b.setMaximumSize(null); b.setHorizontalTextPosition(SwingConstants.TRAILING); b.setVerticalTextPosition(SwingConstants.CENTER); b.setHorizontalAlignment(SwingConstants.CENTER); b.setIconTextGap(8);
        b.setMargin(UIManager.getInsets("Button.margin")); b.setFocusable(true); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("FlatLaf.styleClass", "quiet".equals(style) ? null : style);
        b.setIcon(icon == null ? null : Icons.of(icon, 17));
        return b;
    }
    /** The main action of a screen: at most one in sight. */
    public static <T extends AbstractButton> T primary(T b, String text, String icon) { return button(b, "primary", text, icon); }
    public static <T extends AbstractButton> T secondary(T b, String text, String icon) { return button(b, null, text, icon); }
    public static <T extends AbstractButton> T quiet(T b, String text, String icon) { return button(b, "quiet", text, icon); }
    public static <T extends AbstractButton> T danger(T b, String text, String icon) { return button(b, "danger", text, icon); }
    /** As narrow as its text, for a line of short choices. */
    public static <T extends AbstractButton> T compact(T b) { b.putClientProperty("JComponent.minimumWidth", 0); b.setMargin(new Insets(4, 9, 4, 9)); return b; }
    /** A button with an icon only. What it does is said in the tooltip. */
    public static <T extends AbstractButton> T iconButton(T b, String icon, String hint) {
        button(b, "quiet", "", icon); b.setIcon(Icons.of(icon, 19)); b.setMargin(new Insets(4, 8, 4, 8)); b.setToolTipText(hint); b.getAccessibleContext().setAccessibleName(hint); return width(height(b, 36), 36);
    }
    /** A small button that only fills a field with a usual value. */
    public static JButton preset(String text, Runnable action) { JButton b = compact(button(text, null, action)); b.setFont(Theme.font(Theme.CAPTION, true)); return b; }
    public static JButton button(String text, String icon, Runnable action) { JButton b = secondary(new JButton(), text, icon); b.addActionListener(e -> action.run()); return b; }
    public static JButton primaryButton(String text, String icon, Runnable action) { JButton b = primary(new JButton(), text, icon); b.addActionListener(e -> action.run()); return b; }
    /** Gives a native text field, combo box or spinner the look of the theme. */
    public static <T extends JComponent> T input(T c) {
        c.setFont(Theme.font(Theme.CONTROL, false)); c.setForeground(Theme.TEXT); c.setBackground(Theme.FIELD); c.setOpaque(c instanceof JComboBox || c instanceof JSpinner); c.setPreferredSize(null); c.setMinimumSize(null); c.setMaximumSize(null);
        if (c instanceof JTextComponent) { JTextComponent t = (JTextComponent) c; t.setBorder(UIManager.getBorder("TextField.border")); t.setMargin(UIManager.getInsets("TextField.margin")); t.setCaretColor(Theme.ACCENT); t.setSelectionColor(Theme.SELECTED); t.setSelectedTextColor(Theme.TEXT); t.setDisabledTextColor(Theme.FAINT); }
        if (c instanceof JComboBox) { c.setBorder(UIManager.getBorder("ComboBox.border")); ((JComboBox<?>) c).setMaximumRowCount(14); }
        if (c instanceof JSpinner) { JSpinner s = (JSpinner) c; s.setBorder(UIManager.getBorder("Spinner.border")); editor(s); if (s.getClientProperty("mods.editor") == null) { s.putClientProperty("mods.editor", true); s.addPropertyChangeListener("editor", e -> editor(s)); } }
        return height(c, 36);
    }
    /** The field of a spinner, which is another one after each new model. A valid number counts while it is typed, not only on leaving the field. */
    private static void editor(JSpinner s) {
        if (!(s.getEditor() instanceof JSpinner.DefaultEditor)) return;
        JFormattedTextField f = ((JSpinner.DefaultEditor) s.getEditor()).getTextField();
        f.setForeground(Theme.TEXT); f.setBackground(Theme.FIELD); f.setFont(Theme.font(Theme.CONTROL, false)); f.setCaretColor(Theme.ACCENT); f.setHorizontalAlignment(SwingConstants.LEADING);
        if (!(s.getModel() instanceof SpinnerNumberModel) || f.getClientProperty("mods.typed") != null) return;
        f.putClientProperty("mods.typed", true); typed(f, () -> SwingUtilities.invokeLater(() -> count(s, f)));
        // Swing leaves the caret before the first digit, and a new number normally replaces the old one.
        f.addFocusListener(new FocusAdapter() { @Override public void focusGained(FocusEvent e) { SwingUtilities.invokeLater(f::selectAll); } });
    }
    /** Swing's own way (commitsOnValidEdit) sends the caret to the start after each key, so the digits come out in the wrong order, and lets a number that is too large turn into another one. */
    private static void count(JSpinner s, JFormattedTextField f) {
        String text = f.getText(), digits = text.replaceAll("\\D", ""); if (digits.isEmpty() || text.startsWith("-") || !(s.getValue() instanceof Integer)) return;
        SpinnerNumberModel limits = (SpinnerNumberModel) s.getModel(); long least = limits.getMinimum() == null ? 0 : ((Number) limits.getMinimum()).longValue(), top = limits.getMaximum() == null ? Integer.MAX_VALUE : ((Number) limits.getMaximum()).longValue();
        long number = digits.length() > 12 ? Long.MAX_VALUE : Long.parseLong(digits); Integer value = (int) Math.min(number, top);
        if (number < least || number <= top && value.equals(s.getValue())) return;
        int after = text.substring(f.getCaretPosition()).replaceAll("\\D", "").length(); f.setValue(value); text = f.getText(); int caret = text.length();
        while (after > 0 && caret > 0) if (Character.isDigit(text.charAt(--caret))) after--;
        f.setCaretPosition(caret);
    }
    /** Runs after every change of the text, whoever makes it. */
    public static void typed(JTextComponent c, Runnable action) {
        c.getDocument().addDocumentListener(new DocumentListener() { @Override public void insertUpdate(DocumentEvent e) { action.run(); } @Override public void removeUpdate(DocumentEvent e) { action.run(); } @Override public void changedUpdate(DocumentEvent e) {} });
    }
    /** The form in which texts are compared in a search: no accents and no capitals. */
    public static String simple(String s) { return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim(); }
    public static <T extends JTextComponent> T placeholder(T c, String text) { c.putClientProperty("JTextField.placeholderText", text); return c; }
    /** An input with its name above. */
    public static JPanel labeled(String name, JComponent input) { return col(6, muted(name), input); }
    /** The same, with the current value at the end of the line of the name. */
    public static JPanel labeled(String name, JComponent value, JComponent input) { return col(6, row(8, muted(name), fill(), value), input); }
    /** Brasfoot's slider with two ends. */
    public static components.aa range(components.aa slider) { slider.setUI(new Range(slider)); slider.setBorder(null); slider.setPreferredSize(null); slider.setMinimumSize(null); return height(slider, 22); }
    public static <T extends JToggleButton> T option(T b, String text) {
        if (text != null) b.setText(text);
        b.setOpaque(false); b.setForeground(Theme.TEXT); b.setBackground(null); b.setFont(Theme.font(Theme.CONTROL, false)); b.setIcon(null); b.setSelectedIcon(null); b.setPreferredSize(null); b.setMinimumSize(null); b.setMaximumSize(null); b.setFocusPainted(true); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setMargin(new Insets(5, 2, 5, 2)); return b;
    }

    /** Choices side by side, one of them active. */
    public static final class Tabs extends JPanel {
        private final List<JToggleButton> buttons = new ArrayList<>();
        private final ButtonGroup group = new ButtonGroup();
        private final boolean underline;
        Tabs(boolean underline) { super(new Flex(false, underline ? 26 : 2)); this.underline = underline; setOpaque(false); }
        public JToggleButton add(String text, String icon, boolean selected, Runnable action) {
            JToggleButton b = new JToggleButton(text) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D a = Icons.smooth(g); boolean over = getModel().isRollover() && isEnabled();
                    if (!underline) { a.setColor(isSelected() ? Theme.SELECTED : over ? Theme.RAISED_HOVER : Theme.RAISED); a.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10)); }
                    else if (isSelected() || over) { a.setColor(isSelected() ? Theme.ACCENT : Theme.LINE); a.fill(new RoundRectangle2D.Double(0, getHeight() - 3, getWidth(), 3, 3, 3)); }
                    if (isFocusOwner()) { a.setColor(Theme.ACCENT); a.draw(underline ? new RoundRectangle2D.Double(0, 6, getWidth() - 1, getHeight() - 14, 6, 6) : new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 10, 10)); }
                    a.setFont(getFont()); FontMetrics m = a.getFontMetrics(); Icon i = getIcon(); int w = painted(this, getText()) + (i == null ? 0 : i.getIconWidth() + 7), x = (getWidth() - w) / 2;
                    if (i != null) { i.paintIcon(this, a, x, (getHeight() - i.getIconHeight()) / 2); x += i.getIconWidth() + 7; }
                    a.dispose(); g.setFont(getFont()); g.setColor(getForeground()); write(this, g, getText(), x, (getHeight() - m.getHeight()) / 2 + m.getAscent());
                }
                @Override public Color getForeground() { return !isEnabled() ? Theme.FAINT : isSelected() ? Theme.TEXT : Theme.MUTED; }
                @Override public Dimension getPreferredSize() { Icon i = getIcon(); return new Dimension(painted(this, getText()) + (i == null ? 0 : i.getIconWidth() + 7) + (underline ? 0 : 26), underline ? 40 : 34); }
            };
            b.setFont(Theme.font(Theme.CONTROL, true)); b.setOpaque(false); b.setContentAreaFilled(false); b.setBorder(null); b.setRolloverEnabled(true); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (icon != null) b.setIcon(Icons.of(icon, 16));
            group.add(b); b.setSelected(selected); b.addActionListener(e -> action.run()); buttons.add(b); add(b);
            return b;
        }
        public void select(int index) { if (index >= 0 && index < buttons.size()) buttons.get(index).setSelected(true); else group.clearSelection(); repaint(); }
        public int selected() { for (int i = 0; i < buttons.size(); i++) if (buttons.get(i).isSelected()) return i; return -1; }
    }
    /** The sections of a page. */
    public static Tabs tabs() { return new Tabs(true); }
    /** A small choice inside a page. */
    public static Tabs choices() { return new Tabs(false); }
    public static Tabs choices(int selected, Consumer<Integer> change, String... names) { Tabs t = choices(); for (int i = 0; i < names.length; i++) { int n = i; t.add(names[i], null, i == selected, () -> change.accept(n)); } return t; }

    // ------------------------------------------------------------------ data

    /** Brasfoot's table inside its own scroll pane, ready to fill a sheet. Columns are placed with {@link Tables#layout}. */
    public static JComponent table(JScrollPane holder, JTable table) {
        clean(holder); table.setFillsViewportHeight(true); table.setShowGrid(false); table.setIntercellSpacing(new Dimension(0, 0));
        holder.setLayout(new ScrollPaneLayout.UIResource() { @Override public void layoutContainer(Container p) { Tables.settle(table); super.layoutContainer(p); } });
        JPanel p = new JPanel(new BorderLayout()) { @Override public void doLayout() { Tables.fit(table, getWidth()); super.doLayout(); } };
        p.setOpaque(false); p.add(holder); return p;
    }
    /** The same for a table of the mod. */
    public static JComponent table(JTable table) { return table(new JScrollPane(table), table); }
    /** What a list shows when there is nothing in it. */
    public static JPanel empty(String icon, String title, String hint) {
        JLabel i = center(new JLabel(Icons.of(icon, 36, Theme.FAINT))); Paragraph p = paragraph(hint).hint(380).centered(); JPanel text = panel(new FlowLayout(FlowLayout.CENTER, 0, 0)); text.add(p);
        JPanel in = col(8, i, 2, center(heading(title)), hint == null || hint.isEmpty() ? null : text), out = panel(new GridBagLayout()); out.add(in); return out;
    }
    /** Shows one of two components, depending on whether the table has rows. */
    public static JComponent orEmpty(JTable table, JComponent full, JPanel empty) {
        CardLayout cards = new CardLayout(); JPanel p = panel(cards); p.add(full, "full"); p.add(empty, "empty");
        Runnable update = () -> cards.show(p, table.getRowCount() == 0 ? "empty" : "full");
        javax.swing.event.TableModelListener rows = e -> SwingUtilities.invokeLater(update);
        // Showing a card lays it out at once, and Brasfoot may still be using the columns of a model it has just set.
        table.getModel().addTableModelListener(rows); table.addPropertyChangeListener("model", e -> { table.getModel().addTableModelListener(rows); SwingUtilities.invokeLater(update); });
        javax.swing.event.RowSorterListener filter = e -> update.run();
        if (table.getRowSorter() != null) table.getRowSorter().addRowSorterListener(filter);
        table.addPropertyChangeListener("rowSorter", e -> { if (table.getRowSorter() != null) table.getRowSorter().addRowSorterListener(filter); SwingUtilities.invokeLater(update); });
        update.run(); return p;
    }
    /** A short label over a tint of its color. */
    public static JLabel chip(String text, Color color) {
        JLabel l = new JLabel(text) { @Override protected void paintComponent(Graphics g) { Graphics2D a = Icons.smooth(g); a.setColor(Theme.tint(getForeground(), 34)); a.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight())); a.dispose(); super.paintComponent(g); } };
        l.setFont(Theme.font(Theme.CAPTION, true)); l.setForeground(color); l.setBorder(BorderFactory.createEmptyBorder(3, 10, 4, 10)); return l;
    }
    /** The name of a value above the value itself. */
    public static JPanel stat(String name, JComponent value) { return col(3, size(muted(name), Theme.CAPTION, false), value); }
    /** A line "name ........ value". */
    public static JPanel pair(String name, JComponent value) { return row(12, muted(name), fill(), value); }

    /** Brasfoot's progress bar as a thin bar followed by its number. */
    public static <T extends JProgressBar> T meter(T bar) { bar.setBorder(null); bar.setBorderPainted(false); bar.setStringPainted(false); bar.setOpaque(false); bar.setForeground(Theme.ACCENT); bar.setBackground(Theme.LINE); bar.setPreferredSize(new Dimension(120, 8)); return height(bar, 8); }
    /** A thin bar divided in proportion to the values, such as wins, draws and defeats. The values may change before a repaint. */
    public static JComponent share(int[] values, Color... colors) {
        return height(new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D a = Icons.smooth(g); int h = getHeight(), total = 0; double x = 0; for (int v : values) total += v;
                a.clip(new RoundRectangle2D.Double(0, 0, getWidth(), h, h, h)); a.setColor(Theme.LINE); a.fillRect(0, 0, getWidth(), h);
                for (int i = 0; i < values.length && total > 0; i++) { double w = getWidth() * (double) values[i] / total; a.setColor(colors[i]); a.fill(new java.awt.geom.Rectangle2D.Double(x, 0, Math.max(0, x + w >= getWidth() - 1 ? w : w - 2), h)); x += w; }
                a.dispose();
            }
        }, 8);
    }
    /** A thin bar filled up to a percentage, which may change before a repaint, as may its color. */
    public static JComponent bar(IntSupplier percent, Supplier<Color> tone) {
        return height(new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D a = Icons.smooth(g); int w = getWidth(), h = getHeight(), p = Math.max(0, Math.min(100, percent.getAsInt()));
                a.setColor(Theme.LINE); a.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
                if (p > 0) { a.setColor(tone.get()); a.fill(new RoundRectangle2D.Double(0, 0, Math.max(h, w * p / 100d), h, h, h)); }
                a.dispose();
            }
        }, 6);
    }
    public static Color level(int percent) { return percent >= 75 ? Theme.ACCENT : percent >= 45 ? Theme.WARNING : Theme.DANGER; }
    static void meter(JComponent owner, Graphics g, JProgressBar bar, int x, int y, int w, int h) {
        int percent = bar.getMaximum() > bar.getMinimum() ? Math.round(100f * (bar.getValue() - bar.getMinimum()) / (bar.getMaximum() - bar.getMinimum())) : 0;
        Graphics2D a = Icons.smooth(g); a.setFont(Theme.font(Theme.BODY, false)); FontMetrics m = a.getFontMetrics(); int number = m.stringWidth("100") + 8, track = Math.max(0, w - number); String s = Integer.toString(bar.getValue());
        if (track > 18) { a.setColor(Theme.LINE); a.fill(new RoundRectangle2D.Double(x, y + (h - 6) / 2d, track, 6, 6, 6)); a.setColor(level(percent)); a.fill(new RoundRectangle2D.Double(x, y + (h - 6) / 2d, Math.max(percent > 0 ? 6 : 0, track * percent / 100d), 6, 6, 6)); }
        g.setFont(a.getFont()); g.setColor(Theme.TEXT); write(owner, g, s, x + w - m.stringWidth(s), y + (h - m.getHeight()) / 2 + m.getAscent()); a.dispose();
    }

    // ------------------------------------------------------------------ pictures

    private static final Map<String, BufferedImage> PICTURES = new HashMap<>();
    public static BufferedImage picture(String name) {
        synchronized (PICTURES) { if (!PICTURES.containsKey(name)) try { PICTURES.put(name, ImageIO.read(Ui.class.getResource("img/" + name + ".jpg"))); } catch (Exception missing) { PICTURES.put(name, null); } return PICTURES.get(name); }
    }
    /** A panel with a picture behind its content, cropped to cover it and darkened where the text goes: "left", "bottom", "all" or "none". */
    public static JPanel stage(String picture, String shade, LayoutManager layout) { return new Photo(picture, shade, .5, layout); }
    /** A picture alone in a narrow place, which shows the part around that fraction of its width. */
    public static JPanel detail(String picture, double focus) { return new Photo(picture, "none", focus, new BorderLayout()); }
    static final class Photo extends JPanel {
        private final String picture, shade; private final double focus; private BufferedImage ready;
        private Photo(String picture, String shade, double focus, LayoutManager layout) { super(layout); this.picture = picture; this.shade = shade; this.focus = focus; setBackground(Theme.BG); }
        @Override protected void paintComponent(Graphics g) {
            if (getWidth() <= 0 || getHeight() <= 0) return;
            if (ready == null || ready.getWidth() != getWidth() || ready.getHeight() != getHeight()) ready = cover(picture(picture), getWidth(), getHeight(), shade, focus);
            g.drawImage(ready, 0, 0, null);
        }
    }
    private static BufferedImage backdrop;
    /** The stadium at night behind the screens that take the whole window. It is kept, because they follow one another. */
    static synchronized BufferedImage backdrop(int w, int h) {
        if (backdrop == null || backdrop.getWidth() != w || backdrop.getHeight() != h) backdrop = cover(picture("fundo"), w, h, "none", .5);
        return backdrop;
    }
    private static BufferedImage cover(BufferedImage image, int w, int h, String shade, double focus) {
        BufferedImage out = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration().createCompatibleImage(w, h);
        Graphics2D a = out.createGraphics(); a.setColor(Theme.BG); a.fillRect(0, 0, w, h);
        if (image != null) {
            double s = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight()); int iw = (int) Math.ceil(image.getWidth() * s), ih = (int) Math.ceil(image.getHeight() * s);
            a.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); a.drawImage(image, (int) Math.round(Math.min(0, Math.max(w - iw, w / 2d - iw * focus))), (h - ih) / 2, iw, ih, null);
            Color solid = new Color(0x14, 0x19, 0x1b, 235), clear = new Color(0x14, 0x19, 0x1b, 0);
            if ("left".equals(shade)) { a.setPaint(new LinearGradientPaint(0, 0, w * .75f, 0, new float[] { 0, .45f, 1 }, new Color[] { solid, new Color(0x14, 0x19, 0x1b, 170), clear })); a.fillRect(0, 0, w, h); }
            else if ("bottom".equals(shade)) { a.setPaint(new GradientPaint(0, h * .35f, clear, 0, h, solid)); a.fillRect(0, 0, w, h); }
            else if ("all".equals(shade)) { a.setColor(new Color(0x14, 0x19, 0x1b, 190)); a.fillRect(0, 0, w, h); }
        }
        a.dispose(); return out;
    }
    /** A picture of the game redrawn to fit a square, sharp at any scale of the screen. See also {@link Game#crest}. */
    public static Icon fit(Icon icon, int size) {
        if (icon == null || icon.getIconWidth() <= 0 || icon instanceof Fitted && ((Fitted) icon).size == size) return icon;
        return new Fitted(icon instanceof Fitted ? ((Fitted) icon).source : icon, size);
    }
    private static final class Fitted implements Icon {
        final Icon source; final int size; private BufferedImage ready;
        Fitted(Icon source, int size) { this.source = source; this.size = size; }
        public int getIconWidth() { return size; } public int getIconHeight() { return size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            int real = Math.max(1, (int) Math.round(size * ((Graphics2D) g).getTransform().getScaleX()));
            if (ready == null || ready.getWidth() != real) ready = shrink(c, real);
            g.drawImage(ready, x, y, size, size, null);
        }
        /** Halves the picture as many times as needed: a single big reduction would skip pixels. */
        private BufferedImage shrink(Component c, int real) {
            int w = source.getIconWidth(), h = source.getIconHeight(); BufferedImage from = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D first = from.createGraphics(); source.paintIcon(c, first, 0, 0); first.dispose();
            double scale = real / (double) Math.max(w, h); int toW = Math.max(1, (int) Math.round(w * scale)), toH = Math.max(1, (int) Math.round(h * scale));
            while (w / 2 >= toW && h / 2 >= toH) { w /= 2; h /= 2; from = draw(from, w, h, w, h, RenderingHints.VALUE_INTERPOLATION_BILINEAR); }
            return draw(from, toW, toH, real, real, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        }
        private static BufferedImage draw(BufferedImage from, int w, int h, int canvasW, int canvasH, Object way) {
            BufferedImage to = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB); Graphics2D a = to.createGraphics(); a.setRenderingHint(RenderingHints.KEY_INTERPOLATION, way); a.drawImage(from, (canvasW - w) / 2, (canvasH - h) / 2, w, h, null); a.dispose(); return to;
        }
    }

    // ------------------------------------------------------------------ native panels

    /** A field of a native screen, by the name it has in the game. */
    @SuppressWarnings("unchecked") public static <T> T field(Object target, String name) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(name); f.setAccessible(true); return (T) f.get(target); } catch (NoSuchFieldException next) { /* Declared further up. */ } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        throw new IllegalStateException(target.getClass().getName() + "." + name + " não existe");
    }
    /** Calls a method of a native screen, private or not. */
    public static Object call(Object target, String name, Object... values) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != values.length || !accepts(m.getParameterTypes(), values)) continue;
            try { m.setAccessible(true); return m.invoke(target, values); } catch (java.lang.reflect.InvocationTargetException e) { if (e.getCause() instanceof RuntimeException) throw (RuntimeException) e.getCause(); throw new IllegalStateException(e.getCause()); } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
        throw new IllegalStateException(target.getClass().getName() + "." + name + "() não existe");
    }
    private static boolean accepts(Class<?>[] types, Object[] values) {
        for (int i = 0; i < types.length; i++) { Class<?> t = types[i]; if (t == int.class) t = Integer.class; else if (t == boolean.class) t = Boolean.class; else if (t == long.class) t = Long.class; else if (t == double.class) t = Double.class; if (values[i] != null && !t.isInstance(values[i])) return false; }
        return true;
    }
    /** Clicks a native label or button as the mouse would. */
    public static void click(Component c) {
        if (c instanceof AbstractButton) { ((AbstractButton) c).doClick(0); return; }
        for (int id : new int[] { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED }) { MouseEvent e = new MouseEvent(c, id, System.currentTimeMillis(), 0, 2, 2, 1, false, MouseEvent.BUTTON1); for (MouseListener l : c.getMouseListeners()) if (id == MouseEvent.MOUSE_PRESSED) l.mousePressed(e); else if (id == MouseEvent.MOUSE_RELEASED) l.mouseReleased(e); else l.mouseClicked(e); }
    }
    /** Repeats, in another label, whatever Brasfoot writes or shows in one of its own. */
    public static void mirror(JLabel source, JLabel copy) {
        copy.setText(source.getText()); copy.setIcon(source.getIcon());
        source.addPropertyChangeListener(e -> { if ("text".equals(e.getPropertyName())) copy.setText(source.getText()); else if ("icon".equals(e.getPropertyName())) copy.setIcon(source.getIcon()); });
    }
}
