package mods;

import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

/** Calendar, friendlies, match reports and the job center. */
final class AgendaScreens {
    private static final int SIDE = 348;
    private static LocalDate wanted;

    private final JComponent screen;
    private final best.ah team;
    private final JTable table;
    /** Brasfoot's own list, which follows the competition chosen in its combo box. */
    private final List<best.I> games;
    private final Map<LocalDate, best.I> byDay = new HashMap<>();
    private final AgendaMonth month;
    private final JPanel day = Ui.panel(new BorderLayout()), coming = Ui.col(0);
    private final JLabel played = Ui.muted(""), record = Ui.strong(""), goals = Ui.strong("");
    private final int[] results = new int[3];
    private final JComponent share = Ui.share(results, Theme.ACCENT, Theme.MUTED, Theme.DANGER);
    private final JButton upcoming = Ui.button("Próximo jogo", "calendar-check", () -> go(AgendaGames.date(this.next)));
    private best.I next;
    private boolean syncing;

    static void register() {
        Screens.add("a.L", (s, v) -> new AgendaScreens(s).calendar(v));
        Screens.add("a.h", AgendaFriendlies::compose); Screens.add("a.d", AgendaFriendlies::compose);
        Screens.add("a.dq", AgendaReport::compose);
        Screens.add("a.gE", AgendaJobs::center); Screens.add("a.gO", AgendaJobs::invitations);
    }
    /** Goes from another page to this day of the calendar. */
    static void open(LocalDate day, boolean national) { wanted = day; Shell.go(() -> Ui.call(Shell.career(), "ad", national)); }

    private AgendaScreens(JComponent screen) {
        this.screen = screen; team = Ui.field(screen, "uk"); table = Ui.field(screen, "vN"); games = Ui.field(screen, "vL");
        month = new AgendaMonth(false, team, this::mark, this::select, Ui.button("Hoje", null, () -> go(AgendaGames.today())), upcoming);
    }

    private void calendar(View v) {
        // The same screen belongs to two sections, and the calendar of another team to none: it has no sibling pages.
        Boolean national = mine(); screen.putClientProperty("mods.place", national == null ? new String[] { "Agenda", null } : national ? new String[] { "Seleção", "Calendário da seleção" } : new String[] { "Agenda", "Jogos do seu time" });
        JComboBox<?> cup = Ui.input(Ui.<JComboBox<?>>field(screen, "va")); JLabel name = Ui.field(screen, "vf"); name.setText(team.getNome()); Ui.muted(name).setIcon(Game.crest(team, 22));
        ListCellRenderer<Object> names = new DefaultListCellRenderer() { @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) { return super.getListCellRendererComponent(list, value instanceof best.at ? ((best.at) value).getNome() : "Todas as competições", index, selected, focused); } };
        @SuppressWarnings("unchecked") JComboBox<Object> combo = (JComboBox<Object>) cup; combo.setRenderer(names);
        Tables.layout(table).fixed("Data", "Data", 104, null).grow(1, "Mandante", 160, null).right().fixed(2, "Placar", 120, null).with(figures()).grow(3, "Visitante", 160, null).grow("Competição", "Competição", 130, null).left().fixed("Público", "Público", 84, null).with(figures()).above(760).fixed("Renda", "Renda", 84, null).above(680).apply();
        table.getSelectionModel().addListSelectionListener(e -> { int row = table.getSelectedRow(); if (!e.getValueIsAdjusting() && !syncing && row >= 0) { LocalDate date = AgendaGames.date(games.get(row)); month.show(date); describe(date); } });
        // Brasfoot's listener fills the list first; it does not tell the table.
        cup.addActionListener(e -> SwingUtilities.invokeLater(this::refresh));

        CardLayout ways = new CardLayout(); JPanel main = Ui.panel(ways); main.add(Ui.card(0, Ui.grow(month)), "0");
        main.add(Ui.sheet(Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(screen, "ut"), table), Ui.empty("calendar-x", "Nenhum jogo marcado", "Os jogos aparecem aqui quando as competições forem sorteadas."))), "1");
        JPanel numbers = Ui.card("Desempenho", played, share, Ui.row(8, Ui.grow(record), goals));
        Ui.Card list = Ui.sheet(Ui.heading("Próximos jogos"), Ui.pad(coming, 0, 8, 8, 8));
        JPanel side = new JPanel(new Flex(true, 16)) {
            /** Shows as many of the next matches as there is room for. */
            @Override public void doLayout() {
                int lines = (getHeight() - day.getPreferredSize().height - numbers.getPreferredSize().height - 32 - 64) / 46;
                for (int i = 0; i < coming.getComponentCount(); i++) coming.getComponent(i).setVisible(i < lines);
                numbers.setVisible(lines >= -2); list.setVisible(coming.getComponentCount() > 0 && lines > 1); super.doLayout();
            }
        };
        list.setMinimumSize(new Dimension(0, 0)); side.setMinimumSize(new Dimension(0, 0)); side.setOpaque(false); side.add(day); side.add(numbers); side.add(Ui.grow(list));
        v.page("Calendário").subtitle(name).close(Ui.<JButton>field(screen, "vm")).actions(Ui.choices(0, n -> ways.show(main, String.valueOf(n)), "Mês", "Lista"), Ui.width(cup, 220))
            .body(Ui.row(16, Ui.grow(Ui.align(main, "fill")), Ui.width(Ui.align(side, "fill"), SIDE)));
        refresh(); if (wanted != null) { go(wanted); wanted = null; }
    }

    /** Score, in the color of the result, and attendance. */
    private TableCellRenderer figures() {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                best.I game = (best.I) value; int[] shootout = game.hQ(); boolean score = t.convertColumnIndexToModel(column) == 2;
                String text = !score ? game.hU() > 0 ? Game.number(game.hU()) : "" : !game.e() ? "x" : AgendaGames.score(game) + (shootout[0] >= 0 && shootout[1] >= 0 ? " (" + shootout[0] + " x " + shootout[1] + ")" : "");
                super.getTableCellRendererComponent(t, text, selected, false, row, column); setForeground(score && game.e() ? AgendaGames.outcomeColor(AgendaGames.outcome(game, team)) : Theme.TEXT); if (score) setFont(Theme.font(Theme.BODY, true)); return this;
            }
        };
    }
    private AgendaMonth.Mark mark(LocalDate date) { AgendaMonth.Mark mark = new AgendaMonth.Mark(); mark.game = byDay.get(date); mark.next = mark.game != null && mark.game == next; return mark; }

    /** Everything that depends on the competition. */
    private void refresh() {
        byDay.clear(); for (best.I game : games) byDay.put(AgendaGames.date(game), game);
        next = AgendaGames.next(games); upcoming.setEnabled(next != null); Arrays.fill(results, 0); int scored = 0, taken = 0, total = 0;
        for (best.I game : games) if (game.e()) { boolean home = AgendaGames.home(game, team); results[1 - AgendaGames.outcome(game, team)]++; scored += home ? game.hu() : game.hw(); taken += home ? game.hw() : game.hu(); total++; }
        played.setText(total == 0 ? "Nenhum jogo ainda" : total == 1 ? "1 jogo" : total + " jogos"); record.setText(results[0] + " V   " + results[1] + " E   " + results[2] + " D"); record.setToolTipText("Vitórias, empates e derrotas");
        goals.setText("Gols " + scored + " a " + taken); goals.setToolTipText("Gols feitos e sofridos"); share.repaint();
        coming.removeAll(); int shown = 0;
        for (best.I game : games) if (!game.e() && game != next && shown++ < 8) coming.add(AgendaGames.line(game, team, "Ver este dia", () -> go(AgendaGames.date(game))));
        syncing = true; ((AbstractTableModel) table.getModel()).fireTableDataChanged(); syncing = false;
        go(next != null ? AgendaGames.date(next) : games.isEmpty() ? AgendaGames.today() : AgendaGames.date(games.get(games.size() - 1)));
    }
    private void go(LocalDate date) { month.show(date); select(date); }
    private void select(LocalDate date) {
        describe(date); int row = games.indexOf(byDay.get(date)); syncing = true;
        if (row < 0) table.clearSelection(); else { table.setRowSelectionInterval(row, row); Rectangle r = table.getCellRect(row, 0, true); r.grow(0, 5 * table.getRowHeight()); table.scrollRectToVisible(r); }
        syncing = false;
    }

    /** The card of the chosen day. */
    private void describe(LocalDate date) {
        best.I game = byDay.get(date); day.removeAll(); day.add(game == null ? freeDay(date) : matchDay(date, game)); day.revalidate(); day.repaint();
    }
    private JComponent matchDay(LocalDate date, best.I game) {
        boolean done = game.e(); int outcome = AgendaGames.outcome(game, team); String shootout = done ? AgendaGames.penalties(game) : null;
        JLabel chip = done ? Ui.chip(AgendaGames.outcomeName(outcome), AgendaGames.outcomeColor(outcome)) : Ui.chip(game == next ? "Próximo jogo" : "A jogar", game == next ? Theme.ACCENT : Theme.MUTED);
        JPanel facts = Ui.col(6, Ui.pair("Competição", Ui.strong(game.hy().getNome()))); String round = AgendaGames.round(game);
        if (!round.equals("-")) facts.add(Ui.pair("Fase", Ui.strong(round)));
        if (stadium(game) != null) facts.add(Ui.pair("Estádio", Ui.strong(stadium(game))));
        if (done && game.hU() > 0) facts.add(Ui.pair("Público e renda", Ui.strong(Game.number(game.hU()) + (game.hN() > 0 ? ", " + Game.shortMoney(game.hN()) : ""))));
        return Ui.card(14, Ui.row(8, Ui.grow(Ui.heading(AgendaGames.words(date))), chip), Game.duel(game.hc(), Ui.center(Ui.size(Ui.heading(done ? AgendaGames.score(game) : "x"), done ? Theme.NUMBER : Theme.SECTION, true)), game.hd(), 52),
            shootout == null ? null : Ui.center(Ui.muted(shootout)), Ui.line(), facts, done ? Ui.button("Ver súmula", "clipboard-list", () -> report(game)) : null);
    }
    private static String stadium(best.I game) { return game.ev() != null ? game.ev().dS() : game.ik(); }
    /** Brasfoot opens the report of the match it has in hand, which its table normally chooses. */
    private void report(best.I game) { Ui.call(screen, "f", game); Ui.call(screen, "mZ"); }
    private JComponent freeDay(LocalDate date) {
        Boolean national = mine(); boolean open = false;
        if (national != null) for (Object n : national ? f.a.M(team) : f.a.L(team)) open |= AgendaGames.date((Integer) n).equals(date);
        String words = games.isEmpty() ? "Nenhum jogo marcado nesta temporada." : open ? "O time está livre e a data aceita amistoso." : "Sem jogo neste dia.";
        return Ui.card(12, Ui.heading(AgendaGames.words(date)), Ui.paragraph(words), open ? Ui.button("Marcar amistoso", "calendar-plus", () -> AgendaFriendlies.open(date, national)) : null);
    }
    /** Whether the team is the national team of the player, their club, or (null) somebody else's. */
    private Boolean mine() {
        JComponent career = Shell.career(); best.ah club = career == null ? null : Ui.field(career, "zu");
        if (club == null || club.ka() == null) return null;
        return club.ka().fg() == team ? Boolean.FALSE : club.ka().jo() == team ? Boolean.TRUE : null;
    }
}
