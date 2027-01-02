package mods;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.*;

/** What comes after every match (a.hk): the results, one match in detail, the standings and the best of the round. */
final class MatchRound {
    private static final int WIDE = 860, HIGH = 800;
    private final JComponent s;
    private final JComboBox<?> cups;
    private final List<components.V> lines = new ArrayList<>();
    private final MatchParts.Feed feed = new MatchParts.Feed(false);
    private final MatchParts.Numbers numbers = new MatchParts.Numbers();
    private final JPanel top = Ui.panel(new BorderLayout()), detail, side;
    private final JLabel[] clubs = { Ui.strong(""), Ui.strong("") };
    private final JComponent[] teams = new JComponent[2];
    private final JTable games;
    private JComponent standings, highlights;
    private boolean wide, high, syncing, queued;
    private int tab, sideTab;
    private Object shownTable;

    private MatchRound(JComponent screen) {
        s = screen; cups = Ui.input(Ui.<JComboBox<?>>field(s, "va"));
        detail = new JPanel(new Flex(false, 16)) { @Override public void doLayout() { if (wide != getWidth() >= WIDE) { wide = !wide; arrangeDetail(); } super.doLayout(); } };
        side = new JPanel(new Flex(true, 12)) { @Override public void doLayout() { if (high != getHeight() >= HIGH) { high = !high; arrangeSide(); } super.doLayout(); } };
        detail.setOpaque(false); side.setOpaque(false);
        games = new JTable(new AbstractTableModel() {
            @Override public int getRowCount() { return lines.size(); }
            @Override public int getColumnCount() { return 1; }
            @Override public Object getValueAt(int row, int column) { return lines.get(row); }
        }) {
            /** The names of the divisions are not matches: the arrows jump over them. */
            @Override public void changeSelection(int row, int column, boolean toggle, boolean extend) {
                int step = row < getSelectedRow() ? -1 : 1; while (row >= 0 && row < lines.size() && lines.get(row).tR() == null) row += step;
                if (row >= 0 && row < lines.size()) super.changeSelection(row, column, false, false);
            }
        };
    }

    static void open(JComponent s, View v) {
        MatchRound r = new MatchRound(s); r.compose(); JButton next = Ui.primary(Ui.<JButton>field(s, "zK"), "Continuar", "arrow-right");
        v.full("Resultados da rodada").actions(button(s, "HS", "Tabelas", "table-2"), button(s, "Lc", "Time da rodada", "shirt"), button(s, "La", "Opções", "settings"), button(s, "Lb", "Pedir demissão", "door-open"), Ui.width(next, 138)).enter(next)
            .body(new JPanel(new Flex(false, 16)) {
                { setOpaque(false); add(Ui.align(r.list(), "fill")); add(Ui.grow(Ui.align(Ui.col(16, r.top, Ui.grow(r.detail)), "fill"))); add(Ui.align(r.side, "fill")); }
                @Override public void doLayout() { boolean big = getWidth() >= 1500; Ui.width((JComponent) getComponent(0), big ? 370 : 340); Ui.width((JComponent) getComponent(2), big ? 400 : 340); super.doLayout(); }
            });
    }
    private static JButton button(JComponent s, String field, String text, String icon) { return Ui.quiet(Ui.<JButton>field(s, field), text, icon); }

    private void compose() {
        Tables.layout(games).grow(0, "", 200, null).with(new MatchParts.Line()).apply(); Tables.rows(games, 34); games.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // The Enter key is the one that continues.
        games.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "none");
        games.getSelectionModel().addListSelectionListener(e -> { int row = games.getSelectedRow(); if (syncing || e.getValueIsAdjusting() || row < 0 || lines.get(row).tR() == null) return; Ui.call(s, "a", lines.get(row), lines.get(row).tR()); showMatch(); });
        teams[0] = team(0, "Lr", "zf"); teams[1] = team(1, "Ls", "zg");
        for (String field : new String[] { "Cg", "Dy", "Dz" }) Ui.muted(Ui.<JLabel>field(s, field));
        Ui.<JTable>field(s, "DG").setVisible(false); chooseOwn();
        // Brasfoot answers the same event, and may do it after this listener.
        cups.addActionListener(e -> { if (!queued) { queued = true; EventQueue.invokeLater(() -> { queued = false; showGames(); }); } });
        arrangeDetail(); showGames();
    }
    /** Brasfoot shows the match of the player beside the list of another state or country: here the list follows the match. */
    private void chooseOwn() {
        best.I own = Ui.field(s, "KS"); if (own == null) return;
        best.at cup = own.hy();
        for (int i = 0; i < cups.getItemCount(); i++) { Object item = cups.getItemAt(i); if (i != cups.getSelectedIndex() && (item == cup || item != null && (item == cup.iq() || item == cup.ir()))) { cups.setSelectedIndex(i); break; } }
        List<?> shown = Ui.field(s, "KU"); for (int i = 0; i < shown.size(); i++) if (((components.V) shown.get(i)).tR() == own) { Ui.call(s, "f", i, true); return; }
    }
    private JComponent list() { return Ui.sheet(cups, Ui.table(games)); }

    // ------------------------------------------------------------------ the matches

    private void showGames() {
        syncing = true; lines.clear(); for (Component c : Ui.<JPanel>field(s, "xb").getComponents()) lines.add((components.V) c);
        ((AbstractTableModel) games.getModel()).fireTableDataChanged(); Object now = Ui.field(s, "KY");
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).tR() != null && lines.get(i).tR() == now) { games.setRowSelectionInterval(i, i); int row = i; EventQueue.invokeLater(() -> games.scrollRectToVisible(games.getCellRect(Math.min(lines.size() - 1, row + 4), 0, true))); }
        syncing = false; highlights = highlights(); shownTable = null; showMatch();
    }

    // ------------------------------------------------------------------ one match

    private void showMatch() {
        best.I game = Ui.field(s, "KY"); if (game == null) return;
        JLabel place = Ui.field(s, "Cg"), crowd = Ui.field(s, "Dy"), income = Ui.field(s, "Dz"); String round = AgendaGames.round(game), shootout = AgendaGames.penalties(game), leg = MatchParts.firstLeg(game);
        Ui.icon(place, "stadium", 15); Ui.icon(crowd, "users", 15); Ui.icon(income, "banknote", 15); if (game.hU() > 0) crowd.setText(Game.number(game.hU()));
        for (JLabel l : new JLabel[] { place, crowd, income }) l.setVisible(!l.getText().isEmpty() && !l.getText().equals("n/i"));
        String cup = game.hy().getNome() + (round.equals("-") ? "" : ", " + round); JPanel score = Ui.col(0, Ui.center(Ui.size(Ui.heading(AgendaGames.score(game)), 36, true)), shootout == null ? null : Ui.center(Ui.muted(shootout)));
        top.removeAll(); top.add(Ui.card(10, Game.duel(game.hc(), score, game.hd(), 48), Ui.center(Ui.muted(leg == null ? cup : cup + ". " + leg)), Ui.row(18, Ui.fill(), place, crowd, income, Ui.fill())));
        for (int i = 0; i < 2; i++) { best.ah club = i == 0 ? game.hc() : game.hd(); clubs[i].setText(club.getNome()); clubs[i].setIcon(Game.crest(club, 20)); clubs[i].setIconTextGap(8); teams[i].repaint(); }
        feed.show(game); numbers.show(game); feed.scrollRectToVisible(new Rectangle(0, 0, 1, 1)); top.revalidate(); top.repaint(); showTable(game);
    }
    private JComponent team(int n, String field, String scroll) {
        JTable table = Ui.field(s, field); Tables.rows(table, 28); Tables.layout(table).grow(0, "", 150, null).with(new Player(n)).hide(1).hide(2).apply(); table.setFocusable(false);
        return Ui.sheet(Ui.row(8, Ui.grow(clubs[n]), Ui.size(Ui.muted("Nota"), Theme.CAPTION, false)), Ui.table(Ui.<JScrollPane>field(s, scroll), table));
    }
    private void arrangeDetail() {
        detail.removeAll(); JComponent events = Ui.sheet(Ui.heading("Lances"), Ui.scrollColumn(feed)), figures = Ui.card(0, numbers);
        if (wide) { detail.add(Ui.width(Ui.grow(Ui.align(teams[0], "fill"), 0), 240)); detail.add(Ui.grow(Ui.align(Ui.col(16, Ui.grow(events), figures), "fill"))); detail.add(Ui.width(Ui.grow(Ui.align(teams[1], "fill"), 0), 240)); }
        else {
            JComponent[] pages = { Ui.grow(events), figures, Ui.grow(Ui.row(12, Ui.grow(Ui.width(Ui.align(teams[0], "fill"), 0)), Ui.grow(Ui.width(Ui.align(teams[1], "fill"), 0)))) };
            java.util.function.Consumer<Integer> show = n -> { tab = n; for (int i = 0; i < pages.length; i++) pages[i].setVisible(i == n); detail.revalidate(); detail.repaint(); }; show.accept(tab);
            detail.add(Ui.grow(Ui.align(Ui.col(10, Ui.row(0, Ui.choices(tab, show, "Lances", "Números", "Escalações")), pages[0], pages[1], pages[2]), "fill")));
        }
        detail.revalidate(); detail.repaint();
    }
    /** A player with goals, cards and grade, or a change. */
    private final class Player extends JComponent implements TableCellRenderer, Tables.Custom {
        private final int team; private components.i line; private Color back; private boolean last;
        Player(int team) { this.team = team; }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { line = (components.i) value; back = Tables.rowColor(table, row, false); last = row == table.getRowCount() - 1; return this; }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(), base = h / 2 + 5; best.F player = line.fb(); boolean in = line.tq(), out = line.tr(); g.setColor(player == null ? Theme.SURFACE : back); g.fillRect(0, 0, w, h);
            if (player == null) { if (line.to() && !last) AgendaGames.text(this, g, "Substituições", Theme.BODY, true, Theme.TEXT, 14, base, w); return; }
            if (in || out) Icons.of(in ? "arrow-right" : "arrow-left", 14, in ? Theme.ACCENT : Theme.DANGER).paintIcon(this, g, 13, (h - 14) / 2);
            else AgendaGames.text(this, g, best.aq.rI[MatchParts.place(player)], Theme.CAPTION, true, Theme.MUTED, 14, base, 20);
            double grade = player.gk(); String text = out ? "" : grade < 2 ? "-" : grade >= 10 ? "10" : String.format(AgendaGames.BRAZIL, "%.1f", grade); int right = w - 14;
            AgendaGames.text(this, g, text, Theme.BODY, true, grade >= 7.5 ? Theme.ACCENT : grade >= 2 && grade < 5 ? Theme.DANGER : Theme.TEXT, right - getFontMetrics(Theme.font(Theme.BODY, true)).stringWidth(text), base, 40); right -= 32;
            best.I game = Ui.field(s, "KY"); if (!out) for (Object x : game.hE()) { best.A event = (best.A) x; if (event.eo() != player || event.b() > MatchParts.INJURY || MatchParts.ownGoal(event)) continue; right -= 16; MatchParts.icon(event, 13).paintIcon(this, g, right, (h - 13) / 2); }
            String when = in ? line.tp().replaceAll(" - .*", "").replace("interv.", "intervalo") : ""; int long1 = when.isEmpty() ? 0 : getFontMetrics(Theme.font(Theme.CAPTION, false)).stringWidth(when) + 6; String name = Ui.shorten(getFontMetrics(Theme.font(Theme.BODY, false)), player.getNome(), right - 38 - long1);
            AgendaGames.text(this, g, name, Theme.BODY, false, out ? Theme.MUTED : Theme.TEXT, 34, base, w); if (in) AgendaGames.text(this, g, when, Theme.CAPTION, false, Theme.MUTED, 34 + getFontMetrics(Theme.font(Theme.BODY, false)).stringWidth(name) + 6, base, 80);
        }
    }

    // ------------------------------------------------------------------ the standings

    private static final class Place { best.ah club; int now, before; int[] n; }

    /** The group of the chosen match; the same table stays while the matches belong to it. */
    private void showTable(best.I game) {
        best.L phase = game.ht(); List<?> group = null;
        if (phase instanceof f.s) { f.s league = (f.s) phase; group = league.yK(); for (Object x : league.yQ()) { List<?> some = ((best.G) x).gR(); if (some.contains(game.hc())) group = some; } }
        Object key = group == null ? phase : group; if (key == shownTable) return;
        shownTable = key; standings = group == null || group.isEmpty() ? null : standings((f.s) phase, group); arrangeSide();
    }
    private void arrangeSide() {
        side.removeAll();
        if (standings == null) side.add(highlights);
        else if (high) { side.add(Ui.grow(standings)); side.add(Ui.space(0, 4)); side.add(highlights); }
        else { side.add(Ui.row(0, Ui.choices(sideTab, n -> { sideTab = n; arrangeSide(); }, "Classificação", "Destaques"))); side.add(sideTab == 0 ? Ui.grow(standings) : highlights); }
        side.revalidate(); side.repaint();
    }
    private static JComponent standings(f.s phase, List<?> group) {
        List<Place> places = new ArrayList<>(); List<int[]> old = new ArrayList<>(); int mine = -1;
        for (Object x : group) { Place p = new Place(); p.club = (best.ah) x; p.now = places.size() + 1; p.n = p.club.d(phase); if (mine < 0 && MatchParts.human(p.club)) mine = places.size(); places.add(p); old.add(before(phase, p)); }
        for (int i = 0; i < places.size(); i++) {
            int better = 0, same = 0; for (int[] other : old) { int c = ahead(other, old.get(i)); if (c > 0) better++; else if (c == 0) same++; }
            // Clubs that were level had no order between them: the nearest of their places counts.
            places.get(i).before = Math.max(better + 1, Math.min(better + same, places.get(i).now));
        }
        JTable table = new JTable(new AbstractTableModel() {
            @Override public int getRowCount() { return places.size(); }
            @Override public int getColumnCount() { return 7; }
            @Override public String getColumnName(int column) { return new String[] { "", "+", "Time", "P", "J", "V", "SG" }[column]; }
            @Override public Object getValueAt(int row, int column) { Place p = places.get(row); return column == 0 ? (Object) p.now : column == 1 ? p : column == 2 ? p.club.getNome() : (Object) p.n[column == 6 ? 7 : column - 3]; }
        }) { @Override public void changeSelection(int row, int column, boolean toggle, boolean extend) {} };
        DefaultTableCellRenderer name = new DefaultTableCellRenderer() { @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) { super.getTableCellRendererComponent(t, value, selected, false, row, column); setIcon(Game.crest(places.get(row).club, 18)); return this; } };
        Tables.layout(table).fixed(0, "", 36, null).fixed(1, "", 34, null).with(new Move()).grow("Time", "Time", 110, null).with(name).fixed("P", "P", 36, "Pontos").fixed("J", "J", 34, "Jogos").fixed("V", "V", 34, "Vitórias").above(360).fixed("SG", "SG", 40, "Saldo de gols").apply();
        Tables.rows(table, Tables.COMPACT); table.setFocusable(false); table.getTableHeader().setReorderingAllowed(false); if (mine >= 0) { table.setRowSelectionInterval(mine, mine); int row = mine; EventQueue.invokeLater(() -> table.scrollRectToVisible(table.getCellRect(Math.min(places.size() - 1, row + 3), 0, true))); }
        int played = 0; for (Place p : places) played = Math.max(played, p.n[1]);
        return Ui.sheet(Ui.row(8, Ui.heading("Classificação"), Ui.fill(), Ui.muted(played == 1 ? "1 jogo" : played + " jogos")), Ui.table(table));
    }
    /** The numbers of a club without the match it has just played, in the order that decides a league: points, wins, balance and goals. */
    private static int[] before(f.s phase, Place p) {
        int[] v = { p.n[0], p.n[2], p.n[7], p.n[5] };
        for (Object x : c.a.SR.S()) {
            best.I game = (best.I) x; if (game.ht() != phase || game.hc() != p.club && game.hd() != p.club) continue;
            int own = game.hc() == p.club ? game.hu() : game.hw(), other = game.hu() + game.hw() - own; v[0] -= own > other ? 3 : own == other ? 1 : 0; v[1] -= own > other ? 1 : 0; v[2] -= own - other; v[3] -= own;
        }
        return v;
    }
    private static int ahead(int[] one, int[] other) { for (int i = 0; i < one.length; i++) if (one[i] != other[i]) return one[i] - other[i]; return 0; }
    /** How many places a club went up or down in this round. */
    private static final class Move extends JComponent implements TableCellRenderer, Tables.Custom {
        private int places; private Color back;
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { Place p = (Place) value; places = p.before - p.now; back = Tables.rowColor(table, row, selected); setToolTipText(places == 0 ? null : (places > 0 ? "Subiu " : "Caiu ") + Math.abs(places) + (Math.abs(places) == 1 ? " posição" : " posições")); return this; }
        @Override protected void paintComponent(Graphics g) {
            int h = getHeight(); g.setColor(back); g.fillRect(0, 0, getWidth(), h); if (places == 0) return;
            Color tone = places > 0 ? Theme.ACCENT : Theme.DANGER; Icons.of(places > 0 ? "chevron-up" : "chevron-down", 14, tone).paintIcon(this, g, 2, (h - 14) / 2); AgendaGames.text(this, g, String.valueOf(Math.abs(places)), Theme.CAPTION, true, tone, 17, h / 2 + 4, 20);
        }
    }

    // ------------------------------------------------------------------ the best of the round

    private JComponent highlights() {
        best.F star = null, scorer = null; best.ah starClub = null, scorerClub = null; best.I rout = null, crowd = null; Map<best.F, Integer> scored = new IdentityHashMap<>(); int goals = 0, played = 0; List<best.ah> through = new ArrayList<>();
        for (components.V line : lines) {
            best.I game = line.tR(); if (game == null) continue;
            played++; goals += game.hu() + game.hw(); int gap = Math.abs(game.hu() - game.hw());
            if (gap > (rout == null ? 1 : Math.abs(rout.hu() - rout.hw()))) rout = game;
            if (game.hU() > (crowd == null ? 0 : crowd.hU())) crowd = game;
            for (int n = 0; n < 2; n++) { best.ah club = n == 0 ? game.hc() : game.hd(); List<Object> all = new ArrayList<>(n == 0 ? game.hl() : game.hm()); all.addAll((List<?>) Ui.call(game, n == 0 ? "ie" : "if")); for (Object x : all) if (((best.F) x).gk() > (star == null ? 2 : star.gk())) { star = (best.F) x; starClub = club; } }
            for (Object x : game.hE()) { best.A event = (best.A) x; if (event.b() == MatchParts.GOAL && !MatchParts.ownGoal(event) && event.eo() != null && scored.merge(event.eo(), 1, Integer::sum) > Math.max(1, scorer == null ? 0 : scored.get(scorer))) { scorer = event.eo(); scorerClub = event.cu(); } }
            best.ah winner = winner(game); if (winner != null) through.add(winner);
        }
        JPanel list = Ui.col(12); list.add(Ui.heading("Destaques"));
        if (star != null) list.add(fact(Game.crest(starClub, 24), "Melhor nota", star.getNome() + ", " + (star.gk() >= 10 ? "10" : String.format(AgendaGames.BRAZIL, "%.1f", star.gk()))));
        if (scorer != null) list.add(fact(Game.crest(scorerClub, 24), "Mais gols", scorer.getNome() + ", " + scored.get(scorer)));
        if (rout != null) list.add(fact(Icons.of("volleyball", 20, Theme.MUTED), "Maior goleada", rout.hc().getNome() + " " + AgendaGames.score(rout) + " " + rout.hd().getNome()));
        if (crowd != null) list.add(fact(Icons.of("users", 20, Theme.MUTED), "Maior público", Game.number(crowd.hU()) + ", " + crowd.hc().getNome() + " x " + crowd.hd().getNome()));
        if (played > 1) list.add(fact(Icons.of("chart-column", 20, Theme.MUTED), "Média de gols", String.format(AgendaGames.BRAZIL, "%.1f por jogo", goals / (double) played)));
        if (through.isEmpty() || Ui.<best.I>field(s, "KY").ht() instanceof f.s) return Ui.card(0, list);
        JPanel names = Ui.col(0); for (best.ah club : through) { JLabel l = MatchParts.human(club) ? Ui.strong(club.getNome()) : Ui.text(club.getNome()); l.setIcon(Game.crest(club, 20)); l.setIconTextGap(9); names.add(Ui.height(l, 30)); }
        return Ui.grow(Ui.col(16, Ui.card(0, list), Ui.grow(Ui.sheet(Ui.heading(through.size() == 1 ? "Quem venceu" : "Quem passou"), Ui.scrollColumn(Ui.pad(names, 0, 18, 12, 18))))));
    }
    private static JComponent fact(Icon icon, String name, String value) { JLabel text = Ui.strong(value); text.setToolTipText(value); return Ui.row(12, Ui.width(Ui.center(new JLabel(icon)), 26), Ui.grow(Ui.width(Ui.col(0, Ui.muted(name), text), 0))); }
    /** Who won a tie that ended in this match, or null. */
    private static best.ah winner(best.I game) {
        if (!(game.ht() instanceof f.z) || AgendaGames.round(game).contains("1º jogo")) return null;
        int[] p = game.hQ(); int home = game.hu() + (game.hO() ? game.hL() : 0), away = game.hw() + (game.hO() ? game.hK() : 0); if (p[0] >= 0 && p[1] >= 0) { home = p[0]; away = p[1]; }
        return home > away ? game.hc() : away > home ? game.hd() : null;
    }
}
