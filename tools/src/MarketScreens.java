package mods;

import java.awt.event.*;
import java.text.Normalizer;
import java.util.*;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.event.*;
import javax.swing.table.*;

/** Player search, other clubs, negotiations and transfers. */
final class MarketScreens {
    private MarketScreens() {}
    static void register() {
        Screens.add("a.gx", MarketScreens::search);
    }

    /** The filters on the left and the players on the right, which follow every change without a button. */
    private static void search(JComponent s, View v) {
        JComponent f = Ui.field(s, "zi"); JTable table = Ui.field(s, "zj"); JButton run = Ui.field(s, "yY"), reset = Ui.field(s, "Kf");
        boolean skills = c.a.SR.isHabilidadeIndividual();
        JTextField name = Ui.placeholder(Ui.input(new JTextField()), "Nome ou sobrenome"); JLabel found = Ui.muted("");
        // Brasfoot only looks at the beginning of the name, so its own field stays empty and the name is a filter of the table.
        Ui.<JTextField>field(f, "uf").setVisible(false);
        Map<Object, String> names = new IdentityHashMap<>();
        Runnable refine = () -> {
            String wanted = simple(name.getText().trim()); @SuppressWarnings("unchecked") TableRowSorter<TableModel> order = (TableRowSorter<TableModel>) table.getRowSorter();
            order.setRowFilter(wanted.isEmpty() ? null : new RowFilter<TableModel, Integer>() {
                @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) { Object p = row.getValue(0); return names.computeIfAbsent(p, k -> simple(((best.F) k).getNome())).contains(wanted); }
            });
            int n = table.getRowCount(); found.setText(n == 1 ? "1 jogador" : String.format(Locale.GERMANY, "%,d jogadores", n));
            if (n > 0) { table.setRowSelectionInterval(0, 0); table.scrollRectToVisible(table.getCellRect(0, 0, true)); }
        };
        Runnable search = () -> {
            List<? extends RowSorter.SortKey> keys = table.getRowSorter().getSortKeys();
            Ui.click(run);
            table.getRowSorter().setSortKeys(keys.isEmpty() ? Collections.singletonList(new RowSorter.SortKey(skills ? 13 : 5, SortOrder.ASCENDING)) : keys); refine.run();
        };
        Timer soon = new Timer(140, e -> search.run()); soon.setRepeats(false);
        name.getDocument().addDocumentListener(new DocumentListener() { public void insertUpdate(DocumentEvent e) { refine.run(); } public void removeUpdate(DocumentEvent e) { refine.run(); } public void changedUpdate(DocumentEvent e) {} });
        reset.addActionListener(e -> { name.setText(""); name.requestFocusInWindow(); });

        JPanel filters = Ui.col(14, Ui.labeled("Nome", name), Ui.grid(2, 10, 0, pick(f, "Posição", "Nq", soon), pick(f, "Lado", "Qx", soon)));
        if (skills) {
            String[][] all = { { "Gol", "QN", "QG" }, { "Desarme", "QL", "QE" }, { "Armação", "QK", "QD" }, { "Finalização", "QM", "QF" }, { "Velocidade", "QQ", "QJ" }, { "Técnica", "QP", "QI" }, { "Passe", "QO", "QH" } };
            JPanel grid = Ui.grid(2, 14, 12); for (String[] k : all) grid.add(range(f, k[0], k[1], k[2], soon)); grid.add(range(f, "Idade", "QC", "QA", soon)); filters.add(grid);
        } else { filters.add(range(f, "Força", "QB", "Qz", soon)); filters.add(range(f, "Idade", "QC", "QA", soon)); }
        filters.add(pick(f, "Valor do passe", "Qy", soon));
        filters.add(Ui.grid(2, 10, 0, pick(f, "Característica 1", "Qv", soon), pick(f, "Característica 2", "Qw", soon)));
        filters.add(pick(f, "Nacionalidade", "BD", soon)); filters.add(pick(f, "Atuando no país", "Qu", soon));
        filters.add(Ui.grid(2, 10, 2, check(f, "Qs", "Estrela", soon), check(f, "Qt", "Top mundial", soon), check(f, "Qq", "À venda", soon), check(f, "Qr", "Empréstimo", soon)));

        columns(table);
        JButton club = Ui.button("Abrir o time", "shield", () -> Ui.call(s, "rQ")); club.setToolTipText("Enter ou duplo clique no jogador"); club.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> club.setEnabled(table.getSelectedRow() >= 0));
        JComponent list = Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(s, "ut"), table), Ui.empty("search", "Nenhum jogador com esses filtros", "Mude um filtro ou limpe todos para ver a lista completa."));
        v.page("Procura").close(Ui.<JButton>field(f, "vm")).focus(name).body(Ui.row(16,
            Ui.width(Ui.align(Ui.sheet(Ui.row(10, Ui.grow(Ui.heading("Filtros")), Ui.quiet(reset, "Limpar", "rotate-ccw")), Ui.scrollColumn(Ui.pad(filters, 2, 18, 18, 18))), "fill"), 340),
            Ui.grow(Ui.align(Ui.sheet(Ui.row(12, Ui.heading("Jogadores"), found, Ui.fill(), club), list), "fill"))));
        search.run();
    }
    private static String simple(String s) { return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT); }
    private static JPanel pick(Object from, String name, String field, Timer soon) { JComboBox<?> c = Ui.input(Ui.<JComboBox<?>>field(from, field)); c.addActionListener(e -> soon.restart()); return Ui.labeled(name, c); }
    private static JPanel range(Object from, String name, String slider, String value, Timer soon) { components.aa r = Ui.range(Ui.field(from, slider)); r.addChangeListener(e -> soon.restart()); return Ui.labeled(name, Ui.size(Ui.strong(Ui.<JLabel>field(from, value)), Theme.BODY, true), r); }
    private static JCheckBox check(Object from, String field, String name, Timer soon) { JCheckBox c = Ui.option(Ui.<JCheckBox>field(from, field), name); c.addActionListener(e -> soon.restart()); return c; }

    /** Columns shared by the lists of players of the market. */
    private static void columns(JTable table) {
        Tables.layout(table).fixed("P", "Pos.", 48, "Posição").fixed(1, "País", 80, "Nacionalidade").left().above(900).grow("Nome", "Nome", 200, null).grow("Time", "Time", 170, null).fixed("L", "Lado", 50, "Lado preferido: direito ou esquerdo")
            .fixed("F", "Força", 68, null).fixed("Salário", "Salário", 84, null).fixed("Valor", "Valor", 84, "Valor do passe").fixed("Car.", "Estilo", 84, "Características do jogador").above(940).fixed("GC", "Gols", 60, "Gols na carreira").above(880).fixed("Idade", "Idade", 58, null)
            .fixed("V", "À venda", 68, null).fixed("E", "Empréstimo", 88, "Disponível para empréstimo").above(900)
            .fixed("Gol", "Gol", 44, "Habilidade no gol").fixed("Des", "Des", 44, "Desarme").fixed("Arm", "Arm", 44, "Armação").fixed("Fin", "Fin", 44, "Finalização").fixed("Vel", "Vel", 44, "Velocidade").fixed("Tec", "Tec", 44, "Técnica").fixed("Pas", "Pas", 44, "Passe").apply();
    }
}
