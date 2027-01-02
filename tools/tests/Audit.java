package mods;

import java.awt.*;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.text.JTextComponent;

/** Looks at a painted screen and lists what a person would complain about: text that cannot be read or is cut, things out of place, light areas of the old look, controls that got lost. */
final class Audit {
    final List<String> problems = new ArrayList<>(); final BufferedImage image; final Component origin; final Map<Object, String> names;
    Audit(BufferedImage image, Component origin, Map<Object, String> names) { this.image = image; this.origin = origin; this.names = names; }
    void add(String kind, Component c, String what) { String s = kind + " | " + name(c) + " | " + what; if (!problems.contains(s)) problems.add(s); }
    String name(Component c) { String n = names.get(c); String k = c.getClass().getName().replace("javax.swing.", ""); String t = text(c); return (n == null ? "" : n + " ") + k + (t.isEmpty() ? "" : " '" + (t.length() > 46 ? t.substring(0, 46) + "..." : t) + "'"); }
    static String text(Component c) {
        String s = c instanceof JLabel ? ((JLabel) c).getText() : c instanceof AbstractButton ? ((AbstractButton) c).getText() : c instanceof JTextComponent ? ((JTextComponent) c).getText() : c instanceof Ui.Paragraph ? ((Ui.Paragraph) c).getText() : "";
        return s == null ? "" : s.replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").replace('\n', ' ').trim();
    }
    static double lum(int rgb) { double r = lin(rgb >> 16 & 255), g = lin(rgb >> 8 & 255), b = lin(rgb & 255); return .2126 * r + .7152 * g + .0722 * b; }
    static double lin(int v) { double x = v / 255d; return x <= .03928 ? x / 12.92 : Math.pow((x + .055) / 1.055, 2.4); }
    static double contrast(int a, int b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); }
    /** Contrast between the most common color of the area and the one that stands out most from it. */
    double legibility(Rectangle r) {
        r = r.intersection(new Rectangle(0, 0, image.getWidth(), image.getHeight())); if (r.width < 3 || r.height < 3) return 21;
        Map<Integer, Integer> count = new HashMap<>(); for (int y = r.y; y < r.y + r.height; y++) for (int x = r.x; x < r.x + r.width; x++) count.merge(image.getRGB(x, y) & 0xf8f8f8, 1, Integer::sum);
        int back = 0, most = -1; for (Map.Entry<Integer, Integer> e : count.entrySet()) if (e.getValue() > most) { most = e.getValue(); back = e.getKey(); }
        double best = 1; for (Map.Entry<Integer, Integer> e : count.entrySet()) if (e.getValue() >= 2) best = Math.max(best, contrast(back, e.getKey())); return best;
    }
    Rectangle place(Component c, Rectangle in) { Rectangle r = SwingUtilities.convertRectangle(c, in, origin); for (Container p = c.getParent(); p != null && p != origin; p = p.getParent()) if (p instanceof JViewport) r = r.intersection(SwingUtilities.convertRectangle(p, new Rectangle(0, 0, p.getWidth(), p.getHeight()), origin)); return r; }

    void look(Component c) {
        if (!c.isVisible() || c.getWidth() <= 0 && c.getHeight() <= 0 && text(c).isEmpty()) return;
        String t = text(c); Rectangle r = place(c, new Rectangle(0, 0, c.getWidth(), c.getHeight())); boolean shown = r.width > 2 && r.height > 2;
        if (!t.isEmpty() && !(c instanceof JTextComponent && ((JTextComponent) c).getDocument().getLength() == 0)) {
            if (c.getWidth() < 3 || c.getHeight() < 3) add("SUMIU", c, c.getWidth() + "x" + c.getHeight());
            else if (shown && r.height > 8) {
                double l = legibility(c instanceof JLabel && ((JLabel) c).getIcon() != null ? r.intersection(place(c, words((JLabel) c))) : r); double need = c.getFont() != null && c.getFont().getSize() >= 20 || t.length() < 3 ? 3 : 4.3; if (!c.isEnabled()) need = 2.6;
                if (l < need) add("ILEGIVEL", c, String.format(Locale.ROOT, "contraste %.1f", l));
            }
            if (c.getFont() != null && !c.getFont().getFamily().startsWith("Segoe UI")) add("FONTE", c, c.getFont().getFamily());
            boolean html = c instanceof JLabel && ((JLabel) c).getText().trim().startsWith("<html");
            boolean shortened = c instanceof Ui.Person && !((Ui.Person) c).fitting().endsWith("…");
            if ((c instanceof JLabel || c instanceof AbstractButton) && !html && !shortened && c.getWidth() > 2) { Dimension d = c.getPreferredSize(); if (d.width > c.getWidth() + 2) add("CORTADO", c, "precisa de " + d.width + ", tem " + c.getWidth()); if (d.height > c.getHeight() + 3) add("CORTADO", c, "altura precisa de " + d.height + ", tem " + c.getHeight()); }
        }
        if (c instanceof JTable) { table((JTable) c); return; }
        if (c instanceof JComboBox || c instanceof JScrollBar || c instanceof JSpinner || c instanceof JSlider) return;
        if (c instanceof JProgressBar && shown && c.getHeight() > 2 && legibility(r) < 1.25) add("ILEGIVEL", c, "barra invisivel");
        if (!(c instanceof Container)) return;
        Component[] kids = ((Container) c).getComponents(); boolean layered = c instanceof JLayeredPane && !c.getClass().getName().startsWith("mods.");
        for (int i = 0; i < kids.length; i++) {
            Component k = kids[i]; if (!k.isVisible()) continue;
            if (!(c instanceof JViewport) && !layered && k.getWidth() > 0 && (k.getX() < -1 || k.getY() < -1 || k.getX() + k.getWidth() > c.getWidth() + 1 || k.getY() + k.getHeight() > c.getHeight() + 1) && c.getWidth() > 0) add("PARA FORA", k, k.getBounds() + " em " + c.getWidth() + "x" + c.getHeight() + " " + c.getClass().getSimpleName());
            if (!layered) for (int j = i + 1; j < kids.length; j++) if (kids[j].isVisible() && solid(k) && solid(kids[j])) { Rectangle x = k.getBounds().intersection(kids[j].getBounds()); if (x.width > 2 && x.height > 2) add("SOBREPOSTO", k, "com " + name(kids[j])); }
            look(k);
        }
    }
    static boolean solid(Component c) { return c instanceof JLabel && (((JLabel) c).getIcon() != null || !text(c).isEmpty()) || c instanceof AbstractButton || c instanceof JTextComponent || c instanceof JTable || c instanceof JComboBox || c instanceof JScrollPane; }

    void table(JTable t) {
        JTableHeader h = t.getTableHeader(); if (t.getRowCount() > 0 && t.getColumnCount() > 1 && (h == null || !h.isShowing() && t.isShowing())) add("SEM CABECALHO", t, t.getColumnCount() + " colunas");
        Rectangle visible = t.getVisibleRect();
        for (int k = 0; k < t.getColumnCount(); k++) {
            TableColumn col = t.getColumnModel().getColumn(k); String title = String.valueOf(col.getHeaderValue());
            if (h != null && h.isShowing()) { Component x = (col.getHeaderRenderer() != null ? col.getHeaderRenderer() : h.getDefaultRenderer()).getTableCellRendererComponent(t, col.getHeaderValue(), false, false, -1, k); if (x.getPreferredSize().width > col.getWidth() + 2 && !title.trim().isEmpty()) add("CORTADO", t, "titulo '" + title + "' precisa de " + x.getPreferredSize().width + ", tem " + col.getWidth()); }
            int cut = 0, seen = 0, faint = 0; double low = 21; String example = "", dim = ""; int need = 0;
            for (int r = 0; r < Math.min(t.getRowCount(), 400); r++) {
                Component x; try { x = t.prepareRenderer(t.getCellRenderer(r, k), r, k); } catch (Throwable e) { add("ERRO", t, "desenho da coluna " + k + ": " + e); break; }
                String s = text(x); if (s.isEmpty()) continue; seen++; int pad = x instanceof JComponent && x.getClass().getName().startsWith("mods.") ? 0 : col.getWidth() < 48 ? 6 : 20;
                if (Tables.people(t, k)) s = Ui.brief(x.getFontMetrics(t.getFont()), s, col.getWidth() - pad - (x instanceof JLabel && ((JLabel) x).getIcon() != null ? ((JLabel) x).getIcon().getIconWidth() + 8 : 0)).replace("…", "..........");
                int w = x.getFontMetrics(t.getFont()).stringWidth(s) + (x instanceof JLabel && ((JLabel) x).getIcon() != null ? ((JLabel) x).getIcon().getIconWidth() + 8 : 0) + pad; if (!(x instanceof JLabel)) w = 0;
                if (w > col.getWidth() + 1) { cut++; if (w > need) { need = w; example = s; } }
                Rectangle cell = t.getCellRect(r, k, true); if (!visible.contains(cell) || !t.isShowing()) continue; Icon ic = x instanceof JLabel ? ((JLabel) x).getIcon() : null; if (ic != null && cell.width > 2 * ic.getIconWidth() + 50) cell.grow(-ic.getIconWidth() - 12, 0); double l = legibility(place(t, cell)); if (l < (s.length() < 3 ? 2.8 : 4.1)) { faint++; if (l < low) { low = l; dim = s; } }
            }
            if (faint > 0) add("ILEGIVEL", t, "coluna " + k + " '" + title + "': " + faint + " linhas, ex. '" + dim + "' " + String.format(Locale.ROOT, "contraste %.1f", low));
            if (cut > 0) add("CORTADO", t, "coluna '" + title + "': " + cut + " de " + seen + " linhas, ex. '" + example + "' precisa de " + need + ", tem " + col.getWidth());
        }
    }
    /** Light, and not the accent color of the theme. */
    static boolean bright(int rgb) { return lum(rgb) > .6 && !(Math.abs((rgb >> 16 & 255) - 175) < 24 && Math.abs((rgb >> 8 & 255) - 227) < 14 && Math.abs((rgb & 255) - 91) < 34); }
    /** Where the text of a label is, without its icon. */
    static Rectangle words(JLabel l) {
        Insets in = l.getInsets(); Rectangle view = new Rectangle(in.left, in.top, l.getWidth() - in.left - in.right, l.getHeight() - in.top - in.bottom), i = new Rectangle(), t = new Rectangle();
        SwingUtilities.layoutCompoundLabel(l, l.getFontMetrics(l.getFont()), l.getText(), l.getIcon(), l.getVerticalAlignment(), l.getHorizontalAlignment(), l.getVerticalTextPosition(), l.getHorizontalTextPosition(), view, i, t, l.getIconTextGap()); return t.isEmpty() ? view : t;
    }
    /** Buttons of the main screen that became entries of the navigation bar. */
    static final Set<String> NAV = new HashSet<>(Arrays.asList("HR", "afl", "HS", "HV", "HW", "Ib", "Id", "yY", "Ia", "HZ", "HX", "zb"));
    /** Large areas still painted with the light colors of the old look. A photo may have them. */
    void light() {
        int w = image.getWidth(), h = image.getHeight(), step = 8, bad = 0; Rectangle where = null; List<Rectangle> photos = new ArrayList<>(); photos(origin, photos);
        for (int y = 0; y + step < h; y += step) for (int x = 0; x + step < w; x += step) { boolean all = true; for (int k = 0; k < step && all; k += 3) for (int j = 0; j < step && all; j += 3) all = bright(image.getRGB(x + j, y + k)); int left = x, top = y; if (all && photos.stream().noneMatch(r -> r.contains(left, top))) { bad++; Rectangle r = new Rectangle(x, y, step, step); where = where == null ? r : where.union(r); } }
        if (bad * step * step > 2600) problems.add("FUNDO CLARO | " + bad * step * step + " pontos | em " + where);
    }
    private void photos(Component c, List<Rectangle> found) { if (!c.isVisible()) return; if (c instanceof Ui.Photo) found.add(SwingUtilities.convertRectangle(c, new Rectangle(c.getSize()), origin)); if (c instanceof Container) for (Component x : ((Container) c).getComponents()) photos(x, found); }
    /** Controls of the native screen that work but are nowhere to be seen. */
    void lost(Object screen, Component root) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Map.Entry<Object, String> e : names.entrySet()) {
            Object o = e.getKey(); if (!(o instanceof JComponent) || !seen.add(o) || screen.getClass().getName().equals("a.eg") && NAV.contains(e.getValue())) continue; JComponent c = (JComponent) o; if (!c.isVisible() || c instanceof JPopupMenu || c instanceof JMenuItem) continue;
            boolean acts = c instanceof AbstractButton && (((AbstractButton) c).getActionListeners().length > 0 || mouse(c)) || c instanceof JTextComponent && ((JTextComponent) c).isEditable() || c instanceof JComboBox && ((JComboBox<?>) c).getItemCount() > 0 || c instanceof JSpinner || c instanceof JSlider || c instanceof JTable && ((JTable) c).getModel().getClass() != DefaultTableModel.class || c instanceof JTree || c instanceof JLabel && mouse(c);
            if (!acts || SwingUtilities.isDescendingFrom(c, SwingUtilities.getRootPane(root))) continue; boolean hidden = false; for (Container p = c.getParent(); p != null; p = p.getParent()) if (!p.isVisible()) hidden = true; if (hidden) continue;
            String tip = c.getToolTipText(); Icon i = c instanceof JLabel ? ((JLabel) c).getIcon() : c instanceof AbstractButton ? ((AbstractButton) c).getIcon() : null; problems.add("PERDIDO | " + name(c) + (tip == null ? "" : " dica='" + tip + "'") + (i == null ? "" : " com icone") + " | existe na tela do jogo e nao aparece na nova");
        }
    }
    static boolean mouse(JComponent c) { for (MouseListener l : c.getMouseListeners()) { String n = l.getClass().getName(); if (!n.startsWith("javax.swing") && !n.startsWith("com.formdev") && !n.startsWith("mods.") && !n.startsWith("java.awt")) return true; } return false; }
    /** Field of the native screen that holds each component, also inside the panels it is made of. */
    static Map<Object, String> names(Object screen) { Map<Object, String> m = new IdentityHashMap<>(); if (screen != null) names(screen, m, "", 0); return m; }
    private static void names(Object o, Map<Object, String> m, String prefix, int depth) {
        for (Class<?> k = o.getClass(); k != null && !k.getName().startsWith("java"); k = k.getSuperclass()) for (Field f : k.getDeclaredFields()) try {
            if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue; f.setAccessible(true); Object v = f.get(o); if (v == null) continue;
            if (v instanceof Component[]) { int i = 0; for (Component c : (Component[]) v) if (c != null) m.putIfAbsent(c, prefix + f.getName() + "[" + i++ + "]"); continue; }
            if (!(v instanceof Component) || v instanceof Window || m.containsKey(v) || v.getClass().getName().equals("a.eg")) continue; m.put(v, prefix + f.getName());
            if (depth < 3 && v.getClass().getName().matches("(a|b|d|components)[.].*")) names(v, m, prefix + f.getName() + ".", depth + 1);
        } catch (Throwable t) { }
    }
}
