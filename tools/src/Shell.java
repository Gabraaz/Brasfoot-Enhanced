package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import javax.swing.*;

/**
 * Keeps the whole game in one window. Brasfoot opens every screen as a separate modal dialog; PatchTransfers sends those calls
 * here, where the dialog is never shown: its content becomes a {@link View} of the main window, and the caller waits as before.
 */
public final class Shell {
    private static final class Entry {
        final JDialog dialog; final View view; final JFrame host; final Component focus; final CountDownLatch closed = new CountDownLatch(1);
        SecondaryLoop loop; boolean done; JComponent behind;
        Entry(JDialog dialog, View view, JFrame host) { this.dialog = dialog; this.view = view; this.host = host; focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner(); }
    }
    /** From the bottom to the top. Only touched by the event thread. */
    private static final List<Entry> OPEN = new ArrayList<>();
    private static final Map<JFrame, JComponent> SCREENS = new WeakHashMap<>();
    /** The page that was just left, still painted until the next one is ready. */
    private static View.Root ghost;
    private static boolean leaving;
    private Shell() {}

    // ------------------------------------------------------------------ Brasfoot's calls (see PatchTransfers)

    public static void setVisible(JDialog dialog, boolean visible) {
        if (!visible) { dispose(dialog); return; }
        show(dialog, null);
    }
    public static void dispose(JDialog dialog) {
        onEventThread(() -> { for (int i = OPEN.size() - 1; i >= 0; i--) if (OPEN.get(i).dialog == dialog) { close(OPEN.get(i)); break; } });
        dialog.dispose();
    }
    /** The size comes from the content; a real pack() would create a window that is never used. */
    public static void pack(JDialog dialog) {}
    /** Brasfoot changes the screen of its window by replacing the content: the new one fills it. */
    public static void showScreen(JFrame frame, Component holder, Object constraint) {
        JComponent screen = holder instanceof Container && ((Container) holder).getComponentCount() == 1 && !holder.getClass().getName().startsWith("a.") ? (JComponent) ((Container) holder).getComponent(0) : (JComponent) holder;
        while (screen instanceof JScrollPane || screen instanceof JViewport) screen = (JComponent) (screen instanceof JScrollPane ? ((JScrollPane) screen).getViewport().getView() : ((JViewport) screen).getView());
        if (screen.getClass().getName().startsWith("components.") && screen.getComponentCount() == 1) screen = (JComponent) screen.getComponent(0);
        SCREENS.put(frame, screen);
        frame.getContentPane().setBackground(Theme.BG);
        if (screen.getClass().getName().equals("a.eg")) { screen.setPreferredSize(null); frame.add(screen, constraint); }
        else {
            View view = Screens.compose(screen); view.kind = View.Kind.FULL; View.Root root = view.build(); frame.add(root, constraint);
            // Without a focus inside it, the Enter and Esc keys would do nothing until the first click.
            EventQueue.invokeLater(() -> { if (root.isShowing() && OPEN.isEmpty()) root.takeFocus(); });
        }
        // Something may still be open above the screen that has just changed.
        for (Entry e : OPEN) if (e.host == frame) { place(frame, e.view.root); if (e.behind != null) { e.behind = screen; screen.setEnabled(false); } }
    }
    public static int showConfirmDialog(Component parent, Object message, String title, int options) {
        String[] names = options == JOptionPane.OK_CANCEL_OPTION ? new String[] { "OK", "Cancelar" } : options == JOptionPane.YES_NO_CANCEL_OPTION ? new String[] { "Sim", "Não", "Cancelar" } : new String[] { "Sim", "Não" };
        int chosen = ask(title == null || title.trim().isEmpty() ? "Confirmar" : title, String.valueOf(message), "circle-question-mark", Theme.ACCENT, names);
        return chosen == 1 && options == JOptionPane.OK_CANCEL_OPTION ? JOptionPane.CANCEL_OPTION : chosen;
    }
    public static void showMessageDialog(Component parent, Object message, String title, int type) {
        // Two old messages still give the limits of other versions of the game.
        message = String.valueOf(message).replaceFirst("Limite de 3[02] jogadores", "Limite de 35 jogadores");
        // Brasfoot announces a purchase with the same warning of a refusal.
        boolean good = String.valueOf(message).endsWith("realizada"), bad = type == JOptionPane.ERROR_MESSAGE, care = type == JOptionPane.WARNING_MESSAGE;
        ask(title == null || title.trim().isEmpty() ? bad || care ? "Atenção" : "Aviso" : title, String.valueOf(message), good ? "circle-check" : bad ? "circle-alert" : care ? "triangle-alert" : "info", good ? Theme.ACCENT : bad ? Theme.DANGER : care ? Theme.WARNING : Theme.INFO, "OK");
    }
    public static Color showColorDialog(Component parent, String title, Color current) {
        ColorPicker chooser = new ColorPicker(current == null ? Color.WHITE : current); boolean[] chosen = { false };
        JButton cancel = Ui.quiet(new JButton(), "Cancelar", null), ok = Ui.primary(new JButton(), "Usar esta cor", null);
        View view = new View(null).card(title == null || title.isEmpty() ? "Escolha uma cor" : title, 560).body(chooser).footer(cancel, ok).enter(ok); Object key = view;
        cancel.addActionListener(e -> close(key)); ok.addActionListener(e -> { chosen[0] = true; close(key); }); view.close(() -> close(key));
        show(null, view); return chosen[0] ? chooser.color() : null;
    }

    // ------------------------------------------------------------------ for the screens of the mod

    /** A question with its answers in order; the first one is the main one. Returns its index, or -1 when it was closed without an answer. */
    public static int ask(String title, String message, String icon, Color tone, String... answers) {
        int[] chosen = { -1 };
        View view = new View(null); Object key = view; JButton[] buttons = new JButton[answers.length]; boolean loss = tone == Theme.DANGER && answers.length > 1;
        for (int i = 0; i < answers.length; i++) { int n = i; buttons[i] = i > 0 ? Ui.secondary(new JButton(), answers[i], null) : loss ? Ui.danger(new JButton(), answers[i], null) : Ui.primary(new JButton(), answers[i], null); buttons[i].addActionListener(e -> { chosen[0] = n; close(key); }); Ui.width(buttons[i], Math.max(96, buttons[i].getPreferredSize().width)); }
        JPanel text = Ui.row(14, Ui.align(new JLabel(Icons.of(icon, 26, tone)), "start"), Ui.grow(Ui.color(Ui.paragraph(Ui.plain(message)).hint(360), Theme.TEXT)));
        view.card(title, 460).body(Ui.pad(text, 2, 0, 4, 0)).enter(buttons[0]).close(() -> close(key));
        for (int i = answers.length - 1; i >= 0; i--) view.footer(buttons[i]);
        show(null, view); return chosen[0];
    }
    public static void tell(String title, String message) { ask(title, message, "info", Theme.INFO, "OK"); }
    /** Opens a view that does not come from a native dialog and waits until it is closed with {@link #close(Object)}. */
    public static void open(View view) { show(null, view); }
    /** Closes what was opened with that view. */
    public static void close(Object view) { onEventThread(() -> { for (int i = OPEN.size() - 1; i >= 0; i--) if (OPEN.get(i).view == view) { close(OPEN.get(i)); return; } }); }
    public static boolean isOpen() { return !OPEN.isEmpty(); }
    /** What is open above the screen of the window, from the bottom to the top. */
    static List<View> views() { List<View> all = new ArrayList<>(); for (Entry e : OPEN) all.add(e.view); return all; }
    /** The native screen of the page in front, or the one of the window. */
    static JComponent front() { for (int i = OPEN.size() - 1; i >= 0; i--) if (OPEN.get(i).view.screen != null) return OPEN.get(i).view.screen; JFrame f = host(); return f == null ? null : SCREENS.get(f); }
    /** The main screen of the career, or null while there is none. */
    static JComponent career() { JComponent s = screen(best.S.db()); return s != null && s.getClass().getName().equals("a.eg") ? s : null; }
    /** Brasfoot's panel that fills this window, below whatever is open. */
    static JComponent screen(JFrame window) { return window == null ? null : SCREENS.get(window); }
    static JComponent page() { for (Entry e : OPEN) if (e.view.kind == View.Kind.PAGE) return e.view.screen; return null; }

    /**
     * Leaves the open pages, as their own close buttons would, and only then runs the action. Each page is a call of Brasfoot
     * that is still waiting, so the action has to start after all of them have returned.
     */
    static void go(Runnable action) {
        if (OPEN.isEmpty()) { action.run(); Nav.sync(); return; }
        for (Entry e : OPEN) if (!e.view.canLeave()) return; // Brasfoot is waiting for an answer there.
        leaving = true;
        try { for (int i = OPEN.size() - 1; i >= 0; i--) if (i < OPEN.size()) OPEN.get(i).view.leave(); } finally { leaving = false; }
        if (!OPEN.isEmpty()) { dropGhost(); return; }
        EventQueue.invokeLater(() -> { try { action.run(); } finally { if (OPEN.isEmpty()) { dropGhost(); Nav.sync(); focusScreen(host()); } } });
    }

    // ------------------------------------------------------------------ opening and closing

    private static void show(JDialog dialog, View ready) {
        if (SwingUtilities.isEventDispatchThread()) {
            for (Entry e : OPEN) if (dialog != null && e.dialog == dialog) return;
            Entry entry = open(dialog, ready);
            if (entry == null) { alone(dialog); return; }
            entry.loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
            if (!entry.done) entry.loop.enter();
            return;
        }
        // Brasfoot's timers also open screens, from their own threads.
        Entry[] entry = new Entry[1];
        onEventThread(() -> { entry[0] = open(dialog, ready); if (entry[0] == null) alone(dialog); });
        try { if (entry[0] != null) entry[0].closed.await(); } catch (InterruptedException stop) { Thread.currentThread().interrupt(); }
    }
    /** Without any window of the game on the screen there is no place for a view: the dialog opens as Brasfoot wanted. */
    private static void alone(JDialog dialog) { if (dialog != null) { dialog.getContentPane().setBackground(Theme.BG); dialog.setVisible(true); } }

    private static Entry open(JDialog dialog, View ready) {
        JFrame host = host();
        if (host == null) return null;
        JComponent screen = dialog == null ? null : content(dialog);
        View view = ready != null ? ready : Screens.compose(screen, dialog.getSize());
        if (ready == null) GameSpeed.beforeShow(view);
        Entry entry = new Entry(dialog, view, host);
        entry.behind = OPEN.isEmpty() ? SCREENS.get(host) : null;
        // The shortcuts of the screen behind would still work: a disabled panel ignores them and looks the same.
        if (entry.behind != null) entry.behind.setEnabled(false);
        JLayeredPane layers = host.getLayeredPane(); watch(host);
        View.Root root = view.build();
        layers.add(root, JLayeredPane.PALETTE_LAYER, 0); place(host, root); root.validate();
        OPEN.add(entry); dropGhost(); Nav.sync(); layers.repaint(root.getX(), root.getY(), root.getWidth(), root.getHeight());
        root.takeFocus();
        return entry;
    }
    private static JComponent content(JDialog dialog) {
        Component c = dialog.getContentPane().getComponentCount() == 0 ? new JPanel() : dialog.getContentPane().getComponent(0);
        while (c instanceof JScrollPane && c.getClass() == JScrollPane.class) c = ((JScrollPane) c).getViewport().getView();
        return (JComponent) c;
    }
    private static void close(Entry entry) {
        if (entry.done) return;
        entry.done = true;
        int at = OPEN.indexOf(entry); OPEN.remove(entry);
        View.Root root = entry.view.root;
        if (leaving && at == OPEN.size() && ghost == null && entry.view.kind != View.Kind.CARD) ghost = root; else drop(root);
        if (entry.behind != null) entry.behind.setEnabled(true);
        if (entry.loop != null) entry.loop.exit();
        entry.closed.countDown();
        if (!leaving) { Nav.sync(); if (OPEN.isEmpty()) { if (entry.focus == null || !entry.focus.isShowing() || !entry.focus.requestFocusInWindow()) focusScreen(entry.host); } else if (entry.focus == null || !entry.focus.isShowing() || !entry.focus.requestFocusInWindow()) OPEN.get(OPEN.size() - 1).view.root.takeFocus(); }
    }
    private static void drop(Component root) { Container p = root.getParent(); if (p != null) { Rectangle r = root.getBounds(); p.remove(root); p.repaint(r.x, r.y, r.width, r.height); } }
    private static void dropGhost() { if (ghost != null) { View.Root old = ghost; ghost = null; drop(old); } }
    private static void focusScreen(JFrame host) { JComponent s = host == null ? null : SCREENS.get(host); if (s == null) return; if (s.getClass().getName().equals("a.eg")) Ui.<JTable>field(s, "Iy").requestFocusInWindow(); else s.requestFocusInWindow(); }

    // ------------------------------------------------------------------ the window

    /** The career or editor window in front; while none exists, the opening screen. */
    static JFrame host() {
        JFrame found = null; int top = -1;
        for (Frame f : Frame.getFrames()) {
            if (!(f instanceof JFrame) || !f.isShowing()) continue;
            String name = f.getClass().getName(); int rank = f == best.S.db() ? 3 : name.equals("d.n") ? 2 : name.equals("a.gq") ? 1 : 0;
            if (rank > top) { top = rank; found = (JFrame) f; }
        }
        return found;
    }
    private static void watch(JFrame host) {
        JRootPane pane = host.getRootPane();
        if (pane.getClientProperty("mods.watched") != null) return;
        pane.putClientProperty("mods.watched", true);
        host.getLayeredPane().addComponentListener(new ComponentAdapter() { @Override public void componentResized(ComponentEvent e) { for (Component c : host.getLayeredPane().getComponents()) if (c instanceof View.Root) { place(host, (View.Root) c); c.validate(); } } });
    }
    private static void place(JFrame host, View.Root root) {
        JLayeredPane layers = host.getLayeredPane(); int w = layers.getWidth(), h = layers.getHeight();
        if (w <= 0 || h <= 0) { host.validate(); w = host.getRootPane().getWidth(); h = host.getRootPane().getHeight(); }
        int top = root.view.kind == View.Kind.PAGE ? Nav.height(SCREENS.get(host)) : 0;
        root.setBounds(0, top, w, h - top);
    }
    private static void onEventThread(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) { task.run(); return; }
        try { SwingUtilities.invokeAndWait(task); } catch (InterruptedException stop) { Thread.currentThread().interrupt(); } catch (java.lang.reflect.InvocationTargetException e) { throw new IllegalStateException(e.getCause()); }
    }
}
