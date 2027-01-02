package mods;

import best.F;
import java.awt.datatransfer.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.table.*;

/** The call-up of a national team (a.aP): filters, who is available and who was called. */
final class SeasonCallUp {
    private final JComponent screen, filter;
    private final JTable pool, called;
    private final best.ah team;
    private final boolean skills = c.a.SR.isHabilidadeIndividual();
    private final JButton add, remove, automatic, clear, run, finish;
    private final JButton undo = Ui.iconButton(Ui.button("", null, this::undo), "undo-2", "Desfazer a última mudança");
    private final JTextField name = Ui.placeholder(Ui.input(new JTextField()), "Nome ou sobrenome");
    private final JLabel found = Ui.muted(""), keepers, others, status = Ui.strong("");
    private final JLabel[] places = new JLabel[5];
    private final Timer soon = new Timer(140, e -> search());
    private final Map<Object, String> names = new IdentityHashMap<>();
    private final Deque<List<Object>> past = new ArrayDeque<>();
    private List<Object> last;
    private final int fewestKeepers, fewestOthers, mostKeepers, mostOthers;

    static void compose(JComponent s, View v) { new SeasonCallUp(s).build(v); }
    private SeasonCallUp(JComponent s) {
        screen = s; filter = Ui.field(s, "zi"); pool = Ui.field(s, "zj"); called = Ui.field(s, "zk"); team = Ui.field(s, "hy"); add = Ui.field(s, "yV"); remove = Ui.field(s, "yZ"); automatic = Ui.field(s, "yW"); clear = Ui.field(s, "yX"); run = Ui.field(s, "yY"); finish = Ui.field(s, "vm");
        keepers = Ui.field(s, "zd"); others = Ui.field(s, "ze"); last = new ArrayList<>(squad());
        // Brasfoot asks for less when the country has few players, and only finds it out when the screen is closed.
        best.Z country = c.a.SR.s(Ui.<Integer>field(s, "pais")); country.jj(); boolean enough = country.jl();
        fewestKeepers = enough ? Ui.<Integer>field(s, "yM") : 1; fewestOthers = enough ? Ui.<Integer>field(s, "yN") : 10; mostKeepers = Ui.field(s, "yO"); mostOthers = Ui.field(s, "yP");
    }
    @SuppressWarnings("unchecked") private List<Object> squad() { return team.kc(); }

    private void build(View v) {
        soon.setRepeats(false); Ui.typed(name, this::refine); SeasonScreens.hide(filter, "uf", "BD"); SeasonScreens.hide(screen, "yY", "zh", "zc", "ug");
        JButton reset = Ui.quiet(Ui.<JButton>field(screen, "za"), "Limpar", "rotate-ccw"); reset.addActionListener(e -> { name.setText(""); name.requestFocusInWindow(); });
        for (JButton b : new JButton[] { add, remove, clear }) b.addActionListener(e -> later(this::changed));
        automatic.addActionListener(e -> later(() -> { order(); search(); changed(); }));
        columns(pool, true); columns(called, false); Tables.rows(called, Tables.COMPACT); hands(pool, called, add); hands(called, pool, remove);
        pool.getSelectionModel().addListSelectionListener(e -> buttons()); called.getSelectionModel().addListSelectionListener(e -> buttons());

        JPanel count = Ui.grid(5, 6, 0); String[] titles = { "Goleiros", "Laterais", "Zagueiros", "Meias", "Atacantes" }; for (int i = 0; i < 5; i++) { places[i] = Ui.size(Ui.heading(""), Theme.HEADING, true); count.add(Ui.stat(titles[i], places[i])); }
        JPanel head = Ui.col(12, Ui.row(8, Ui.heading(Ui.<JLabel>field(screen, "zb")), Ui.fill(), undo, Ui.quiet(clear, "Tirar todos", "trash-2"), Ui.secondary(remove, "Tirar", "arrow-left")), count, Ui.row(6, Ui.strong(keepers), Ui.muted("no gol, de " + fewestKeepers + " a " + mostKeepers), 14, Ui.strong(others), Ui.muted("na linha, de " + fewestOthers + " a " + mostOthers)), status);
        JComponent free = Ui.orEmpty(pool, Ui.table(Ui.<JScrollPane>field(screen, "zf"), pool), Ui.empty("search", "Nenhum jogador com esses filtros", "Mude um filtro ou limpe todos para ver a lista completa."));
        JComponent chosen = Ui.orEmpty(called, Ui.table(Ui.<JScrollPane>field(screen, "zg"), called), Ui.empty("user-plus", "Ninguém foi convocado", "Escolha os jogadores na lista ao lado ou use a convocação automática."));
        Ui.<JLabel>field(screen, "zb").setText("Convocados"); keepers.setIcon(null); others.setIcon(null); Ui.secondary(add, "Convocar", "arrow-right").setToolTipText("Enter, duplo clique ou arrastar para a outra lista"); remove.setToolTipText("Delete, duplo clique ou arrastar para a outra lista");
        JLabel nation = Ui.muted(team.getNome()); nation.setIcon(Game.crest(team, 22));
        v.page("Convocação").subtitle(nation).close(this::leave).focus(name).actions(Ui.secondary(automatic, "Convocação automática", "wand-sparkles"), Ui.primaryButton("Concluir", "check", this::leave)).body(Ui.row(16,
            Ui.width(Ui.align(Ui.sheet(Ui.row(10, Ui.grow(Ui.heading("Filtros")), reset), Ui.scrollColumn(Ui.pad(filters(), 2, 18, 18, 18))), "fill"), 300),
            Ui.grow(Ui.align(Ui.width(Ui.sheet(Ui.row(12, Ui.heading("Disponíveis"), found, Ui.fill(), add), free), 0), "fill"), skills ? 1.1 : 1), Ui.grow(Ui.align(Ui.width(Ui.sheet(head, chosen), 0), "fill"), 1)));
        order();
        pool.getRowSorter().setSortKeys(Collections.singletonList(new RowSorter.SortKey(skills ? 0 : 4, SortOrder.ASCENDING))); search(); changed();
    }

    // ------------------------------------------------------------------ filters

    private JPanel filters() {
        JPanel all = Ui.col(14, Ui.labeled("Nome", name), Ui.grid(2, 10, 0, pick("Posição", "Nq"), pick("Lado", "Qx")));
        if (skills) {
            String[][] each = { { "Gol", "QN", "QG" }, { "Desarme", "QL", "QE" }, { "Armação", "QK", "QD" }, { "Finalização", "QM", "QF" }, { "Velocidade", "QQ", "QJ" }, { "Técnica", "QP", "QI" }, { "Passe", "QO", "QH" }, { "Idade", "QC", "QA" } };
            JPanel grid = Ui.grid(2, 14, 12); for (String[] k : each) grid.add(range(k[0], k[1], k[2])); all.add(grid);
        } else { all.add(range("Força", "QB", "Qz")); all.add(range("Idade", "QC", "QA")); }
        for (JComponent c : new JComponent[] { pick("Valor do passe", "Qy"), pick("Característica 1", "Qv"), pick("Característica 2", "Qw"), pick("Atuando no país", "Qu"), Ui.grid(2, 10, 0, check("Estrela", "Qs"), check("Top mundial", "Qt")) }) all.add(c);
        return all;
    }
    private JPanel pick(String title, String field) { return MarketScreens.pick(filter, title, field, soon); }
    private JPanel range(String title, String slider, String value) { return MarketScreens.range(filter, title, slider, value, soon); }
    private JCheckBox check(String title, String field) { return MarketScreens.check(filter, field, title, soon); }

    private void search() { Ui.click(run); refine(); }
    /** Brasfoot only looks at the beginning of the name, so its own field stays empty and the name is a filter of the table. */
    private void refine() {
        String wanted = Ui.simple(name.getText().trim()); @SuppressWarnings("unchecked") TableRowSorter<TableModel> order = (TableRowSorter<TableModel>) pool.getRowSorter();
        order.setRowFilter(wanted.isEmpty() ? null : new RowFilter<TableModel, Integer>() {
            @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) { return names.computeIfAbsent(row.getValue(0), k -> Ui.simple(((F) k).getNome())).contains(wanted); }
        });
        if (pool.getRowCount() > 0) { pool.setRowSelectionInterval(0, 0); pool.scrollRectToVisible(pool.getCellRect(0, 0, true)); } count();
    }

    // ------------------------------------------------------------------ the two lists

    private void columns(JTable table, boolean whole) {
        Tables.Layout l = Tables.layout(table).fixed(0, "Pos.", 62, "Posição").grow("Nome", "Nome", 150, null).grow("Time", "Time", 120, null).fixed("L", "Lado", 48, "Lado preferido: direito ou esquerdo").above(430);
        if (!skills) l.fixed("F", "Força", 74, null).fixed("Car.", "Estilo", 82, "Características do jogador").above(520).fixed("Idade", "Idade", 56, null).above(470);
        else if (whole) l.fixed("Gol", "Gol", 42, "Habilidade no gol").above(480).fixed("Des", "Des", 42, "Desarme").above(480).fixed("Arm", "Arm", 42, "Armação").above(480).fixed("Fin", "Fin", 42, "Finalização").above(480).fixed("Vel", "Vel", 42, "Velocidade").above(600).fixed("Tec", "Tec", 42, "Técnica").above(600).fixed("Pas", "Pas", 42, "Passe").above(600).fixed("Car.", "Estilo", 82, "Características do jogador").above(780).fixed("I", "Idade", 56, null).above(680);
        l.apply();
    }
    /** Double click, Enter or Delete, and drag and drop send the selected player to the other list, always through Brasfoot's own button. */
    private void hands(JTable table, JTable other, JButton send) {
        table.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && table.rowAtPoint(e.getPoint()) >= 0) send(table, send); } });
        for (int key : table == pool ? new int[] { KeyEvent.VK_ENTER } : new int[] { KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE }) table.registerKeyboardAction(e -> send(table, send), KeyStroke.getKeyStroke(key, 0), JComponent.WHEN_FOCUSED);
        table.setDragEnabled(true); table.setDropMode(DropMode.ON);
        table.setTransferHandler(new TransferHandler() {
            @Override public int getSourceActions(JComponent c) { return MOVE; }
            @Override protected Transferable createTransferable(JComponent c) { return new StringSelection(table == pool ? "pool" : "called"); }
            @Override public boolean canImport(TransferSupport drop) { drop.setShowDropLocation(false); return drop.isDrop() && drop.isDataFlavorSupported(DataFlavor.stringFlavor) && held(drop).equals(other == pool ? "pool" : "called"); }
            @Override public boolean importData(TransferSupport drop) { later(() -> send(other, other == pool ? add : remove)); return true; }
        });
    }
    private static String held(TransferHandler.TransferSupport drop) { try { return String.valueOf(drop.getTransferable().getTransferData(DataFlavor.stringFlavor)); } catch (Exception e) { return ""; } }
    private void send(JTable from, JButton button) {
        int row = from.getSelectedRow(); if (row < 0) return;
        Ui.click(button);
        later(() -> { if (from.getRowCount() > 0) { int next = Math.min(row, from.getRowCount() - 1); from.setRowSelectionInterval(next, next); from.scrollRectToVisible(from.getCellRect(next, 0, true)); } });
    }
    private void order() { called.getRowSorter().setSortKeys(Collections.singletonList(new RowSorter.SortKey(0, SortOrder.ASCENDING))); }
    private static void later(Runnable action) { SwingUtilities.invokeLater(action); }

    private void changed() {
        List<Object> now = new ArrayList<>(squad());
        if (!now.equals(last)) { past.push(last); last = now; }
        count();
    }
    private void undo() { squad().clear(); squad().addAll(past.pop()); last = new ArrayList<>(squad()); listChanged(); }
    private void listChanged() { ((AbstractTableModel) called.getModel()).fireTableDataChanged(); search(); }

    private void count() {
        int[] each = new int[5]; for (Object f : squad()) each[((F) f).getPosicao()]++;
        for (int i = 0; i < 5; i++) places[i].setText(String.valueOf(each[i]));
        int out = squad().size() - each[0], noKeepers = fewestKeepers - each[0], noOthers = fewestOthers - out;
        keepers.setText(String.valueOf(each[0])); others.setText(String.valueOf(out)); Ui.color(keepers, noKeepers > 0 ? Theme.WARNING : Theme.TEXT); Ui.color(others, noOthers > 0 ? Theme.WARNING : Theme.TEXT);
        String missing = (noKeepers > 0 ? players(noKeepers, "goleiro", "goleiros") : "") + (noKeepers > 0 && noOthers > 0 ? " e " : "") + (noOthers > 0 ? players(noOthers, "jogador de linha", "jogadores de linha") : "");
        status.setText(missing.isEmpty() ? "Convocação pronta" : (Math.max(0, noKeepers) + Math.max(0, noOthers) == 1 ? "Falta " : "Faltam ") + missing); Ui.color(status, missing.isEmpty() ? Theme.ACCENT : Theme.WARNING); status.setIcon(Icons.of(missing.isEmpty() ? "circle-check" : "triangle-alert", 17, status.getForeground()));
        for (JTable list : new JTable[] { pool, called }) if (list.getRowCount() > 0 && list.getSelectedRow() < 0) list.setRowSelectionInterval(0, 0);
        int n = pool.getRowCount(); found.setText(n == 1 ? "1 jogador" : Game.number(n) + " jogadores"); buttons();
    }
    private static String players(int n, String one, String many) { return n + " " + (n == 1 ? one : many); }
    private void buttons() { add.setEnabled(pool.getSelectedRow() >= 0); remove.setEnabled(called.getSelectedRow() >= 0); clear.setEnabled(!squad().isEmpty()); undo.setEnabled(!past.isEmpty()); }

    /** A national team cannot be left without the minimum. Brasfoot refuses too, but asks for one player less than it needs. */
    private void leave() {
        int goal = 0; for (Object f : squad()) if (((F) f).getPosicao() == 0) goal++;
        if (goal >= fewestKeepers && squad().size() - goal >= fewestOthers) { Ui.click(finish); return; }
        if (Shell.ask("Convocação incompleta", "A seleção precisa de pelo menos " + fewestKeepers + " no gol e " + fewestOthers + " na linha. " + status.getText() + ".", "triangle-alert", Theme.WARNING, "Voltar à lista", "Completar com a automática") == 1) Ui.click(automatic);
    }
}
