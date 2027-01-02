package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

/**
 * The bar at the top of the career. Each section opens its first page; the other entries of Brasfoot's old drop-down menus are
 * the tabs of that page. The actions are still the ones of the native buttons and menu items.
 */
public final class Nav extends JPanel {
    static final int HEIGHT = 68;
    /** Native button of a.eg | label | icon | native menu with its pages | key. */
    private static final String[][] SECTIONS = {
        { "", "Elenco", "users", "", "" }, { "HR", "Agenda", "calendar-days", "Hx", "" }, { "afl", "Seleção", "flag", "afi", "" },
        { "HS", "Tabelas", "list-ordered", "", "F5" }, { "HV", "Estádio", "stadium", "", "" }, { "HW", "Juniores", "sprout", "", "F6" }, { "Ib", "Times", "shield", "", "F8" },
        { "Id", "Treino", "dumbbell", "", "" }, { "yY", "Procura", "search", "", "F7" }, { "Ia", "Técnicos", "user-cog", "Hz", "" }, { "HZ", "História", "history", "HA", "" },
        { "*", "Patrocínio", "handshake", "", "" }, { "HX", "Opções", "settings", "Hy", "" }
    };
    /** Entry of a native menu | tab | class of the screen it opens. An entry without a screen is a command. */
    private static final String[][] PAGES = {
        { "Jogos do seu time", "Calendário", "a.L" }, { "Jogos Amistosos", "Amistosos", "a.h" }, { "Central de Empregos", "Empregos", "a.gE" },
        { "Calendário da seleção", "Calendário", "a.L" }, { "Jogos Amistosos Seleção", "Amistosos", "a.d" }, { "Convocar Seleção", "Convocação", "a.aP" }, { "Pedir demissão da seleção", "Pedir demissão", "" },
        { "Ranking de técnicos", "Ranking", "a.gX" }, { "Últimas trocas de técnicos", "Últimas trocas", "a.hC" }, { "Troféus do Técnico", "Troféus", "a.dg" }, { "Adicionar/remover técnicos", "Adicionar ou remover", "a.ip" },
        { "Campeões", "Campeões", "a.R" }, { "Artilheiros", "Artilheiros", "a.o" }, { "Líderes de Assistências", "Assistências", "a.y" }, { "Ranking Clubes", "Clubes", "a.hc" }, { "Ranking Seleções", "Seleções", "a.jv" },
        { "Galeria de Troféus", "Troféus", "a.di" }, { "Time da Rodada", "Time da rodada", "a.iu" }, { "Time do Ano", "Time do ano", "a.iu" }, { "Bola de Ouro", "Bola de Ouro", "a.H" },
        { "Transferências de Jogadores", "Transferências", "a.hC" }, { "Histórico de confrontos", "Confrontos", "a.aL" }
    };
    /** Screens of the sections without a menu. */
    private static final String[][] SINGLE = { { "a.ay", "Tabelas" }, { "a.cl", "Estádio" }, { "a.ds", "Juniores" }, { "a.iA", "Times" }, { "a.iQ", "Treino" }, { "a.gx", "Procura" } };
    /** What the player has just chosen here: the section and, if it has them, the page. */
    private static String chosenSection = "Elenco", chosenPage;
    private static Nav current;

    private final JComponent screen;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final JLabel date = new JLabel();

    /** Built by {@link MainDashboard} for each new career screen. */
    public static Nav install(JComponent screen) { return current = new Nav(screen); }

    private Nav(JComponent screen) {
        this.screen = screen;
        setLayout(new BorderLayout()); setBackground(Theme.BG); setPreferredSize(new Dimension(900, HEIGHT));
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE), BorderFactory.createEmptyBorder(0, 14, 0, 24)));
        JPanel items = new JPanel(new Strip()); items.setOpaque(false);
        for (String[] s : SECTIONS) { Entry e = new Entry(s); entries.put(s[1], e); items.add(e); }
        add(items); Ui.mirror(Ui.<JLabel>field(screen, "Eg"), date); date.setIcon(Icons.of("calendar", 16)); date.setFont(Theme.font(Theme.CONTROL, true)); date.setForeground(Theme.MUTED); date.setIconTextGap(7); add(date, BorderLayout.EAST);
        keys(); refresh();
    }
    private void refresh() {
        for (Map.Entry<String, Entry> e : entries.entrySet()) {
            String field = e.getValue().section[0]; e.getValue().setVisible(field.isEmpty() || field.equals("*") || Ui.<Component>field(screen, field).isVisible());
            e.getValue().setSelected(e.getKey().equals(active()));
        }
        revalidate(); repaint();
    }
    /** Called whenever a page opens or closes. */
    static void sync() { if (current != null) current.refresh(); }
    static int height(JComponent screen) { return current != null && current.screen == screen ? HEIGHT : 0; }
    private static String active() {
        JComponent page = Shell.page();
        if (!Shell.isOpen() || page == null && !"Patrocínio".equals(chosenSection)) return "Elenco";
        String[] place = page == null ? null : place(page);
        return place == null ? chosenSection : place[0];
    }

    // ------------------------------------------------------------------ pages

    /** Section and native entry of a screen, or null when it does not belong to the bar. */
    private static String[] place(JComponent page) {
        Object known = page.getClientProperty("mods.place");
        if (known != null) return (String[]) known;
        String name = page.getClass().getName(); String[] place = null;
        for (String[] s : SINGLE) if (s[0].equals(name)) place = new String[] { s[1], null };
        for (String[] p : PAGES) if (p[2].equals(name) && (place == null || p[0].equals(chosenPage))) place = new String[] { sectionOf(p[0]), p[0] };
        if (place != null && place[0] != null) page.putClientProperty("mods.place", place);
        return place != null && place[0] != null ? place : null;
    }
    /** For a screen that is used by two entries: says which one it is showing. */
    static void at(JComponent page, String nativeText) { page.putClientProperty("mods.place", new String[] { sectionOf(nativeText), nativeText }); }
    private static String sectionOf(String nativeText) { for (String[] s : SECTIONS) if (!s[3].isEmpty()) for (JMenuItem i : items(s)) if (nativeText.equals(i.getText())) return s[1]; return null; }
    private static List<JMenuItem> items(String[] section) {
        List<JMenuItem> all = new ArrayList<>();
        if (current != null && !section[3].isEmpty()) for (Component c : Ui.<JPopupMenu>field(current.screen, section[3]).getComponents()) if (c instanceof JMenuItem) all.add((JMenuItem) c);
        return all;
    }
    private static String[] page(JMenuItem item) { for (String[] p : PAGES) if (p[0].equals(item.getText())) return p; return null; }
    private static String[] section(String name) { for (String[] s : SECTIONS) if (s[1].equals(name)) return s; return null; }

    static String sectionTitle(JComponent page) { String[] p = place(page); return p == null ? "" : p[0]; }
    /** The sibling pages of a screen, or null when it has none. */
    static Ui.Tabs tabs(JComponent page) {
        if (current == null || Shell.page() != null) return null;
        String[] place = place(page);
        if (place == null || place[1] == null) return null;
        Ui.Tabs tabs = Ui.tabs();
        // In the order of PAGES, which puts the most used first.
        for (String[] p : PAGES) for (JMenuItem item : items(section(place[0]))) {
            if (!p[0].equals(item.getText()) || !item.isEnabled()) continue;
            boolean here = item.getText().equals(place[1]), command = p[2].isEmpty(); AbstractButton[] tab = new AbstractButton[1];
            tab[0] = tabs.add(p[1], command ? "door-open" : null, here, () -> { if (here) return; tabs.select(page.getClientProperty("mods.tab") instanceof Integer ? (Integer) page.getClientProperty("mods.tab") : -1); if (command) item.doClick(0); else open(place[0], item); });
            if (here) page.putClientProperty("mods.tab", tabs.getComponentCount() - 1);
            if (item.getAccelerator() != null) tab[0].setToolTipText(p[1] + " (" + KeyEvent.getKeyText(item.getAccelerator().getKeyCode()) + ")");
        }
        return tabs;
    }
    private static void open(String section, JMenuItem item) { Shell.go(() -> { chosenSection = section; chosenPage = item.getText(); item.doClick(0); }); }

    private void choose(String[] s, Entry from) {
        if (s[1].equals("Opções")) { options(s).show(from, 0, HEIGHT - 6); refresh(); return; }
        if (s[1].equals(active())) { refresh(); return; }
        if (!s[3].isEmpty()) {
            for (String[] p : PAGES) for (JMenuItem item : items(s)) if (!p[2].isEmpty() && p[0].equals(item.getText()) && item.isEnabled()) { open(s[1], item); return; }
            refresh(); return;
        }
        Shell.go(() -> {
            chosenSection = s[1]; chosenPage = null;
            if (s[0].equals("*")) SponsorScreens.open(); else if (!s[0].isEmpty()) Ui.<JButton>field(screen, s[0]).doClick(0);
        });
        refresh();
    }
    private JPopupMenu options(String[] s) {
        JPopupMenu menu = new JPopupMenu(); String[] icons = { "save", "settings", "door-open", "log-out", "info" }; int n = 0;
        for (JMenuItem item : items(s)) {
            JMenuItem mine = new JMenuItem(item.getText(), Icons.of(icons[Math.min(n++, icons.length - 1)], 17)); mine.setEnabled(item.isEnabled()); mine.addActionListener(e -> item.doClick(0));
            if (item.getAccelerator() != null) mine.setAccelerator(item.getAccelerator());
            menu.add(mine);
        }
        return menu;
    }

    // ------------------------------------------------------------------ keys

    /** The keys of the career screen, which in Brasfoot only work while the table of players has the focus. */
    private void keys() {
        for (KeyStroke key : screen.getInputMap().allKeys()) {
            if (key.getKeyCode() == KeyEvent.VK_ENTER || key.getKeyCode() == KeyEvent.VK_SPACE) continue;
            screen.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(key, "mods." + key);
            screen.getActionMap().put("mods." + key, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { press(key); } });
        }
    }
    private boolean press(KeyStroke key) {
        Object name = screen.getInputMap().get(key);
        if (name == null || key.getKeyCode() == KeyEvent.VK_ENTER || key.getKeyCode() == KeyEvent.VK_SPACE) return false;
        // The menus say which key opens what; they win over the native bindings, where two of them are swapped.
        for (String[] s : SECTIONS) for (JMenuItem item : items(s)) if (key.equals(item.getAccelerator())) { if (!item.isEnabled()) return true; if (page(item) == null) item.doClick(0); else open(s[1], item); return true; }
        for (String[] s : SECTIONS) if (key.getModifiers() == 0 && s[4].equals(KeyEvent.getKeyText(key.getKeyCode()))) { if (entries.get(s[1]).isVisible()) choose(s, entries.get(s[1])); return true; }
        Action action = screen.getActionMap().get(name);
        if (action != null) Shell.go(() -> { chosenSection = "Elenco"; chosenPage = null; action.actionPerformed(new ActionEvent(screen, ActionEvent.ACTION_PERFORMED, String.valueOf(name))); });
        return action != null;
    }
    /** The same keys, pressed while a page is open. */
    static boolean shortcut(KeyStroke key) { return current != null && current.isShowing() && current.press(key); }

    // ------------------------------------------------------------------ painting

    private final class Entry extends JToggleButton {
        final String[] section;
        Entry(String[] section) {
            super(section[1], Icons.of(section[2], 21)); this.section = section;
            setFont(Theme.font(Theme.BODY, true)); setOpaque(false); setContentAreaFilled(false); setBorder(null); setRolloverEnabled(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (!section[4].isEmpty()) setToolTipText(section[1] + " (" + section[4] + ")");
            addActionListener(e -> choose(section, this));
        }
        @Override public Color getForeground() { return section == null || isSelected() || getModel().isRollover() ? Theme.TEXT : Theme.MUTED; }
        @Override public Dimension getPreferredSize() { return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + 24, HEIGHT - 1); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = Icons.smooth(g); int w = getWidth(), h = getHeight(); FontMetrics m = getFontMetrics(getFont());
            if (getModel().isRollover() && !isSelected()) { a.setColor(Theme.SURFACE); a.fillRoundRect(2, 6, w - 4, h - 12, 10, 10); }
            if (isFocusOwner()) { a.setColor(Theme.ACCENT); a.drawRoundRect(2, 6, w - 5, h - 13, 10, 10); }
            if (isSelected()) { a.setColor(Theme.ACCENT); a.fillRoundRect(10, h - 3, w - 20, 6, 4, 4); }
            a.setColor(getForeground()); Icon i = isSelected() ? Icons.of(section[2], 21, Theme.ACCENT) : getIcon(); i.paintIcon(this, a, (w - i.getIconWidth()) / 2, 13);
            a.dispose(); g.setFont(getFont()); g.setColor(getForeground()); Ui.write(this, g, getText(), (w - m.stringWidth(getText())) / 2, 38 + m.getAscent());
        }
    }
    /** Sections side by side; on a narrow window they get closer instead of disappearing. */
    private static final class Strip implements LayoutManager {
        public void layoutContainer(Container p) {
            int total = 0, shown = 0; for (Component c : p.getComponents()) if (c.isVisible()) { total += c.getPreferredSize().width; shown++; }
            int extra = shown == 0 ? 0 : Math.max(-12, Math.min(10, (p.getWidth() - total) / shown)), x = 0;
            for (Component c : p.getComponents()) if (c.isVisible()) { int w = c.getPreferredSize().width + extra; c.setBounds(x, 0, w, p.getHeight()); x += w; }
        }
        public Dimension preferredLayoutSize(Container p) { return new Dimension(600, HEIGHT); }
        public Dimension minimumLayoutSize(Container p) { return new Dimension(1, HEIGHT); }
        public void addLayoutComponent(String s, Component c) {}
        public void removeLayoutComponent(Component c) {}
    }
}
