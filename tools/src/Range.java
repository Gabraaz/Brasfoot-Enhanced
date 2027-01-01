package mods;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;

/** Look of Brasfoot's slider with two ends: a track, the chosen part in the accent color and a handle at each end. */
final class Range extends BasicSliderUI {
    private final components.aa range;
    /** The end that follows the mouse and the arrow keys. */
    private boolean upper;
    Range(components.aa range) { super(range); this.range = range; }

    @Override public void installUI(JComponent c) { super.installUI(c); c.setOpaque(false); c.setFocusable(true); c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
    @Override protected Dimension getThumbSize() { return new Dimension(18, 18); }
    private int low() { return xPositionForValue(range.getValue()); }
    private int high() { return xPositionForValue(range.uv()); }
    private void set(int value) { if (upper) range.dP(Math.max(value, range.getValue())); else range.setValue(Math.min(value, range.uv())); slider.repaint(); }
    private void step(int by) { set((upper ? range.uv() : range.getValue()) + by); }
    @Override public void scrollByUnit(int direction) { step(direction > 0 ? 1 : -1); }
    @Override public void scrollByBlock(int direction) { step((direction > 0 ? 1 : -1) * Math.max(1, (slider.getMaximum() - slider.getMinimum()) / 10)); }

    @Override public void paint(Graphics g, JComponent c) {
        recalculateIfInsetsChanged(); recalculateIfOrientationChanged();
        Graphics2D a = Icons.smooth(g); double y = c.getHeight() / 2d; int low = low(), high = high();
        a.setColor(Theme.LINE); a.fill(new RoundRectangle2D.Double(trackRect.x, y - 3, trackRect.width, 6, 6, 6));
        a.setColor(c.isEnabled() ? Theme.ACCENT : Theme.EDGE); a.fill(new RoundRectangle2D.Double(low, y - 3, high - low, 6, 6, 6));
        handle(a, low, y, !upper); handle(a, high, y, upper); a.dispose();
    }
    private void handle(Graphics2D a, int x, double y, boolean moving) {
        a.setColor(slider.isEnabled() ? Theme.TEXT : Theme.FAINT); a.fill(new Ellipse2D.Double(x - 6.5, y - 6.5, 13, 13));
        if (moving && slider.hasFocus()) { a.setColor(Theme.ACCENT); a.setStroke(new BasicStroke(2f)); a.draw(new Ellipse2D.Double(x - 8, y - 8, 16, 16)); }
    }
    @Override protected TrackListener createTrackListener(JSlider s) {
        return new TrackListener() {
            @Override public void mousePressed(MouseEvent e) {
                if (!slider.isEnabled()) return;
                slider.requestFocusInWindow(); upper = e.getX() > (low() + high()) / 2; slider.setValueIsAdjusting(true); set(valueForXPosition(e.getX()));
            }
            @Override public void mouseDragged(MouseEvent e) { if (slider.isEnabled()) set(valueForXPosition(e.getX())); }
            @Override public void mouseReleased(MouseEvent e) { slider.setValueIsAdjusting(false); slider.repaint(); }
            @Override public void mouseMoved(MouseEvent e) {}
        };
    }
}
