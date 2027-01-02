package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/**
 * One of Brasfoot's screens inside the main window: a page under the navigation bar, a card in the middle or the full window.
 * The composer of the screen (see {@link Screens}) says which and fills it.
 */
public final class View {
    enum Kind { PAGE, CARD, FULL }
    /** Brasfoot's own panel, which still owns the data and the listeners. Null for the alerts of the mod. */
    final JComponent screen;
    Kind kind = Kind.PAGE;
    private String title = "";
    private JComponent titleArea, subtitle, body;
    private final List<JComponent> actions = new ArrayList<>(), footer = new ArrayList<>();
    private int width = 440, bodyPad = 24, limit;
    private Runnable closer;
    private AbstractButton enter;
    private Component first;
    int delay;
    Root root;

    View(JComponent screen) { this.screen = screen; }

    // ------------------------------------------------------------------ what a composer says

    /** Everything under the navigation bar. */
    public View page(String title) { kind = Kind.PAGE; this.title = title; return this; }
    /** A small window in the middle, for a question or a short form. Its height follows the content. */
    public View card(String title, int width) { kind = Kind.CARD; this.title = title; this.width = width; return this; }
    /** The whole window, without navigation and without a header: the body paints everything. */
    public View full() { return full(""); }
    /** The whole window, without navigation, under the same header of a page: match day, results, start of a career. */
    public View full(String title) { kind = Kind.FULL; this.title = title; return this; }
    /** Text in muted color beside the title of a page, or under the title of a card. */
    public View subtitle(JComponent c) { subtitle = c; return this; }
    public View subtitle(String s) { return subtitle(kind == Kind.CARD ? Ui.paragraph(s) : Ui.muted(s)); }
    /** Replaces the title by something richer, such as a crest and a name. */
    public View titled(JComponent c) { titleArea = c; return this; }
    /** Brasfoot's own close button: the X and the Esc key press it, so that whatever it does still happens. */
    public View close(Component nativeButton) { closer = nativeButton == null ? null : () -> Ui.click(nativeButton); return this; }
    public View close(Runnable action) { closer = action; return this; }
    /** Buttons at the right end of the header of a page. */
    public View actions(JComponent... c) { for (JComponent x : c) if (x != null) actions.add(x); return this; }
    public View body(JComponent c) { body = c; return this; }
    /** Like {@link #body}, without the margin around it. */
    public View bleed(JComponent c) { body = c; bodyPad = 0; return this; }
    /** For a page that does not need the whole window: its header and its body share this width, in the middle. */
    public View limit(int width) { limit = width; return this; }
    /** Buttons of a card, from left to right; the last one is the main one. */
    public View footer(JComponent... c) { for (JComponent x : c) if (x != null) footer.add(x); return this; }
    /** The button pressed by the Enter key when the focus is not on another one. */
    public View enter(AbstractButton b) { enter = b; return this; }
    /** Who gets the keyboard when the view opens. */
    public View focus(Component c) { first = c; return this; }
    /** Blocks the window at once but only appears after this time: for work that is usually too quick to announce. */
    public View delay(int millis) { delay = millis; return this; }

    /** Whether the navigation bar may leave this view. */
    boolean canLeave() { return closer != null; }
    void leave() { if (closer != null) closer.run(); }

    // ------------------------------------------------------------------ building

    Root build() {
        root = new Root(this);
        if (body == null) body = Ui.panel(new BorderLayout());
        if (kind == Kind.FULL && title.isEmpty() && titleArea == null) { root.add(body); return root; }
        if (kind != Kind.CARD) {
            Ui.Tabs tabs = screen == null || kind == Kind.FULL ? null : Nav.tabs(screen);
            JComponent name = titleArea != null ? titleArea : Ui.title(tabs != null ? Nav.sectionTitle(screen) : title);
            JPanel top = Ui.row(12, name, subtitle == null ? null : Ui.pad(Ui.row(0, subtitle), 6, 4, 0, 0), Ui.fill());
            for (JComponent a : actions) top.add(a);
            if (closer != null) top.add(closeButton());
            JPanel head = Ui.col(0, Ui.height(top, 44));
            if (tabs != null) { head.add(Ui.pad(Ui.row(0, tabs), 2, 0, 0, 0)); head.add(Ui.line()); }
            JPanel page = Ui.panel(new BorderLayout());
            page.add(Ui.pad(head, 14, 24, tabs == null ? 10 : 16, closer == null ? 24 : 18), BorderLayout.NORTH);
            page.add(bodyPad == 0 ? body : Ui.pad(Ui.col(0, Ui.grow(body)), 0, bodyPad, 20, bodyPad));
            root.setLayout(new Middle(limit == 0 ? Integer.MAX_VALUE : limit + 48, true)); root.add(page);
            return root;
        }
        Ui.Card card = new Ui.Card(new BorderLayout(0, 0)); card.edge(Theme.LINE).arc(16);
        JComponent name = titleArea != null ? titleArea : Ui.size(Ui.heading(title), 18, true);
        JPanel head = Ui.col(4, Ui.row(12, Ui.grow(name), closer == null ? null : closeButton()), subtitle);
        card.add(Ui.pad(head, 16, 22, 10, closer == null ? 22 : 12), BorderLayout.NORTH);
        card.add(Ui.pad(Ui.col(0, Ui.grow(body)), 4, 22, footer.isEmpty() ? 22 : 18, 22));
        if (!footer.isEmpty()) { JPanel buttons = Ui.row(10, Ui.fill()); for (JComponent b : footer) buttons.add(b); card.add(Ui.pad(buttons, 0, 22, 20, 22), BorderLayout.SOUTH); }
        root.setLayout(new Middle(width, false));
        root.add(card);
        return root;
    }
    private JButton closeButton() { JButton x = Ui.iconButton(new JButton(), "x", "Fechar (Esc)"); x.addActionListener(e -> leave()); return x; }

    /** Centers a card, which never gets larger than the window, or a page, which is as tall as it. */
    private static final class Middle implements LayoutManager {
        final int width; final boolean page;
        Middle(int width, boolean page) { this.width = width; this.page = page; }
        public void layoutContainer(Container p) {
            if (p.getComponentCount() == 0) return;
            Component c = p.getComponent(0);
            if (page) { int w = Math.min(width, p.getWidth()); c.setBounds((p.getWidth() - w) / 2, 0, w, p.getHeight()); return; }
            int w = Math.min(width, p.getWidth() - 32);
            // Twice, because the height of wrapped texts depends on the width they got.
            for (int i = 0; i < 2; i++) { int h = Math.min(c.getPreferredSize().height, p.getHeight() - 32); c.setBounds((p.getWidth() - w) / 2, (p.getHeight() - h) / 2, w, h); c.validate(); }
        }
        public Dimension preferredLayoutSize(Container p) { return p.getSize(); }
        public Dimension minimumLayoutSize(Container p) { return new Dimension(1, 1); }
        public void addLayoutComponent(String s, Component c) {}
        public void removeLayoutComponent(Component c) {}
    }

    /** What is added to the window. It keeps the mouse and the keyboard away from whatever is behind it. */
    static final class Root extends JPanel {
        final View view;
        boolean waiting;
        private Root(View view) {
            super(new BorderLayout()); this.view = view; setOpaque(view.kind != Kind.CARD); setBackground(Theme.BG);
            setFocusCycleRoot(true); setFocusTraversalPolicy(new LayoutFocusTraversalPolicy()); setFocusable(true);
            if (view.kind != Kind.FULL || view.screen == null) { addMouseListener(new MouseAdapter() {}); addMouseWheelListener(e -> {}); }
            waiting = view.delay > 0;
            if (waiting) { Timer t = new Timer(view.delay, e -> { waiting = false; repaint(); }); t.setRepeats(false); t.start(); }
        }
        @Override public void paint(Graphics g) { if (!waiting) super.paint(g); }
        @Override protected void paintComponent(Graphics g) {
            if (view.kind == Kind.CARD) { g.setColor(new Color(8, 11, 12, 176)); g.fillRect(0, 0, getWidth(), getHeight()); } else super.paintComponent(g);
        }
        void takeFocus() {
            Component c = view.first != null ? view.first : view.enter;
            if (c == null || !c.requestFocusInWindow()) requestFocusInWindow();
        }
        @Override protected boolean processKeyBinding(KeyStroke key, KeyEvent e, int condition, boolean pressed) {
            if (super.processKeyBinding(key, e, condition, pressed)) return true;
            if (condition == WHEN_IN_FOCUSED_WINDOW || !pressed || e.getID() != KeyEvent.KEY_PRESSED) return false;
            Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            // Brasfoot registers the keys of a screen on its panel, which is not in the window any more.
            if (view.screen != null && !(owner instanceof JTextComponent && !e.isControlDown() && e.getKeyCode() != KeyEvent.VK_ENTER && e.getKeyCode() < KeyEvent.VK_F1)) {
                Object name = view.screen.getInputMap(WHEN_FOCUSED).get(key);
                Action action = name == null ? null : view.screen.getActionMap().get(name);
                if (action != null && action.isEnabled()) { action.actionPerformed(new ActionEvent(view.screen, ActionEvent.ACTION_PERFORMED, String.valueOf(name))); return true; }
            }
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE && view.canLeave()) { view.leave(); return true; }
            if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                if (owner instanceof JButton && owner.isEnabled()) { ((JButton) owner).doClick(); return true; }
                if (view.enter != null && view.enter.isEnabled()) { view.enter.doClick(); return true; }
            }
            return view.kind != Kind.FULL && Nav.shortcut(key);
        }
    }
}
