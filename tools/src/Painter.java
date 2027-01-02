package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;

/**
 * The window only shows complete screens. While one gives its place to another, the last picture stays: the new one is painted
 * after it has received its data, its focus and its final places. Without this, an empty page, a text that jumps or the screen
 * that was behind would appear for an instant.
 */
class Painter extends RepaintManager {
    /** The longest a picture is kept, in nanoseconds, when there is always something else to be done. */
    private static final long LONGEST = 400_000_000L;
    /** Events that still change a new screen: what it left for later, where the focus goes and the sizes its parts received. */
    private static final int[] UNFINISHED = { InvocationEvent.INVOCATION_DEFAULT, FocusEvent.FOCUS_LOST, FocusEvent.FOCUS_GAINED, ComponentEvent.COMPONENT_RESIZED, ComponentEvent.COMPONENT_MOVED, ComponentEvent.COMPONENT_SHOWN, ComponentEvent.COMPONENT_HIDDEN };
    /** What was asked to be painted and was not yet. */
    private final Set<JComponent> asked = new HashSet<>();
    /** The window that is waiting, or null. */
    JRootPane held;
    private long since;
    private boolean settling;

    /** Called before the first change in the content of the window. */
    static void hold(JFrame window) {
        RepaintManager m = RepaintManager.currentManager((Component) null);
        if (m instanceof Painter && window != null && window.isShowing()) ((Painter) m).keep(window.getRootPane());
    }
    /** Paints everything without waiting for the current action to finish. */
    static void now(Component any) {
        RepaintManager m = RepaintManager.currentManager(any);
        if (m instanceof Painter) ((Painter) m).release();
        m.validateInvalidComponents(); m.paintDirtyRegions();
    }

    private void keep(JRootPane window) {
        if (held != null && held != window) release();
        synchronized (this) {
            held = window; since = System.nanoTime();
            for (Iterator<JComponent> i = asked.iterator(); i.hasNext(); ) { JComponent c = i.next(); if (isHeld(c)) { markCompletelyClean(c); i.remove(); } }
            if (settling) return;
            settling = true;
        }
        EventQueue.invokeLater(this::settle);
    }
    /** Waits for whatever the screens left for later, each time at the end of the queue. */
    private void settle() {
        boolean more = false;
        try {
            validateInvalidComponents();
            EventQueue queue = Toolkit.getDefaultToolkit().getSystemEventQueue();
            if (held != null && System.nanoTime() - since < LONGEST) for (int event : UNFINISHED) more |= queue.peekEvent(event) != null;
        } finally {
            if (more) EventQueue.invokeLater(this::settle); else { synchronized (this) { settling = false; } release(); }
        }
    }
    private void release() {
        JRootPane window; synchronized (this) { window = held; held = null; }
        if (window != null) window.repaint();
    }
    private boolean isHeld(Component c) { return held != null && SwingUtilities.getRootPane(c) == held; }

    @Override public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
        synchronized (this) { if (isHeld(c)) return; asked.add(c); }
        super.addDirtyRegion(c, x, y, w, h);
    }
    @Override public void addDirtyRegion(Window window, int x, int y, int w, int h) { if (!isHeld(window)) super.addDirtyRegion(window, x, y, w, h); }
    /** A list that scrolls while it is being prepared must not move the pixels of the picture that is still there. */
    @Override public Rectangle getDirtyRegion(JComponent c) { return isHeld(c) ? new Rectangle(c.getWidth(), c.getHeight()) : super.getDirtyRegion(c); }
    @Override public void paintDirtyRegions() { synchronized (this) { asked.clear(); } super.paintDirtyRegions(); }
}
