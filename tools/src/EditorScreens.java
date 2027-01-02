package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.function.*;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.text.JTextComponent;

/** Brasfoot's team editor: its window (see {@link EditorWindow}) and the cards that it opens. */
final class EditorScreens {
    private EditorScreens() {}

    static void register() {
        Screens.addFrame("d.n", frame -> new EditorWindow((d.n) frame).compose());
        Screens.add("d.f", EditorScreens::player); Screens.add("d.ac", EditorScreens::team); Screens.add("d.ai", EditorScreens::transfer);
    }

    // ------------------------------------------------------------------ one player

    private static void player(JComponent s, View v) {
        d.n editor = best.n.da(); boolean creating = editor.wM(); e.g player = creating ? null : editor.wL(); e.t team = editor.wI();
        JTextField name = Ui.input(Ui.<JTextField>field(s, "uf"));
        JComboBox<?> position = combo(s, "Nq"), side = combo(s, "Qx"), country = combo(s, "ue"), first = combo(s, "Qv"), second = combo(s, "Qw");
        JSlider age = Ui.field(s, "Us"); JCheckBox star = Ui.option(Ui.field(s, "Qs"), "Estrela"), world = Ui.option(Ui.field(s, "Qt"), "Top Mundial"), more = Ui.field(s, "Ul");
        JButton ok = Ui.field(s, "Fu"), cancel = Ui.field(s, "uC");

        // Brasfoot's slider stops at the usual ages and would silently change the age of whoever is out of them.
        if (player != null && player.getIdade() != age.getValue()) { age.setMinimum(Math.min(age.getMinimum(), player.getIdade())); age.setMaximum(Math.max(age.getMaximum(), player.getIdade())); age.setValue(player.getIdade()); }
        age.setOpaque(false); age.setPreferredSize(null); age.setFocusable(true); Ui.height(age, 36);
        country.setRenderer(new Countries());
        side.setRenderer(new DefaultListCellRenderer() { @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) { int n = Arrays.asList(best.aq.rK).indexOf(value); return super.getListCellRendererComponent(list, n < 0 ? value : best.aq.rL[n], index, selected, focused); } });
        boolean top = team.getReputacao() >= 4; world.setEnabled(top || world.isSelected());
        world.setToolTipText(top ? "Entre os melhores do mundo" : "Só para times de reputação " + best.aq.pZ[4] + " ou " + best.aq.pZ[5]);

        Field called = new Field("Nome", "de 2 a 30 letras", name);
        JPanel marks = Ui.row(20, star, world, Ui.fill(), top ? null : Ui.muted("Top Mundial pede reputação " + best.aq.pZ[4]));
        JPanel fields = Ui.col(14, called, Ui.grid(2, 16, 14, Ui.labeled("Posição", position), Ui.labeled("Lado", side), Ui.labeled("Característica 1", first), Ui.labeled("Característica 2", second),
            Ui.labeled("País", country), Ui.labeled("Idade", Ui.row(4, Ui.strong(Ui.<JLabel>field(s, "Up")), Ui.muted("anos")), age)), marks);
        if (creating) { more.setToolTipText("Depois de gravar, abre a ficha de outro jogador"); fields.add(Ui.line()); fields.add(Ui.option(more, "Continuar adicionando")); }

        guard(ok, () -> {
            tidy(name); int size = name.getText().length();
            return called.accept(size >= 2 && size <= 30, size < 2 ? "Escreva pelo menos 2 letras" : "No máximo 30 letras");
        });
        // Brasfoot puts its own Enter and Esc on every control: they skip the check, and in a list they would leave the card.
        Action save = new AbstractAction() { @Override public void actionPerformed(ActionEvent x) { ok.doClick(0); } };
        for (JComponent x : new JComponent[] { s, name, position, side, country, first, second, age, star, world, more }) {
            if (x instanceof JComboBox) { x.getInputMap().remove(KeyStroke.getKeyStroke("ENTER")); x.getInputMap().remove(KeyStroke.getKeyStroke("ESCAPE")); } else x.getActionMap().put("st", save);
        }
        v.card(creating ? "Novo jogador" : "Editar jogador", 560).subtitle((editor.wK() ? "Elenco principal do " : "Juniores do ") + team.getNome()).close(cancel).body(fields)
            .footer(Ui.quiet(cancel, "Cancelar", null), Ui.primary(ok, creating ? "Criar jogador" : "Salvar", "check")).enter(ok).focus(name);
    }

    // ------------------------------------------------------------------ one team

    private static void team(JComponent s, View v) {
        d.n editor = best.n.da(); boolean creating = editor.wN(); e.t team = creating ? null : editor.wI();
        JTextField name = Ui.input(Ui.<JTextField>field(s, "uf")), coach = Ui.input(Ui.<JTextField>field(s, "Vy")), ground = Ui.input(Ui.<JTextField>field(s, "Vx")), seats = Ui.input(Ui.<JTextField>field(s, "Vz")), file = Ui.input(Ui.<JTextField>field(s, "IA")); if (!creating) file.setDisabledTextColor(Theme.MUTED);
        JComboBox<?> country = combo(s, "ue"), from = combo(s, "Vw"), state = combo(s, "Vt"), level = combo(s, "Vu"), fame = combo(s, "Vv");
        JLabel text = Ui.field(s, "VE"), back = Ui.field(s, "VD"); JButton ok = Ui.field(s, "Fu"), cancel = Ui.field(s, "uC");
        country.setRenderer(new Countries()); from.setRenderer(new Countries());
        sample(text, "Cor do texto", team == null ? Color.BLACK : team.getCorT()); sample(back, "Cor de fundo", team == null ? Color.WHITE : team.getCorF());

        int least = creating ? 2 : 3, most = creating ? 30 : 49, letters = creating ? 25 : 29;
        Field called = new Field("Nome", "de " + least + " a " + letters + " letras", name), led = new Field("Técnico", "de " + least + " a " + most + " letras", coach), home = new Field("Estádio", "de " + least + " a " + most + " letras", ground),
            places = new Field("Capacidade", "de 1.000 a 120.000 lugares", seats), stored = new Field("Nome do arquivo", creating ? "escudo e camisas usam este nome" : "não muda", file);
        JPanel where = Ui.labeled("Estado", state);
        Runnable national = () -> where.setVisible(best.n.H(country.getSelectedIndex()) == 29); country.addActionListener(x -> national.run()); national.run();

        JLabel shown = Ui.size(Ui.heading(""), Theme.SECTION, true), warning = Ui.icon(Ui.color(Ui.muted("Essas duas cores são parecidas: o nome fica difícil de ler"), Theme.WARNING), "triangle-alert", 15);
        JPanel band = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) { Graphics2D ink = Icons.smooth(g); ink.setColor(back.getBackground()); ink.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12)); ink.setColor(Theme.LINE); ink.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 12, 12)); ink.dispose(); }
        };
        band.setOpaque(false); band.add(Ui.pad(Ui.row(12, team == null ? null : new JLabel(EditorWindow.crest(team, 36)), Ui.grow(shown)), 0, 16, 0, 16)); Ui.height(band, 56);
        Runnable preview = () -> {
            shown.setText(name.getText().trim().isEmpty() ? "Nome do time" : name.getText()); shown.setForeground(Theme.data(text.getBackground()));
            warning.setVisible(Theme.contrast(text.getBackground(), back.getBackground()) < 3); band.repaint();
        };
        Ui.typed(name, preview); for (JLabel x : new JLabel[] { text, back }) x.addPropertyChangeListener("background", ev -> preview.run()); preview.run();

        // The files that come with the game are called "name_country": a new one starts the same way.
        boolean[] own = { false }, writing = { false };
        if (creating) {
            Runnable suggest = () -> { if (own[0]) return; String base = Ui.simple(name.getText()).replaceAll("[^a-z0-9]", ""); writing[0] = true; file.setText(base.isEmpty() ? "" : base.substring(0, Math.min(25, base.length())) + "_" + Ui.simple(best.ac.valueOf("P" + best.n.H(country.getSelectedIndex())).jA())); writing[0] = false; };
            Ui.typed(name, suggest); country.addActionListener(x -> suggest.run()); Ui.typed(file, () -> { if (!writing[0]) own[0] = true; });
        }

        guard(ok, () -> {
            for (JTextComponent x : new JTextComponent[] { name, coach, ground, seats }) tidy(x);
            // From the last to the first, which ends up with the keyboard.
            boolean fine = true;
            if (creating) {
                tidy(file); String id = file.getText();
                fine = stored.accept(id.matches("[\\p{L}\\p{N}_ -]{2,30}"), "De 2 a 30 letras, números ou _") && stored.accept(!new File(best.n.cK, "teams/" + id + ".ban").exists(), "Já existe, escolha outro");
            }
            String digits = seats.getText().replace(".", "");
            boolean room = places.accept(digits.matches("\\d{4,6}") && Integer.parseInt(digits) >= 1000 && Integer.parseInt(digits) <= 120000, "Use de 1.000 a 120.000"); if (room && !digits.equals(seats.getText())) seats.setText(digits);
            return fine & room & home.letters(least, most) & led.letters(least, most) & called.letters(least, letters);
        });
        JPanel fields = Ui.col(12, band, warning, Ui.grid(2, 16, 12, called, stored, led, Ui.labeled("País do técnico", from), home, places, Ui.labeled("País do time", country), where),
            Ui.grid(4, 16, 12, Ui.labeled("Nível inicial", level), Ui.labeled("Reputação", fame), Ui.labeled("Cor de fundo", back), Ui.labeled("Cor do texto", text)));
        level.setToolTipText("De 1, o mais fraco, a 25, o mais forte");
        v.card(creating ? "Novo time" : "Editar time", 700).close(cancel).body(fields).footer(Ui.quiet(cancel, "Cancelar", null), Ui.primary(ok, creating ? "Criar time" : "Salvar", "check")).enter(ok).focus(name);
    }
    /** A color of the team. It has to be marked as information, otherwise the theme would swap it and the swapped one would be saved. */
    private static void sample(JLabel l, String title, Color color) {
        for (MouseListener x : l.getMouseListeners()) l.removeMouseListener(x);
        l.setOpaque(true); l.setText(""); l.setBackground(Theme.data(color)); l.setBorder(BorderFactory.createLineBorder(Theme.EDGE)); l.setPreferredSize(null); Ui.height(l, 36);
        l.setToolTipText("Clique para trocar"); l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); l.setFocusable(true);
        Runnable choose = () -> { Color chosen = Shell.showColorDialog(null, title, l.getBackground()); if (chosen != null) l.setBackground(Theme.data(chosen)); };
        l.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent x) { choose.run(); } });
        l.addFocusListener(new FocusListener() { @Override public void focusGained(FocusEvent x) { l.setBorder(BorderFactory.createLineBorder(Theme.ACCENT, 2)); } @Override public void focusLost(FocusEvent x) { l.setBorder(BorderFactory.createLineBorder(Theme.EDGE)); } });
        l.getInputMap().put(KeyStroke.getKeyStroke("SPACE"), "choose"); l.getActionMap().put("choose", new AbstractAction() { @Override public void actionPerformed(ActionEvent x) { choose.run(); } });
    }

    // ------------------------------------------------------------------ transfer

    private static void transfer(JComponent s, View v) {
        d.n editor = best.n.da(); e.g player = editor.wL(); e.t from = editor.wI();
        JTable teams = Ui.field(s, "VM"); JScrollPane holder = Ui.field(s, "wi"); JTextField search = EditorWindow.search(Ui.field(s, "VK"), "Buscar time ou país");
        JButton ok = Ui.field(s, "VI"), cancel = Ui.field(s, "uC"); Ui.<JButton>field(s, "VJ").setVisible(false); // The list follows what is typed.

        TableRowSorter<TableModel> sorter = new TableRowSorter<>(teams.getModel());
        sorter.setComparator(0, Comparator.comparing((e.t t) -> Ui.simple(t.getNome()))); sorter.setComparator(1, Comparator.comparing((e.t t) -> EditorWindow.country(t.getPais()))); sorter.setComparator(2, Comparator.comparingInt(e.t::getNivel));
        sorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(0, SortOrder.ASCENDING))); teams.setRowSorter(sorter);
        Runnable filter = () -> {
            String wanted = Ui.simple(search.getText());
            sorter.setRowFilter(new RowFilter<TableModel, Integer>() { @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) { e.t t = (e.t) row.getValue(0); return t != from && (Ui.simple(t.getNome()).contains(wanted) || Ui.simple(EditorWindow.country(t.getPais())).startsWith(wanted)); } });
            teams.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
        };
        Ui.typed(search, filter); filter.run();
        Tables.layout(teams).grow("Time", "Time", 200, null).with(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { super.getTableCellRendererComponent(table, ((e.t) value).getNome(), selected, focused, row, column); setIcon(EditorWindow.crest((e.t) value, 22)); setIconTextGap(10); return this; }
        }).fixed("Pais", "País", 190, null).left().fixed("Nivel", "Nível", 70, "Nível inicial, de 1 a 25").apply();

        Ui.Paragraph note = Ui.paragraph("");
        Supplier<e.t> chosen = () -> teams.getSelectedRow() < 0 ? null : (e.t) teams.getValueAt(teams.getSelectedRow(), 0);
        Runnable explain = () -> {
            e.t to = chosen.get(); boolean full = to != null && to.getJogadores().size() >= 30; ok.setEnabled(to != null && !full); note.setForeground(full ? Theme.WARNING : Theme.MUTED);
            note.setText(to == null ? "Escolha o time de destino." : full ? to.getNome() + " já tem " + to.getJogadores().size() + " jogadores. Apague um deles ou escolha outro time." : player.getNome() + " sai do " + from.getNome() + " e entra no " + to.getNome() + ", que fica com " + (to.getJogadores().size() + 1) + " jogadores.");
        };
        // Brasfoot enables its button for any row, and only then it is our turn.
        teams.getSelectionModel().addListSelectionListener(x -> SwingUtilities.invokeLater(explain)); explain.run();
        teams.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent x) { if (x.getClickCount() == 2 && teams.rowAtPoint(x.getPoint()) >= 0) SwingUtilities.invokeLater(() -> ok.doClick(0)); } });
        ActionListener[] own = ok.getActionListeners(); for (ActionListener x : own) ok.removeActionListener(x);
        ok.addActionListener(x -> {
            e.t to = chosen.get(); if (to == null || to.getJogadores().size() >= 30) return;
            // When the last player leaves, Brasfoot fails to select another one and would stop before writing the two files.
            boolean last = from.getJogadores().size() == 1;
            try { for (ActionListener y : own) y.actionPerformed(x); } catch (IllegalArgumentException empty) { if (!last || !from.getJogadores().isEmpty()) throw empty; Shell.dispose(editor.Uw); editor.c(to); }
        });
        JComponent list = Ui.height(Ui.orEmpty(teams, Ui.table(holder, teams), Ui.empty("search", "Nenhum time encontrado", "Tente outro nome ou país.")), 340);
        v.card("Transferir " + player.getNome(), 600).subtitle("Hoje no " + from.getNome()).close(cancel).body(Ui.col(12, search, list, Ui.line(), note))
            .footer(Ui.quiet(cancel, "Cancelar", null), Ui.primary(ok, "Transferir", "arrow-left-right")).enter(ok).focus(search);
    }

    // ------------------------------------------------------------------ pieces of the forms

    private static JComboBox<?> combo(JComponent s, String field) { return Ui.input(Ui.<JComboBox<?>>field(s, field)); }
    /** Spaces around a text would be saved with it. */
    private static void tidy(JTextComponent c) { String clean = c.getText().trim().replaceAll("\\s+", " "); if (!clean.equals(c.getText())) c.setText(clean); }
    /** Brasfoot writes the fields that are right before it complains about the wrong ones: its button only runs when all of them are. */
    private static void guard(JButton button, BooleanSupplier right) {
        ActionListener[] own = button.getActionListeners(); for (ActionListener x : own) button.removeActionListener(x);
        button.addActionListener(x -> { if (right.getAsBoolean()) for (ActionListener y : own) y.actionPerformed(x); });
    }

    /** An input with its name and, at the end of the same line, its limits or what is wrong with it. */
    private static final class Field extends JPanel {
        private final JTextField input; private final JLabel hint; private final String usual;
        Field(String name, String usual, JTextField input) {
            super(new BorderLayout()); this.input = input; this.usual = usual; hint = Ui.size(Ui.muted(usual), Theme.CAPTION, false); setOpaque(false); add(Ui.labeled(name, hint, input));
            Ui.typed(input, () -> accept(true, null));
        }
        boolean accept(boolean right, String problem) {
            hint.setText(right ? usual : problem); hint.setForeground(right ? Theme.MUTED : Theme.DANGER); input.putClientProperty("JComponent.outline", right ? null : "error"); if (!right) input.requestFocusInWindow(); return right;
        }
        boolean letters(int least, int most) { int n = input.getText().length(); return accept(n >= least && n <= most, n < least ? "Escreva pelo menos " + least + " letras" : "No máximo " + most + " letras"); }
    }

    /** Brasfoot lists the countries by name. */
    static final class Countries extends DefaultListCellRenderer {
        private static final Map<String, Integer> CODES = new HashMap<>();
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
            if (value != null) { setIcon(Game.flag(CODES.computeIfAbsent((String) value, name -> best.n.H(best.n.h(name))), 18)); setIconTextGap(8); }
            return this;
        }
    }
}
