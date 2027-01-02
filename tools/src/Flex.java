package mods;

import java.awt.*;
import javax.swing.JComponent;
import javax.swing.JLabel;

/** Rows and columns with a fixed gap. Children marked with {@link Ui#grow} share the space that is left; hidden children take none. */
final class Flex implements LayoutManager2 {
    static final String GROW = "mods.grow", WIDTH = "mods.width", HEIGHT = "mods.height", ALIGN = "mods.align";
    /** A child whose height depends on the width it gets, such as a paragraph. */
    interface Flowing { int heightFor(int width); }
    private final boolean vertical;
    private final int gap;
    Flex(boolean vertical, int gap) { this.vertical = vertical; this.gap = gap; }

    private static Object mark(Component c, String key) { return c instanceof JComponent ? ((JComponent) c).getClientProperty(key) : null; }
    private static double weight(Component c) { Object g = mark(c, GROW); return g instanceof Number ? ((Number) g).doubleValue() : 0; }
    static Dimension wanted(Component c, int width) {
        Dimension d = new Dimension(c.getPreferredSize());
        Object w = mark(c, WIDTH), h = mark(c, HEIGHT);
        if (w instanceof Integer) d.width = (Integer) w;
        else if (c instanceof JLabel && ((JLabel) c).getText() != null && !((JLabel) c).getText().startsWith("<html>")) d.width += Ui.painted(c, ((JLabel) c).getText()) - c.getFontMetrics(c.getFont()).stringWidth(((JLabel) c).getText());
        if (c instanceof Flowing) d.height = ((Flowing) c).heightFor(width > 0 ? width : d.width);
        if (h instanceof Integer) d.height = (Integer) h;
        return d;
    }
    private static Dimension least(Component c, Dimension wanted) {
        Dimension d = new Dimension(c.getMinimumSize());
        if (mark(c, WIDTH) instanceof Integer) d.width = wanted.width;
        if (mark(c, HEIGHT) instanceof Integer) d.height = wanted.height;
        if (c instanceof JLabel) d.width = Math.min(wanted.width, 24);
        return new Dimension(Math.min(d.width, wanted.width), Math.min(d.height, wanted.height));
    }
    private Dimension size(Container parent, boolean minimum) {
        synchronized (parent.getTreeLock()) {
            Insets in = parent.getInsets();
            int along = 0, across = 0, shown = 0, inner = vertical && parent.getWidth() > 0 ? parent.getWidth() - in.left - in.right : 0;
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) continue;
                Dimension d = wanted(c, inner);
                if (minimum) d = least(c, d);
                along += vertical ? d.height : d.width; across = Math.max(across, vertical ? d.width : d.height); shown++;
            }
            along += gap * Math.max(0, shown - 1);
            return vertical ? new Dimension(across + in.left + in.right, along + in.top + in.bottom) : new Dimension(along + in.left + in.right, across + in.top + in.bottom);
        }
    }
    @Override public Dimension preferredLayoutSize(Container p) { return size(p, false); }
    @Override public Dimension minimumLayoutSize(Container p) { return size(p, true); }
    @Override public Dimension maximumLayoutSize(Container p) { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }
    @Override public void layoutContainer(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right, height = parent.getHeight() - in.top - in.bottom, n = parent.getComponentCount(), shown = 0;
            int room = vertical ? height : width, side = vertical ? width : height;
            int[] length = new int[n], floor = new int[n]; Dimension[] wants = new Dimension[n];
            double weights = 0, slack = 0; int used = 0;
            for (int i = 0; i < n; i++) {
                Component c = parent.getComponent(i);
                if (!c.isVisible()) continue;
                wants[i] = wanted(c, vertical ? width : 0); Dimension least = least(c, wants[i]);
                length[i] = vertical ? wants[i].height : wants[i].width; floor[i] = vertical ? least.height : least.width;
                used += length[i]; weights += weight(c); shown++;
            }
            int free = room - used - gap * Math.max(0, shown - 1);
            if (free > 0 && weights > 0) {
                int left = free, last = -1;
                for (int i = 0; i < n; i++) if (wants[i] != null && weight(parent.getComponent(i)) > 0) { int part = (int) (free * weight(parent.getComponent(i)) / weights); length[i] += part; left -= part; last = i; }
                length[last] += left;
            } else if (free < 0) {
                // First the children that grow give space back, then the others, never below their minimum.
                for (int pass = 0; pass < 2 && free < 0; pass++) {
                    slack = 0;
                    for (int i = 0; i < n; i++) if (wants[i] != null && weight(parent.getComponent(i)) > 0 == (pass == 0)) slack += length[i] - floor[i];
                    if (slack <= 0) continue;
                    double share = Math.min(1, -free / slack);
                    for (int i = 0; i < n; i++) if (wants[i] != null && weight(parent.getComponent(i)) > 0 == (pass == 0)) { int cut = (int) Math.ceil((length[i] - floor[i]) * share); cut = Math.min(cut, Math.max(0, -free)); length[i] -= cut; free += cut; }
                }
            }
            int at = vertical ? in.top : in.left;
            for (int i = 0; i < n; i++) {
                if (wants[i] == null) continue;
                Component c = parent.getComponent(i);
                Object align = mark(c, ALIGN);
                // A column stretches its children; a row centers them, unless they say otherwise.
                boolean stretch = align == null ? vertical && !(mark(c, WIDTH) instanceof Integer) : "fill".equals(align);
                int across = stretch ? side : Math.min(side, vertical ? wants[i].width : wants[i].height);
                int offset = stretch || "start".equals(align) || align == null && vertical ? 0 : "end".equals(align) ? side - across : (side - across) / 2;
                if (vertical) c.setBounds(in.left + offset, at, across, length[i]); else c.setBounds(at, in.top + offset, length[i], across);
                at += length[i] + gap;
            }
        }
    }
    @Override public void addLayoutComponent(Component c, Object constraint) {}
    @Override public void addLayoutComponent(String name, Component c) {}
    @Override public void removeLayoutComponent(Component c) {}
    @Override public float getLayoutAlignmentX(Container p) { return .5f; }
    @Override public float getLayoutAlignmentY(Container p) { return .5f; }
    @Override public void invalidateLayout(Container p) {}
}
