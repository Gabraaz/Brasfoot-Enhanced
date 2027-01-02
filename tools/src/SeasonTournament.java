package mods;

import best.ah;
import java.awt.*;
import java.awt.event.*;
import java.text.Collator;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.tree.*;

/** The friendly tournament before a season (a.jH): its rules, the clubs to invite and the groups. */
final class SeasonTournament {
    private final JComponent screen;
    private final ah own;
    private final JTree tree;
    private final JTable order;
    private final JButton add, start;
    private final JCheckBox draw;
    private final List<ah> clubs = new ArrayList<>();
    private final Map<ah, TreePath> paths = new HashMap<>();
    private final Map<ah, Integer> forces = new HashMap<>();
    private final Map<ah, String> names = new HashMap<>();
    private final JTable offers = new JTable();
    private final TableRowSorter<TableModel> sorter;
    private final JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar time");
    private final JComboBox<String> country = Ui.input(new JComboBox<>());
    private final JLabel found = Ui.muted(""), count = Ui.muted(""), status = Ui.strong("");
    private final JPanel groups = Ui.col(0);
    private final JButton mix = Ui.button("Sortear agora", "shuffle", this::mix);

    static void compose(JComponent s, View v) { new SeasonTournament(s).build(v); }
    private SeasonTournament(JComponent s) {
        screen = s; own = Ui.field(s, "ul"); tree = Ui.field(s, "uw"); order = Ui.field(s, "vn"); add = Ui.field(s, "yV"); start = Ui.field(s, "Bw"); draw = Ui.field(s, "CS");
        collect((DefaultMutableTreeNode) tree.getModel().getRoot()); sorter = new TableRowSorter<>(table());
    }
    /** The clubs come from Brasfoot's tree, which is still the one that says who is being added. */
    private void collect(DefaultMutableTreeNode node) {
        Object value = node.getUserObject();
        if (node.isLeaf() && value instanceof ah && paths.putIfAbsent((ah) value, new TreePath(node.getPath())) == null) { ah club = (ah) value; clubs.add(club); forces.put(club, AgendaGames.force(club)); names.put(club, Ui.simple(club.getNome())); }
        for (int i = 0; i < node.getChildCount(); i++) collect((DefaultMutableTreeNode) node.getChildAt(i));
    }
    private List<ah> entered() { return Ui.field(screen, "afC"); }
    private int size() { return Ui.<Integer>field(screen, "nTimes"); }

    private void build(View v) {
        SeasonScreens.hide(screen, "uw", "ut", "vn", "wi", "yZ", "zh", "uu", "a_", "us", "vx", "vy", "vz");
        JComboBox<?> rules = Ui.input(Ui.<JComboBox<?>>field(screen, "afG")); JButton up = Ui.iconButton(Ui.<JButton>field(screen, "afF"), "arrow-up", "Subir o time escolhido"), down = Ui.iconButton(Ui.<JButton>field(screen, "afE"), "arrow-down", "Descer o time escolhido");
        rules.addActionListener(e -> later()); draw.addActionListener(e -> later()); for (JButton b : new JButton[] { up, down, add }) b.addActionListener(e -> later());

        JPanel photo = Ui.stage("estadio3", "none", new BorderLayout()); photo.setPreferredSize(new Dimension(300, 168));
        JPanel fields = Ui.col(14, Ui.paragraph(Ui.<JLabel>field(screen, "ug")), Ui.labeled("Nome do torneio", Ui.input(Ui.<JTextField>field(screen, "Nr"))), Ui.labeled("Cidade sede", Ui.input(Ui.<JTextField>field(screen, "afH"))), Ui.labeled("Fórmula", rules), Ui.option(draw, "Sortear os grupos ao iniciar"));
        Ui.Card setup = new Ui.Card(new BorderLayout()); setup.add(photo, BorderLayout.NORTH); setup.add(Ui.scrollColumn(Ui.pad(fields, 16, 18, 18, 18)));

        JPanel invite = Ui.sheet(Ui.col(12, Ui.row(12, Ui.heading("Times para convidar"), found, Ui.fill(), Ui.secondary(add, "Adicionar", "plus")), Ui.row(8, Ui.grow(search), Ui.width(country, 180))),
            Ui.orEmpty(offers, Ui.table(offers), Ui.empty("search", "Nenhum time com essa busca", "Mude o nome ou o país.")));
        JPanel entries = Ui.sheet(Ui.col(8, Ui.row(4, Ui.heading("Participantes"), 4, count, Ui.fill(), mix, up, down), status), Ui.scrollColumn(Ui.pad(groups, 0, 10, 10, 10)));
        JButton cancel = Ui.quiet(Ui.<JButton>field(screen, "uC"), "Cancelar torneio", null);
        v.full("Torneio amistoso").close(() -> { if (entered().size() < 2 || Shell.ask("Cancelar o torneio?", "Os times escolhidos serão descartados e a temporada começa sem o torneio.", "circle-question-mark", Theme.WARNING, "Cancelar torneio", "Continuar montando") == 0) Ui.click(cancel); })
            .actions(cancel, Ui.primary(start, "Iniciar torneio", "play")).enter(start).focus(search)
            .body(Ui.row(16, Ui.width(Ui.align(setup, "fill"), 300), Ui.grow(Ui.align(Ui.width(invite, 0), "fill")), Ui.width(Ui.align(entries, "fill"), 430)));
        refresh();
    }
    /** Brasfoot answers the same click, and only after this listener. */
    private void later() { SwingUtilities.invokeLater(this::refresh); }

    // ------------------------------------------------------------------ clubs to invite

    private TableModel table() {
        offers.setModel(new AbstractTableModel() {
            private final String[] titles = { "Time", "País", "Força" };
            @Override public int getRowCount() { return clubs.size(); }
            @Override public int getColumnCount() { return 3; }
            @Override public String getColumnName(int column) { return titles[column]; }
            @Override public Object getValueAt(int row, int column) { ah club = clubs.get(row); return column == 0 ? club.getNome() : column == 1 ? best.ac.bl(club.getPais()) : (Object) forces.get(club); }
        });
        return offers.getModel();
    }
    private void filter() {
        if (offers.getRowSorter() == null) {
            Collator words = Collator.getInstance(new Locale("pt", "BR")); sorter.setComparator(0, words); sorter.setComparator(1, words); sorter.setComparator(2, Comparator.comparingInt((Object n) -> (Integer) n)); offers.setRowSorter(sorter); sorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            offers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            offers.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                    super.getTableCellRendererComponent(t, value, selected, false, row, column); ah club = clubs.get(t.convertRowIndexToModel(row)); setForeground(Theme.TEXT); setIcon(column == 0 ? Game.crest(club, 22) : column == 1 ? Game.flag(club.getPais(), 16) : null); return this;
                }
            });
            Tables.layout(offers).grow("Time", "Time", 190, null).grow("País", "País", 130, null).above(420).fixed("Força", "Força", 76, "Média dos 11 jogadores mais fortes").apply();
            country.addItem("Todos os países"); Set<String> all = new TreeSet<>(words); for (ah club : clubs) all.add(best.ac.bl(club.getPais())); for (String name : all) country.addItem(name);
            country.addActionListener(e -> filter()); Ui.typed(search, this::filter);
            offers.getSelectionModel().addListSelectionListener(e -> { int row = offers.getSelectedRow(); if (!e.getValueIsAdjusting() && row >= 0) tree.setSelectionPath(paths.get(clubs.get(offers.convertRowIndexToModel(row)))); });
            offers.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && offers.getSelectedRow() >= 0) Ui.click(add); } });
            for (JComponent from : new JComponent[] { offers, search }) from.registerKeyboardAction(e -> Ui.click(add), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), JComponent.WHEN_FOCUSED);
        }
        String words = Ui.simple(search.getText().trim()), place = country.getSelectedIndex() <= 0 ? null : (String) country.getSelectedItem(); Set<ah> taken = new HashSet<>(entered()); int row = offers.getSelectedRow();
        sorter.setRowFilter(new RowFilter<TableModel, Integer>() {
            @Override public boolean include(Entry<? extends TableModel, ? extends Integer> entry) { ah club = clubs.get(entry.getIdentifier()); return !taken.contains(club) && names.get(club).contains(words) && (place == null || place.equals(entry.getValue(1))); }
        });
        int n = offers.getRowCount(); found.setText(n == 1 ? "1 time" : Game.number(n) + " times");
        if (n > 0 && offers.getSelectedRow() < 0) { int next = Math.max(0, Math.min(row, n - 1)); offers.setRowSelectionInterval(next, next); }
    }

    // ------------------------------------------------------------------ groups

    private void refresh() {
        int size = size(), now = entered().size(), chosen = order.getSelectedRow(); boolean two = size == 8 && !draw.isSelected(); filter(); groups.removeAll();
        if (chosen >= now) { order.clearSelection(); chosen = -1; }
        for (int i = 0; i < Math.max(size, now); i++) {
            if (i == size) groups.add(Ui.pad(Ui.color(Ui.strong("Fora do torneio"), Theme.WARNING), 12, 8, 4, 8));
            else if (i == 0 || two && i == 4) groups.add(Ui.pad(Ui.size(Ui.muted(two ? i == 0 ? "Grupo A" : "Grupo B" : size == 8 ? "Os grupos serão sorteados ao iniciar" : "Grupo único"), Theme.BODY, true), i == 0 ? 2 : 12, 8, 4, 8));
            groups.add(i < now ? entry(i, i == chosen) : vacancy(i));
        }
        int missing = size - now; count.setText(now + " de " + size); status.setText(missing > 0 ? (missing == 1 ? "Falta 1 time" : "Faltam " + missing + " times") : missing < 0 ? (missing == -1 ? "Tire 1 time" : "Tire " + -missing + " times") + " para usar esta fórmula" : "Tudo pronto para iniciar");
        Ui.color(status, missing == 0 ? Theme.ACCENT : Theme.WARNING); status.setIcon(Icons.of(missing == 0 ? "circle-check" : "triangle-alert", 17, status.getForeground()));
        start.setEnabled(missing == 0); start.setToolTipText(missing == 0 ? null : status.getText()); add.setEnabled(missing > 0 && offers.getRowCount() > 0); add.setToolTipText(missing > 0 ? "Enter ou duplo clique no time" : "O torneio já está completo");
        mix.setVisible(two); mix.setEnabled(missing == 0); mix.setToolTipText(missing == 0 ? "Embaralha os times e mostra os grupos" : "Complete os participantes primeiro");
        Ui.<JButton>field(screen, "afF").setEnabled(chosen > 0); Ui.<JButton>field(screen, "afE").setEnabled(chosen >= 0 && chosen < now - 1);
        groups.revalidate(); groups.repaint();
    }
    private JComponent entry(int i, boolean chosen) {
        ah club = entered().get(i); JLabel name = club == own ? Ui.strong(club.getNome()) : Ui.text(club.getNome()); name.setIcon(Game.crest(club, 24)); name.setIconTextGap(10); name.setToolTipText(club.getNome() + ", " + best.ac.bl(club.getPais()));
        JPanel row = Ui.height(Ui.pad(Ui.row(8, Ui.width(Ui.muted(String.valueOf(i + 1)), 18), Ui.grow(name), club == own ? Ui.chip("Seu time", Theme.ACCENT) : Ui.iconButton(Ui.button("", null, () -> { order.setRowSelectionInterval(i, i); Ui.click(Ui.<JButton>field(screen, "yZ")); order.clearSelection(); refresh(); }), "x", "Tirar do torneio")), 0, 8, 0, 4), 38);
        row.setOpaque(true); row.setBackground(chosen ? Theme.SELECTED : Theme.SURFACE); row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter pick = new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { order.setRowSelectionInterval(i, i); refresh(); } }; row.addMouseListener(pick); name.addMouseListener(pick); return row;
    }
    private static JComponent vacancy(int i) { return Ui.height(Ui.pad(Ui.row(8, Ui.width(Ui.muted(String.valueOf(i + 1)), 18), Ui.muted("Vaga livre")), 0, 8, 0, 8), 38); }
    /** The same draw Brasfoot makes at the start, done now so that the groups can be seen. */
    private void mix() { Collections.shuffle(entered()); order.clearSelection(); Ui.call(screen, "pO"); refresh(); }
}
