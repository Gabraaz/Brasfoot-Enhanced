package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Choice of a color: a field of shades, a bar of hues, the usual colors of clubs and the code. */
final class ColorPicker extends JPanel {
    private static final int[] COMMON = { 0xffffff, 0x9aa3a8, 0x000000, 0x8c6b3f, 0xc8102e, 0x7a0019, 0xf47b20, 0xf7d117, 0x00a651, 0x0b5a33, 0x5bb6e8, 0x0055a5, 0x0b1f4b, 0x5b2a86, 0xe75480, 0x16a6a1 };
    private final float[] hsb = new float[3];
    private final Color before;
    private final JTextField code = Ui.input(new JTextField());
    private boolean writing;

    ColorPicker(Color current) {
        super(new Flex(false, 18)); setOpaque(false); before = current;
        Area shades = new Area("Tom", 256, 168, (x, y) -> { hsb[1] = x; hsb[2] = 1 - y; }) {
            @Override void fill(Graphics2D g, int w, int h) {
                g.setColor(Color.getHSBColor(hsb[0], 1, 1)); g.fillRect(0, 0, w, h);
                g.setPaint(new GradientPaint(0, 0, Color.WHITE, w, 0, new Color(255, 255, 255, 0))); g.fillRect(0, 0, w, h);
                g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, h, Color.BLACK)); g.fillRect(0, 0, w, h);
            }
            @Override Point2D.Float at() { return new Point2D.Float(hsb[1], 1 - hsb[2]); }
            @Override Color under() { return color(); }
        };
        Area hues = new Area("Cor", 256, 18, (x, y) -> hsb[0] = Math.min(x, .9999f)) {
            @Override void fill(Graphics2D g, int w, int h) { for (int x = 0; x < w; x++) { g.setColor(Color.getHSBColor(x / (float) w, 1, 1)); g.fillRect(x, 0, 1, h); } }
            @Override Point2D.Float at() { return new Point2D.Float(hsb[0], .5f); }
            @Override Color under() { return Color.getHSBColor(hsb[0], 1, 1); }
        };
        JPanel usual = Ui.grid(8, 6, 6);
        for (int rgb : COMMON) usual.add(swatch(new Color(rgb)));
        JComponent compare = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D a = Icons.smooth(g); RoundRectangle2D all = new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8); a.clip(all);
                a.setColor(before); a.fillRect(0, 0, getWidth() / 2, getHeight()); a.setColor(color()); a.fillRect(getWidth() / 2, 0, getWidth(), getHeight()); a.dispose();
                Graphics2D edge = Icons.smooth(g); edge.setColor(Theme.EDGE); edge.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 8, 8)); edge.dispose();
            }
        };
        compare.setToolTipText("À esquerda a cor atual, à direita a nova");
        code.getDocument().addDocumentListener(new DocumentListener() {
            void read() { String s = code.getText().trim().replace("#", ""); if (!writing && s.matches("[0-9a-fA-F]{6}")) { set(new Color(Integer.parseInt(s, 16)), false); } }
            public void insertUpdate(DocumentEvent e) { read(); } public void removeUpdate(DocumentEvent e) { read(); } public void changedUpdate(DocumentEvent e) {}
        });
        add(Ui.align(Ui.col(12, shades, hues), "start"));
        add(Ui.grow(Ui.align(Ui.col(14, Ui.height(compare, 44), Ui.labeled("Código", code), Ui.labeled("Cores comuns", usual)), "start")));
        set(current, true);
    }
    Color color() { return new Color(Color.HSBtoRGB(hsb[0], hsb[1], hsb[2])); }
    private void set(Color c, boolean write) {
        float[] next = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        // Grays have no hue: the bar stays where it was.
        if (next[1] > 0 && next[2] > 0) hsb[0] = next[0];
        hsb[1] = next[1]; hsb[2] = next[2]; changed(write);
    }
    private void changed(boolean write) {
        if (write) { writing = true; code.setText(String.format("%06X", color().getRGB() & 0xffffff)); writing = false; }
        repaint();
    }
    private JButton swatch(Color c) {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D a = Icons.smooth(g); a.setColor(c); a.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
                a.setColor(isFocusOwner() || getModel().isRollover() ? Theme.TEXT : Theme.EDGE); a.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 8, 8)); a.dispose();
            }
        };
        b.setBorder(null); b.setContentAreaFilled(false); b.setPreferredSize(new Dimension(24, 24)); b.setToolTipText(String.format("%06X", c.getRGB() & 0xffffff)); b.addActionListener(e -> set(c, true)); return b;
    }

    /** A surface where a point is chosen with the mouse or the arrow keys. */
    private abstract class Area extends JComponent {
        private final BiConsumer<Float, Float> choose;
        Area(String name, int width, int height, BiConsumer<Float, Float> choose) {
            this.choose = choose; setPreferredSize(new Dimension(width, height)); setFocusable(true); setToolTipText(name); setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { requestFocusInWindow(); move(e.getX() / (float) getWidth(), e.getY() / (float) getHeight()); }
                @Override public void mouseDragged(MouseEvent e) { move(e.getX() / (float) getWidth(), e.getY() / (float) getHeight()); }
            };
            addMouseListener(mouse); addMouseMotionListener(mouse);
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    int x = e.getKeyCode() == KeyEvent.VK_RIGHT ? 1 : e.getKeyCode() == KeyEvent.VK_LEFT ? -1 : 0, y = e.getKeyCode() == KeyEvent.VK_DOWN ? 1 : e.getKeyCode() == KeyEvent.VK_UP ? -1 : 0;
                    if (x != 0 || y != 0) { Point2D.Float p = at(); move(p.x + x * .02f, p.y + y * .02f); e.consume(); }
                }
            });
            addFocusListener(new FocusListener() { public void focusGained(FocusEvent e) { repaint(); } public void focusLost(FocusEvent e) { repaint(); } });
        }
        private void move(float x, float y) { choose.accept(Math.max(0, Math.min(1, x)), Math.max(0, Math.min(1, y))); changed(true); }
        abstract void fill(Graphics2D g, int w, int h);
        abstract Point2D.Float at();
        abstract Color under();
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); Graphics2D a = Icons.smooth(g); a.clip(new RoundRectangle2D.Double(0, 0, w, h, 8, 8)); fill(a, w, h); a.dispose();
            Graphics2D b = Icons.smooth(g); b.setColor(isFocusOwner() ? Theme.ACCENT : Theme.EDGE); b.draw(new RoundRectangle2D.Double(.5, .5, w - 1, h - 1, 8, 8));
            double r = 7, x = Math.max(r + 1, Math.min(w - r - 1, at().x * w)), y = Math.max(r + 1, Math.min(h - r - 1, at().y * h)); Shape dot = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
            b.setColor(under()); b.fill(dot); b.setStroke(new BasicStroke(3)); b.setColor(new Color(0, 0, 0, 140)); b.draw(dot); b.setStroke(new BasicStroke(1.6f)); b.setColor(Color.WHITE); b.draw(dot); b.dispose();
        }
    }
}
