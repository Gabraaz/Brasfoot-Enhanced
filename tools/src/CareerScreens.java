package mods;

import est.InfoArquivoSalvoType;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.TableCellRenderer;

/** The opening screen, the saved careers and the notice while one is saved. What comes after "Novo jogo" is in {@link CareerSetup} and {@link CareerLeagues}. */
final class CareerScreens {
    private CareerScreens() {}
    static void register() {
        Screens.addFrame("a.gq", CareerScreens::opening); Screens.add("a.dN", CareerScreens::saves); Screens.add("a.hz", CareerScreens::saving);
        Screens.add("a.hU", CareerSetup::world); Screens.add("a.bV", CareerSetup::coach);
        Screens.add("a.dG", CareerLeagues::nationals); Screens.add("a.cw", CareerLeagues::states); Screens.add("a.fZ", CareerLeagues::regionals); Screens.add("a.do", CareerLeagues::internationals);
    }

    // ------------------------------------------------------------------ the opening screen

    private static void opening(JFrame window) {
        Rectangle room = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds(); JPanel photo = Ui.stage("inicio", "left", new Left()); Entry first = menu(window, photo);
        window.setContentPane(photo); window.setBackground(Theme.BG); window.getRootPane().setBackground(Theme.BG);
        // Brasfoot shrinks the window to the size of its old picture after this; the minimum keeps it large until it is on the screen.
        window.setMinimumSize(room.getSize());
        window.addWindowListener(new WindowAdapter() { @Override public void windowOpened(WindowEvent e) { window.setMinimumSize(null); window.setBounds(room); first.requestFocusInWindow(); } });
        photo.setSize(room.getSize()); photo.paint(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics()); // The picture is ready before the window is.
    }
    /** Returns the first line, which gets the keyboard. */
    private static Entry menu(JFrame window, JPanel photo) {
        JLabel fresh = Ui.field(window, "aft"), saved = Ui.field(window, "afx"), editor = Ui.field(window, "afs"), register = Ui.field(window, "afu"), leave = Ui.field(window, "afw"), unregistered = Ui.field(window, "uh");
        HEADS.clear(); List<File> files = files(); List<Entry> menu = new ArrayList<>();
        if (!files.isEmpty()) { String name = name(files.get(0)); menu.add(new Entry("Continuar", summary(name), "play", true, e -> resume(window, e, name))); }
        menu.add(new Entry("Novo jogo", null, "ball", files.isEmpty(), e -> Ui.click(fresh)));
        // A career may have been deleted there.
        menu.add(new Entry("Jogos salvos", null, "folder-open", false, e -> { Ui.click(saved); if (window.isShowing() && !files().equals(files)) menu(window, photo).requestFocusInWindow(); }));
        menu.add(new Entry("Editor", null, "square-pen", false, e -> Ui.click(editor)));
        if (register.isVisible()) menu.add(new Entry("Registrar jogo", null, "badge-check", false, e -> Ui.click(register)));
        menu.add(new Entry("Sair", null, "log-out", false, e -> Ui.click(leave))); arrows(menu);

        JPanel list = Ui.col(4); for (Entry e : menu) { list.add(e); if (e.lead) list.add(Ui.space(1, 10)); }
        JLabel name = new JLabel("Brasfoot"), edition = Ui.color(Ui.size(Ui.heading("Enhanced"), Theme.NUMBER, true), Theme.ACCENT); name.setFont(new Font("Segoe UI Black", Font.PLAIN, 72)); name.setForeground(Theme.TEXT);
        Ui.size(Ui.muted(unregistered), Theme.BODY, false); unregistered.setHorizontalAlignment(SwingConstants.LEFT);
        fresh.getParent().setVisible(false); // The old panel, whose labels became the lines above.
        photo.removeAll(); photo.add(Ui.col(0, Ui.grow(Ui.space(1, 1)), name, Ui.pad(Ui.row(0, edition), 0, 5, 0, 0), 44, list, Ui.grow(Ui.space(1, 1), 1.2), unregistered)); photo.revalidate(); photo.repaint();
        return menu.get(0);
    }
    /** The menu stands over the dark wall of the photo, whatever the size of the window. */
    private static final class Left extends BorderLayout {
        @Override public void layoutContainer(Container p) { int x = Math.max(48, p.getWidth() * 7 / 100), y = Math.max(24, p.getHeight() / 24); for (Component c : p.getComponents()) c.setBounds(x, y, Math.min(400, p.getWidth() - 2 * x), p.getHeight() - 2 * y); }
    }
    /** Opens the career as the list of saved games does (a.dR), without going through the list. */
    private static void resume(JFrame window, Entry entry, String save) {
        entry.note("Abrindo o jogo, aguarde"); entry.setEnabled(false); entry.paintImmediately(0, 0, entry.getWidth(), entry.getHeight());
        EventQueue.invokeLater(() -> { best.n.b(window); best.n.g("Metal"); c.a.c(save, false); if (window.isShowing()) { entry.setEnabled(true); entry.note("Não foi possível abrir " + save); } });
    }
    private static void arrows(List<Entry> menu) {
        for (int i = 0; i < menu.size(); i++) for (boolean down : new boolean[] { true, false }) {
            Entry next = menu.get((i + (down ? 1 : menu.size() - 1)) % menu.size()); String key = down ? "DOWN" : "UP";
            menu.get(i).getInputMap().put(KeyStroke.getKeyStroke(key), key);
            menu.get(i).getActionMap().put(key, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { next.requestFocusInWindow(); } });
        }
    }
    /** One line of the opening menu. The first one stands out and says what it opens. */
    private static final class Entry extends JButton {
        final boolean lead; private String note;
        Entry(String text, String note, String icon, boolean lead, java.util.function.Consumer<Entry> action) {
            super(text); addActionListener(e -> action.accept(this)); this.lead = lead; this.note = note; setIcon(Icons.of(icon, 22)); setFont(Theme.font(Theme.HEADING, true)); setForeground(lead ? Theme.ON_ACCENT : Theme.TEXT);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false); setRolloverEnabled(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setPreferredSize(new Dimension(360, lead ? 68 : 48));
        }
        void note(String text) { note = text; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); boolean over = getModel().isRollover() || isFocusOwner(); Graphics2D ink = Icons.smooth(g); RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 14, 14);
            if (lead) { ink.setColor(getModel().isPressed() ? Theme.ACCENT_PRESSED : over ? Theme.ACCENT_HOVER : Theme.ACCENT); ink.fill(shape); } else if (over) { ink.setColor(Theme.tint(Theme.TEXT, getModel().isPressed() ? 44 : 26)); ink.fill(shape); }
            if (isFocusOwner()) { ink.setColor(lead ? Theme.TEXT : Theme.ACCENT); ink.setStroke(new BasicStroke(1.5f)); ink.draw(shape); }
            ink.dispose(); getIcon().paintIcon(this, g, 18, (h - 22) / 2);
            g.setFont(getFont()); FontMetrics m = g.getFontMetrics(); g.setColor(getForeground()); int base = (h + m.getAscent() - m.getDescent()) / 2;
            Ui.write(this, g, getText(), 56, note == null ? base : base - 11);
            if (note != null) { g.setFont(Theme.font(Theme.BODY, false)); Ui.write(this, g, Ui.shorten(g.getFontMetrics(), note, w - 72), 56, base + 11); }
        }
    }

    // ------------------------------------------------------------------ saved careers

    private static final Map<String, InfoArquivoSalvoType> HEADS = new HashMap<>();
    /** The saved careers, the most recent first. */
    private static List<File> files() {
        File[] all = new File(System.getProperty("user.dir"), "sav").listFiles((folder, name) -> name.toLowerCase(Locale.ROOT).endsWith(".s22"));
        List<File> files = new ArrayList<>(all == null ? Collections.emptyList() : Arrays.asList(all)); files.sort(Comparator.comparingLong(File::lastModified).reversed()); return files;
    }
    private static String name(File save) { return save.getName().substring(0, save.getName().lastIndexOf('.')); }
    private static File file(String save, String kind) { return new File(System.getProperty("user.dir"), "sav/" + save + kind); }
    /** What Brasfoot wrote beside the career: season, club, coach and next match. Null when it is missing. */
    private static InfoArquivoSalvoType head(String save) { return HEADS.computeIfAbsent(save, k -> file(k, ".info").isFile() ? c.a.af(k) : null); }
    private static String summary(String save) { InfoArquivoSalvoType i = head(save); return i == null ? save : i.getN() + ", temporada " + i.getA(); }

    private static void saves(JComponent s, View v) {
        HEADS.clear(); JTable table = Ui.field(s, "GQ"); JButton open = Ui.primary(Ui.<JButton>field(s, "vb"), "Abrir", "folder-open"), cancel = Ui.secondary(Ui.<JButton>field(s, "vc"), "Voltar", null), delete = Ui.quiet(Ui.<JButton>field(s, "GP"), "Excluir", "trash-2");
        table.setTableHeader(null); Tables.rows(table, 62); Tables.layout(table).grow(0, "", 300, null).with(new Save()).apply();
        Runnable state = () -> { boolean any = table.getSelectedRow() >= 0; open.setEnabled(any); delete.setEnabled(any); }; table.getSelectionModel().addListSelectionListener(e -> state.run()); table.addPropertyChangeListener("model", e -> SwingUtilities.invokeLater(state)); state.run();
        table.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && table.rowAtPoint(e.getPoint()) >= 0) open.doClick(0); } });
        // Enter belongs to the button of the card, not to the next row.
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ENTER"), "none");
        table.getInputMap().put(KeyStroke.getKeyStroke("DELETE"), "delete"); table.getActionMap().put("delete", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { if (delete.isEnabled()) delete.doClick(0); } });
        // Brasfoot writes here when it starts to read the career.
        Ui.<JLabel>field(s, "yA").addPropertyChangeListener("text", e -> { if (String.valueOf(e.getNewValue()).startsWith("carregando")) { open.setText("Abrindo"); open.setEnabled(false); delete.setEnabled(false); cancel.setEnabled(false); } });
        v.card("Jogos salvos", 680).close(cancel).body(Ui.height(Ui.sheet(Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(s, "ut"), table), Ui.empty("folder-open", "Nenhum jogo salvo", "Comece um novo jogo. Ele aparece aqui depois de salvo."))), 62 * Math.max(3, Math.min(6, table.getRowCount())))).footer(delete, cancel, open).enter(open).focus(table);
    }
    /** A saved career: its season, its name, who plays and when it was saved. */
    private static final class Save extends JComponent implements TableCellRenderer, Tables.Custom {
        private final Map<String, String> dates = new HashMap<>(); private String save; private Color back;
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { save = String.valueOf(value); back = Tables.rowColor(table, row, selected); return this; }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); g.setColor(back); g.fillRect(0, 0, w, h); InfoArquivoSalvoType i = head(save);
            String when = dates.computeIfAbsent(save, k -> new SimpleDateFormat("dd/MM/yyyy 'às' HH:mm").format(new Date(file(k, ".s22").lastModified())));
            g.setFont(Theme.font(Theme.SECTION, true)); g.setColor(Theme.ACCENT); Ui.write(this, g, i == null ? "-" : String.valueOf(i.getA()), 16, h / 2 + 7);
            g.setFont(Theme.font(Theme.CAPTION, false)); g.setColor(Theme.MUTED); int side = g.getFontMetrics().stringWidth(when), room = w - side - 16 - 24 - 82; Ui.write(this, g, when, w - side - 16, h / 2 - 5);
            g.setFont(Theme.font(Theme.HEADING, true)); g.setColor(Theme.TEXT); Ui.write(this, g, Ui.shorten(g.getFontMetrics(), i == null ? save : i.getN() + ", " + i.getTc(), room), 82, h / 2 - 5);
            g.setFont(Theme.font(Theme.BODY, false)); g.setColor(Theme.MUTED); Ui.write(this, g, Ui.shorten(g.getFontMetrics(), "Arquivo " + save + next(i), w - 82 - 16), 82, h / 2 + 17);
        }
    }

    /** Brasfoot writes "F - Santos - Paulista - 6ª rodada", where F is away and C at home. */
    private static String next(InfoArquivoSalvoType i) {
        String game = i == null || i.getI() == null ? "" : Ui.plain(i.getI()).trim(); if (game.isEmpty()) return "";
        return ". Próximo jogo: " + game.replaceFirst("^F - ", "fora contra ").replaceFirst("^C - ", "em casa contra ").replace(" - ", ", ");
    }

    /** Shown while a career is written or read. It closes by itself. */
    private static void saving(JComponent s, View v) {
        JProgressBar bar = Ui.field(s, "Hf"); bar.setForeground(Theme.ACCENT); bar.setBackground(Theme.RAISED); bar.setBorder(null); bar.setPreferredSize(null);
        JLabel text = Ui.muted(Ui.<JLabel>field(s, "ug")); boolean reading = text.getText().startsWith("Carregando"); text.setHorizontalAlignment(SwingConstants.LEFT); text.setText("Pode demorar alguns segundos.");
        v.card(reading ? "Abrindo o jogo" : "Salvando o jogo", 400).body(Ui.col(14, text, Ui.height(bar, 6)));
    }
}
