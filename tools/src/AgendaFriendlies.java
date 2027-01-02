package mods;

import java.awt.*;
import java.awt.event.*;
import java.text.Collator;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;

/** Friendlies of the club (a.h) and of the national team (a.d): one page where the date, the opponent and the venue answer each other at once. */
public final class AgendaFriendlies {
    private static final String KEY = "mods.friendlies";
    /** What an opponent says to a proposal: a price (0 for nothing) or one of these. */
    private static final int REFUSES = Integer.MAX_VALUE - 1, BUSY = Integer.MAX_VALUE;
    /** Teams this close in strength are of the same level. */
    private static final int CLOSE = 2;
    private static LocalDate wanted;

    private final JComponent screen;
    private final best.ah team;
    private final boolean national;
    private final JComboBox<?> dates, venue;
    private final JButton propose;
    private final List<best.ah> rivals = new ArrayList<>();
    private final Map<best.ah, Integer> forces = new IdentityHashMap<>();
    private final Map<best.ah, String> names = new IdentityHashMap<>();
    private final Map<LocalDate, best.I> games = new HashMap<>();
    private int[] answers;
    private List<Integer> free;
    private best.ah rival;
    private final AbstractTableModel model = new Model();
    private final JTable table = new JTable(model);
    private final TableRowSorter<TableModel> order = new TableRowSorter<>(model);
    private final JTextField search = Ui.placeholder(Ui.input(new JTextField()), "");
    private final JComboBox<String> region = Ui.input(new JComboBox<>()), strength = Ui.input(new JComboBox<>(new String[] { "Qualquer força", "Mais fracos", "Parecidos", "Mais fortes" }));
    private final JCheckBox willing = Ui.option(new JCheckBox(), "Só quem aceita");
    private final JLabel found = Ui.muted("");
    private final JPanel preview = Ui.panel(new BorderLayout()), reply = Ui.panel(new BorderLayout()), booked = Ui.col(0);
    private final JLabel bookedCount = Ui.muted("");
    private AgendaMonth month;
    private boolean filling;

    static void compose(JComponent s, View v) { new AgendaFriendlies(s).build(v); }
    /** Goes from another page to the proposal of a friendly on this day. */
    static void open(LocalDate day, boolean national) { wanted = day; Shell.go(() -> Ui.call(Shell.career(), national ? "rf" : "re")); }
    /** Takes the place of mL() of the two native screens, which answered in message boxes. */
    public static void propose(Object screen) { ((AgendaFriendlies) ((JComponent) screen).getClientProperty(KEY)).propose(); }

    private AgendaFriendlies(JComponent screen) {
        this.screen = screen; national = screen.getClass().getName().equals("a.d"); team = Ui.field(screen, "ul"); dates = Ui.input(Ui.<JComboBox<?>>field(screen, "up")); venue = Ui.field(screen, "uq"); propose = Ui.field(screen, "uo"); screen.putClientProperty(KEY, this);
    }

    // ------------------------------------------------------------------ the page

    private void build(View v) {
        Set<best.ah> offered = new LinkedHashSet<>(); leaves((TreeNode) Ui.<JTree>field(screen, "uw").getModel().getRoot(), offered); offered.remove(team); rivals.addAll(offered);
        for (best.ah club : rivals) { forces.put(club, AgendaGames.force(club)); names.put(club, simple(club.getNome())); }
        forces.put(team, AgendaGames.force(team)); answers = new int[rivals.size()];
        // The tree and the choice of the venue are replaced by the table and by two buttons.
        Ui.<JTree>field(screen, "uw").setVisible(false); venue.setVisible(false); for (String old : new String[] { "uh", "a_", "us", "ur" }) Ui.<JLabel>field(screen, old).setVisible(false);
        JLabel name = Ui.field(screen, "uu"); name.setText(team.getNome()); Ui.muted(name).setIcon(Game.crest(team, 22));
        Ui.placeholder(search, national ? "Buscar seleção" : "Buscar time"); table(); month = new AgendaMonth(true, team, this::mark, this::pick); dates.setMaximumRowCount(12);
        dates.addActionListener(e -> { if (!filling && dates.getSelectedIndex() >= 0) { month.show(day()); changed(); } });
        region.addItem(national ? "Todos os continentes" : "Todos os países"); Set<String> regions = new TreeSet<>(Collator.getInstance(AgendaGames.BRAZIL)); for (best.ah club : rivals) regions.add(region(club)); for (String r : regions) region.addItem(r); region.setMaximumRowCount(16);
        region.addActionListener(e -> filter()); strength.addActionListener(e -> filter()); strength.setToolTipText("Comparada com a do seu time"); willing.addActionListener(e -> filter());
        search.getDocument().addDocumentListener(new DocumentListener() { public void insertUpdate(DocumentEvent e) { filter(); } public void removeUpdate(DocumentEvent e) { filter(); } public void changedUpdate(DocumentEvent e) {} });
        // From the search field the arrows walk through the list.
        for (int step : new int[] { -1, 1 }) search.registerKeyboardAction(e -> { int row = Math.max(0, Math.min(table.getRowCount() - 1, table.getSelectedRow() + step)); if (table.getRowCount() > 0) select(row); }, KeyStroke.getKeyStroke(step < 0 ? KeyEvent.VK_UP : KeyEvent.VK_DOWN, 0), JComponent.WHEN_FOCUSED);

        JPanel legend = Ui.row(14, key("Data livre", Theme.SELECTED), key("Dia de jogo", Theme.INFO));
        JPanel when = Ui.pad(Ui.card(9, month, legend, dates), 12, 18, 14, 18);
        JPanel marked = Ui.sheet(Ui.row(8, Ui.grow(Ui.heading("Amistosos marcados")), bookedCount), Ui.scrollColumn(Ui.pad(booked, 0, 8, 8, 8)));
        JPanel left = Ui.col(16, when, Ui.grow(marked));
        JPanel filters = Ui.row(8, Ui.grow(search), Ui.width(region, national ? 188 : 164), Ui.width(strength, 160));
        JPanel list = Ui.sheet(Ui.col(12, Ui.row(10, Ui.heading("Adversários"), found, Ui.fill(), willing), filters), Ui.orEmpty(table, Ui.table(table), Ui.empty("search", "Nenhum adversário com esses filtros", "Mude a busca, o país ou a força para ver outros times.")));
        Ui.height(Ui.primary(propose, "Propor amistoso", "send"), 42);
        JPanel deal = new Ui.Card(new BorderLayout()); deal.add(Ui.scrollColumn(Ui.pad(preview, 16, 18, 12, 18))); deal.add(Ui.pad(Ui.col(10, reply, propose), 0, 18, 16, 18), BorderLayout.SOUTH);
        v.page("Amistosos").subtitle(name).close(Ui.<JButton>field(screen, "ud")).focus(search).body(Ui.row(16, Ui.width(Ui.align(left, "fill"), 308), Ui.grow(Ui.align(list, "fill")), Ui.width(Ui.align(deal, "fill"), 330)));
        agenda(); select(firstWilling());
    }
    private static JLabel key(String text, Color color) { JLabel l = Ui.size(Ui.muted(text), Theme.CAPTION, false); l.setIcon(new Icon() {
            public int getIconWidth() { return 10; } public int getIconHeight() { return 10; }
            public void paintIcon(Component owner, Graphics g, int x, int y) { Graphics2D ink = Icons.smooth(g); ink.setColor(color); if (color == Theme.INFO) ink.fillOval(x + 3, y + 3, 5, 5); else ink.fillRoundRect(x, y, 10, 10, 4, 4); ink.dispose(); }
        }); return l; }
    private static void leaves(TreeNode node, Set<best.ah> all) {
        Object value = ((DefaultMutableTreeNode) node).getUserObject(); if (node.isLeaf() && value instanceof best.ah) all.add((best.ah) value);
        for (int i = 0; i < node.getChildCount(); i++) leaves(node.getChildAt(i), all);
    }
    private static String simple(String s) { return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT); }
    private String region(best.ah club) { return national ? best.aq.aeH[club.gg()] : best.ac.bl(club.getPais()); }

    // ------------------------------------------------------------------ dates

    /** Reads again the free dates and the matches, when the page opens and after each new friendly. */
    private void agenda() {
        free = Ui.field(screen, "un"); games.clear(); booked.removeAll(); int n = 0;
        for (best.I game : AgendaGames.of(team)) { games.put(AgendaGames.date(game), game); if (game.hy() instanceof f.a) { n++; booked.add(AgendaGames.line(game, team, "Ver no calendário", () -> AgendaScreens.open(AgendaGames.date(game), national))); } }
        if (n == 0) booked.add(Ui.pad(Ui.paragraph("Nenhum amistoso nesta temporada." + (free.isEmpty() ? "" : " Escolha uma data livre e um adversário.")), 0, 10, 0, 10));
        bookedCount.setText(n == 0 ? "" : String.valueOf(n)); booked.revalidate(); booked.repaint();
        for (int i = 0; i < free.size(); i++) if (AgendaGames.date(free.get(i)).equals(wanted)) { filling = true; dates.setSelectedIndex(i); filling = false; }
        wanted = null; if (free.isEmpty()) month.refresh(); else month.show(day());
        dates.setEnabled(!free.isEmpty()); propose.setEnabled(!free.isEmpty()); propose.setToolTipText(free.isEmpty() ? "Não há mais datas livres para amistoso nesta temporada" : null);
        changed();
    }
    private LocalDate day() { return AgendaGames.date(free.get(Math.max(0, dates.getSelectedIndex()))); }
    private AgendaMonth.Mark mark(LocalDate date) {
        AgendaMonth.Mark mark = new AgendaMonth.Mark(); mark.game = games.get(date); for (int n : free) mark.free |= AgendaGames.date(n).equals(date);
        if (mark.free) mark.hint = "livre para amistoso"; return mark;
    }
    private void pick(LocalDate date) { for (int i = 0; i < free.size(); i++) if (AgendaGames.date(free.get(i)).equals(date)) dates.setSelectedIndex(i); }

    // ------------------------------------------------------------------ opponents

    private final class Model extends AbstractTableModel {
        private final String[] titles = { "Time", "País", "Força", "Nível", "Condição" };
        @Override public int getRowCount() { return rivals.size(); }
        @Override public int getColumnCount() { return titles.length; }
        @Override public String getColumnName(int column) { return titles[column]; }
        @Override public Class<?> getColumnClass(int column) { return column == 0 ? best.ah.class : column == 1 ? String.class : Integer.class; }
        @Override public Object getValueAt(int row, int column) { best.ah club = rivals.get(row); return column == 0 ? club : column == 1 ? region(club) : column == 2 ? forces.get(club) : column == 3 ? (Object) club.getReputacao() : (Object) answers[row]; }
    }
    private void table() {
        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column); setIcon(null); setForeground(Theme.TEXT); best.ah club = rivals.get(t.convertRowIndexToModel(row));
                switch (column) {
                    case 0: setText(club.getNome()); setIcon(Game.crest(club, 22)); break;
                    case 1: if (!national) setIcon(Game.flag(club.getPais(), 16)); break;
                    case 2: if (Integer.valueOf(0).equals(value)) setText("-"); break;
                    case 3: setText(AgendaGames.level(club)); break;
                    default: setText(condition((Integer) value)); setForeground(tone((Integer) value));
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cell); table.setDefaultRenderer(Integer.class, cell); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); table.setRowSorter(order);
        Collator words = Collator.getInstance(AgendaGames.BRAZIL); order.setComparator(0, Comparator.comparing((best.ah club) -> club.getNome(), words::compare)); order.setComparator(1, words);
        order.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        Tables.layout(table).grow("Time", national ? "Seleção" : "Time", 190, null).grow("País", national ? "Continente" : "País", 120, null).above(600).fixed("Força", "Força", 76, "Média dos 11 jogadores mais fortes").fixed("Nível", "Nível", 104, "Reputação do time").above(700).fixed("Condição", "Condição", 132, "O que o time responde nesta data e neste local").apply();
        table.getSelectionModel().addListSelectionListener(e -> { int row = table.getSelectedRow(); if (!e.getValueIsAdjusting() && row >= 0 && rivals.get(table.convertRowIndexToModel(row)) != rival) { rival = rivals.get(table.convertRowIndexToModel(row)); Ui.call(screen, "F", rival); reply(null); show(); } });
    }
    private String condition(int answer) { return free.isEmpty() ? "-" : answer == BUSY ? "Joga neste dia" : answer == REFUSES ? "Recusa" : answer == 0 ? "Aceita" : "Pede " + Game.shortMoney(answer); }
    private static Color tone(int answer) { return answer == BUSY ? Theme.MUTED : answer == REFUSES ? Theme.DANGER : answer == 0 ? Theme.ACCENT : Theme.WARNING; }
    private int firstWilling() { for (int row = 0; row < table.getRowCount(); row++) if (answers[table.convertRowIndexToModel(row)] < REFUSES) return row; return 0; }
    private void select(int row) { if (row >= table.getRowCount()) return; table.setRowSelectionInterval(row, row); table.scrollRectToVisible(table.getCellRect(row, 0, true)); }

    /** Brasfoot's own rules for the answer. In the national teams the only condition is the date. */
    private int answer(best.ah other, int date) {
        if (national) return f.a.d(other, date) ? BUSY : 0;
        int answer = f.a.a(team, other, venue.getSelectedIndex(), date); return answer == 0 ? REFUSES : answer == 2 ? BUSY : answer == 3 ? f.a.xY() : 0;
    }
    /** Another date or venue: every opponent may have another answer. */
    private void changed() {
        for (int i = 0; i < answers.length; i++) answers[i] = free.isEmpty() ? BUSY : answer(rivals.get(i), free.get(Math.max(0, dates.getSelectedIndex())));
        filter(); reply(null); show();
    }
    private void filter() {
        String words = simple(search.getText().trim()), place = region.getSelectedIndex() <= 0 ? null : (String) region.getSelectedItem(); int how = strength.getSelectedIndex(), mine = forces.get(team); boolean only = willing.isSelected();
        order.setRowFilter(new RowFilter<TableModel, Integer>() {
            @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) {
                best.ah club = rivals.get(row.getIdentifier()); int gap = forces.get(club) - mine;
                return names.get(club).contains(words) && (place == null || place.equals(region(club))) && (how <= 0 || (gap < -CLOSE ? 1 : gap > CLOSE ? 3 : 2) == how) && (!only || answers[row.getIdentifier()] < REFUSES);
            }
        });
        int n = table.getRowCount(); found.setText(Game.number(n) + (national ? n == 1 ? " seleção" : " seleções" : n == 1 ? " time" : " times")); if (table.getSelectedRow() < 0) select(0); table.repaint();
    }

    // ------------------------------------------------------------------ proposal

    /** The match as it would be. */
    private void show() {
        preview.removeAll();
        if (free.isEmpty()) preview.add(notice("calendar-x", "Sem datas livres", "Todas as datas reservadas para amistosos desta temporada já passaram ou estão ocupadas."));
        else if (rival == null) preview.add(notice("swords", "Escolha um adversário", "Ele aparece aqui, comparado com o seu time."));
        else {
            boolean home = venue.getSelectedIndex() == 1; best.ah host = home ? team : rival, guest = home ? rival : team; int answer = answer(rival, free.get(Math.max(0, dates.getSelectedIndex())));
            JPanel compare = Ui.col(8, compare("Força", "Média dos 11 jogadores mais fortes", host, guest, 11), compare("Defesa", "Média dos 4 melhores laterais e zagueiros", host, guest, 4, 1, 2), compare("Meio", "Média dos 4 melhores meias", host, guest, 4, 3), compare("Ataque", "Média dos 2 melhores atacantes", host, guest, 2, 4));
            best.v ground = host.ev(); JLabel condition = Ui.color(Ui.strong(condition(answer)), tone(answer));
            JPanel facts = Ui.col(6, Ui.pair("Condição", condition), ground == null ? null : Ui.pair("Estádio", Ui.strong(ground.dS())), ground == null ? null : Ui.pair("Capacidade", Ui.strong(Game.number(ground.dW()))), national ? null : Ui.pair("Caixa do clube", Ui.strong(Game.money(team.kb()))));
            Ui.Tabs where = Ui.choices(home ? 1 : 0, n -> { venue.setSelectedIndex(n); changed(); }, "Fora", "Em casa");
            JPanel middle = Ui.col(2, Ui.center(Ui.size(Ui.heading("x"), Theme.SECTION, true)));
            preview.add(Ui.col(12, Ui.heading(AgendaGames.words(day())), Game.duel(host, middle, guest, 56), Ui.row(8, Ui.grow(Ui.muted("Onde jogar")), where), Ui.line(), facts, Ui.line(), compare));
        }
        preview.revalidate(); preview.repaint();
    }
    private static JComponent notice(String icon, String title, String words) { return Ui.col(8, 24, new JLabel(Icons.of(icon, 32, Theme.FAINT)), Ui.heading(title), Ui.paragraph(words)); }
    private static JComponent compare(String name, String hint, best.ah one, best.ah two, int players, Integer... positions) { return Game.versus(name, AgendaGames.force(one, players, positions), AgendaGames.force(two, players, positions), "", hint); }

    private void propose() {
        if (free.isEmpty() || rival == null) return;
        int answer = answer(rival, free.get(dates.getSelectedIndex()));
        if (answer == BUSY) say("calendar-x", Theme.WARNING, rival.getNome() + " já tem jogo em " + AgendaGames.digits(day()) + ". Escolha outra data ou outro time.");
        else if (answer == REFUSES) say("circle-x", Theme.DANGER, rival.getNome() + " não quer jogar no seu estádio, porque tem um nível bem acima do seu. Proponha o jogo fora de casa.");
        else if (answer == 0) book(0);
        else say("hand-coins", Theme.WARNING, rival.getNome() + " quer " + Game.money(answer) + " para jogar. Você aceita pagar?", Ui.button("Agora não", null, () -> reply(null)), Ui.primaryButton("Pagar", "check", () -> book(answer)));
    }
    /** The same steps of Brasfoot after an accepted proposal. */
    private void book(int price) {
        best.ah other = rival; LocalDate date = day(); int number = free.get(dates.getSelectedIndex());
        if (price > 0) team.w(price, -1);
        f.a.b(team, other, venue.getSelectedIndex(), number);
        // A national team that nobody coaches only has a squad after it is called up.
        if (national && !other.jZ()) c.a.SR.s(other.getPais()).z(false);
        filling = true; free.clear(); dates.removeAllItems(); Ui.call(screen, "mK"); filling = false;
        forces.put(other, AgendaGames.force(other)); agenda();
        say("circle-check", Theme.ACCENT, "Amistoso marcado contra " + other.getNome() + " em " + AgendaGames.digits(date) + (price > 0 ? ", por " + Game.money(price) : "") + ".", Ui.button("Ver no calendário", "calendar-days", () -> AgendaScreens.open(date, national)));
    }
    private void say(String icon, Color tone, String words, JButton... choices) {
        JPanel buttons = choices.length == 0 ? null : Ui.grid(choices.length, 8, 0, choices);
        Ui.Card box = Ui.card(10, Ui.row(10, Ui.align(new JLabel(Icons.of(icon, 20, tone)), "start"), Ui.grow(Ui.color(Ui.paragraph(words), Theme.TEXT))), buttons); box.color(Theme.RAISED); box.edge(tone); Ui.pad(box, 12, 12, 12, 12); reply(box);
        propose.setVisible(choices.length < 2);
    }
    private void reply(JComponent box) { reply.removeAll(); propose.setVisible(true); if (box != null) reply.add(box); reply.setVisible(box != null); reply.revalidate(); reply.repaint(); }
}
