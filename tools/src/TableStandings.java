package mods;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

/**
 * The standings of every competition (a.ay): who plays for what, the games of each round, the ties of the cups and their history.
 * Brasfoot still chooses the competition and the phase; this only draws what it has chosen.
 */
final class TableStandings {
    private static final int WIDE = 1500;
    private static final String[] ZONES = { "cinza", "verde", "amarelo", "vermelho", "azul", "ciano", "creme", "rosa" };
    private static final String[][] SCORERS = { { "xj", "xo", "xt" }, { "xk", "xp", "xu" }, { "xl", "xq", "xv" }, { "xm", "xr", "xw" }, { "xn", "xs", "xx" } };
    private static final String[][] RATINGS = { { "xO", "xY", "xT" }, { "xP", "xZ", "xU" }, { "xQ", "ya", "xV" }, { "xR", "yb", "xW" }, { "xS", "yc", "xX" } };

    private final JComponent s;
    private final JComboBox<?> cups, phases;
    private final JPanel chooser = Ui.row(10), stats, body;
    private JComponent main, games;
    private boolean wide, queued, statsTab;
    private best.L shown;
    private int from = -1;

    TableStandings(JComponent screen) {
        s = screen; cups = Ui.input(Ui.<JComboBox<?>>field(s, "va")); phases = Ui.field(s, "xz"); stats = stats();
        body = new JPanel(new Flex(false, 16)) {
            @Override public void doLayout() { if (wide != getWidth() >= WIDE) { wide = !wide; arrange(); } super.doLayout(); }
        };
        body.setOpaque(false);
    }

    void open(View v) {
        cups.addActionListener(e -> later()); phases.addActionListener(e -> later()); refresh();
        v.page("Tabelas").close(Ui.<JButton>field(s, "vm")).subtitle("Temporada " + Ui.<JLabel>field(s, "xN").getText()).actions(categories())
            .body(Ui.col(16, chooser, Ui.grow(body)));
    }
    private JComponent categories() {
        String[][] all = { { "uY", "Nacional" }, { "uX", "Internacional" }, { "uW", "Estadual" }, { "uZ", "Seleções" }, { "xy", "Regional" } }; Ui.Tabs tabs = Ui.choices();
        for (int i = 0; i < all.length; i++) {
            JButton b = Ui.field(s, all[i][0]); List<?> inside = b.isVisible() ? best.at.a(i, false, 0) : Collections.emptyList();
            if (!inside.isEmpty()) tabs.add(all[i][1], null, inside.contains(cups.getSelectedItem()), () -> Ui.click(b));
        }
        return tabs;
    }
    /** Brasfoot fills its lists item by item, and each one selects something: one drawing at the end is enough. */
    private void later() {
        if (queued) return;
        queued = true; SwingUtilities.invokeLater(() -> { queued = false; refresh(); });
    }

    private void refresh() {
        best.at cup = (best.at) cups.getSelectedItem(); boolean loaded = cup != null && Ui.field(s, "wY") == cup;
        best.L phase = loaded && Ui.field(s, "wX") != null ? Ui.field(s, "wV") : null;
        if (phase != shown) { shown = phase; from = -1; }
        choose(cup, loaded); games = null;
        if (phase instanceof f.z) main = knockout(cup);
        else if (phase instanceof f.s) main = league(cup, (f.s) phase);
        else main = Ui.sheet(head(cup, null), Ui.empty("table-2", "Ainda não definido", "Esta fase aparece aqui assim que os times forem conhecidos."));
        stats.setVisible(loaded); if (loaded) tidy();
        arrange();
    }
    private void arrange() {
        body.removeAll(); body.add(Ui.grow(Ui.align(main, "fill")));
        if (games == null || wide) { if (games != null) body.add(Ui.width(Ui.grow(Ui.align(games, "fill"), 0), 420)); body.add(Ui.width(Ui.grow(Ui.align(stats, "fill"), 0), wide ? 400 : 320)); }
        else {
            Ui.Tabs tabs = Ui.choices(statsTab ? 1 : 0, n -> { statsTab = n == 1; arrange(); }, "Jogos", "Estatísticas");
            body.add(Ui.width(Ui.align(Ui.col(10, Ui.row(0, tabs), Ui.grow(statsTab ? stats : games)), "fill"), 400));
        }
        names(); body.revalidate(); body.repaint();
    }

    // ------------------------------------------------------------------ competition and phase

    private void choose(best.at cup, boolean loaded) {
        chooser.removeAll(); List<best.at> all = new ArrayList<>(), near = new ArrayList<>();
        for (int i = 0; i < cups.getItemCount(); i++) { best.at t = (best.at) cups.getItemAt(i); all.add(t); if (cup != null && place(t) != null && place(t) == place(cup)) near.add(t); }
        if (all.size() <= 6) near = all; else chooser.add(Ui.width(cups, 300));
        if (near.size() > 1 && near.size() <= 6) {
            Ui.Tabs tabs = Ui.choices(); for (best.at t : near) tabs.add(near == all && place(t) == null ? t.getNome() : t.getNome().replaceFirst("^.* - ", ""), null, t == cup, () -> cups.setSelectedItem(t));
            chooser.add(tabs);
        }
        chooser.add(Ui.fill());
        if (loaded && phases.isVisible() && phases.getItemCount() > 1) {
            String[] names = new String[phases.getItemCount()]; for (int i = 0; i < names.length; i++) names[i] = ((components.y) phases.getItemAt(i)).tZ().replace("vagas ascenso", "de acesso");
            chooser.add(Ui.muted("Fase")); chooser.add(Ui.choices(phases.getSelectedIndex(), n -> phases.setSelectedIndex(n), names));
        }
        chooser.revalidate(); chooser.repaint();
    }
    /** The country or the state that organizes it. */
    private static Object place(best.at cup) { return cup.iq() != null ? cup.iq() : cup instanceof f.f ? ((f.f) cup).yg() : cup.ir(); }

    private JComponent head(best.at cup, String note) {
        JLabel champion = null;
        if (cup != null && cup.cS() != null) { champion = Ui.strong("Campeão: " + cup.cS().getNome()); champion.setIcon(Icons.of("trophy", 16, Theme.WARNING)); champion.setIconTextGap(8); }
        return Ui.row(12, Ui.heading(cup == null ? "Nenhuma competição" : cup.getNome()), note == null ? null : Ui.muted(note), Ui.fill(), champion);
    }

    // ------------------------------------------------------------------ league

    private static final class Line { best.ah club; int place, zone; int[] n; String form; }

    private JComponent league(best.at cup, f.s phase) {
        List<Round> rounds = rounds(phase); Map<best.ah, StringBuilder> form = new IdentityHashMap<>();
        for (Round r : rounds) for (best.I g : r.games) if (g.e()) { result(form, g.hc(), g.hu() - g.hw()); result(form, g.hd(), g.hw() - g.hu()); }
        Map<String, Color> legend = new LinkedHashMap<>(); List<?> groups = phase.yQ();
        int played = Math.max(0, Math.min(phase.zb() - 1, phase.yG())); games = games(rounds, played);
        JComponent table, head = head(cup, played == 0 ? "Ainda não começou" : played >= phase.yG() ? "Fase encerrada" : "Rodada " + played + " de " + phase.yG());
        if (groups.size() < 2) table = Ui.table(table(lines(cup, phase, groups.isEmpty() ? phase.yK() : ((best.G) groups.get(0)).gR(), form, legend), false));
        else {
            JPanel all = new Flow(372, 16, 16); boolean letters = cup.b() != 1 && cup.b() != 3 && groups.size() <= 26;
            for (int i = 0; i < groups.size(); i++) {
                JTable t = table(lines(cup, phase, ((best.G) groups.get(i)).gR(), form, legend), true);
                JPanel frame = new JPanel(new BorderLayout()) { @Override public void doLayout() { Tables.fit(t, getWidth()); super.doLayout(); } }; frame.setOpaque(false); frame.add(t.getTableHeader(), BorderLayout.NORTH); frame.add(t);
                all.add(Ui.col(6, Ui.pad(Ui.strong("Grupo " + (letters ? String.valueOf((char) ('A' + i)) : i + 1)), 0, 10, 0, 0), frame));
            }
            table = Ui.scrollColumn(Ui.pad(all, 4, 10, 14, 10));
        }
        JPanel names = new Flow(0, 18, 6); for (Map.Entry<String, Color> e : legend.entrySet()) { JLabel l = Ui.size(Ui.muted(e.getKey()), Theme.CAPTION, false); l.setIcon(new Swatch(e.getValue())); l.setIconTextGap(7); names.add(l); }
        return Ui.sheet(head, legend.isEmpty() ? table : Ui.col(0, Ui.grow(table), Ui.line(), Ui.pad(names, 10, 18, 12, 18)));
    }
    private static void result(Map<best.ah, StringBuilder> form, best.ah club, int balance) { form.computeIfAbsent(club, k -> new StringBuilder()).append(balance > 0 ? 'V' : balance < 0 ? 'D' : 'E'); }

    private List<Line> lines(best.at cup, f.s phase, List<?> clubs, Map<best.ah, StringBuilder> form, Map<String, Color> legend) {
        List<Line> lines = new ArrayList<>();
        for (Object c : clubs) {
            Line l = new Line(); l.club = (best.ah) c; l.place = lines.size() + 1; l.n = l.club.d(phase);
            StringBuilder last = form.get(l.club); l.form = last == null ? "" : last.substring(Math.max(0, last.length() - 5));
            // Brasfoot says the zone of each club when it is asked to paint its line.
            components.e mark = new components.e(); mark.n(l.club); mark.l(l.n); Ui.call(s, "a", mark); components.ChampionsLeagueTableColors.mark(phase, mark, lines.size()); l.zone = mark.td();
            int[] zones = zones(l.zone); for (int z : zones) if (z > 0) legend.putIfAbsent(meaning(cup, phase, z, zones[0] == 3), Icons.zone(ZONES[z]));
            lines.add(l);
        }
        return lines;
    }
    /** Some clubs are in two zones at once: promoted, for instance, and in a continental cup. */
    private static int[] zones(int code) {
        switch (code) {
            case 101: return new int[] { 1, 4 }; case 102: return new int[] { 1, 5 }; case 106: return new int[] { 1, 2 };
            case 301: return new int[] { 3, 4 }; case 302: return new int[] { 3, 5 }; case 306: return new int[] { 3, 2 };
            case 401: case 402: case 403: return new int[] { code - 400 };
            case 12000: return new int[] { 7 };
            default: return new int[] { code >= 0 && code < 7 ? code : 0 };
        }
    }
    private static String meaning(best.at cup, f.s phase, int zone, boolean falling) {
        int type = cup.b(), region = phase.vl() == null ? cup.gg() : phase.vl().gg(); boolean domestic = type == 1 || type == 3, lower = domestic && phase.getDivisao() > 1;
        switch (zone) {
            case 1: return lower && phase.yX() == 0 ? "Acesso" : "Próxima fase";
            case 2: return type == 1 && !lower ? continental(6, region) : lower ? "Repescagem de acesso" : type == 4 ? "Vai para a " + continental(6, cup.gg()) : type == 6 ? "Vai para a " + continental(12, cup.gg()) : "Repescagem ou próxima fase";
            case 3: return domestic || type == 14 ? "Rebaixamento" : "Eliminado";
            case 4: return type == 1 ? continental(4, region) : "Classificado";
            case 5: return falling ? "Repescagem contra o rebaixamento" : lower ? "Repescagem de acesso" : type == 1 ? "Fase preliminar: " + continental(4, region) : "Melhores segundos colocados";
            case 6: return "Fase preliminar: " + continental(6, region);
            default: return type == 6 ? "Vai para a " + continental(12, cup.gg()) : continental(12, region);
        }
    }
    private static String continental(int type, int region) {
        for (Object o : best.at.a(1, false, 0)) { best.at t = (best.at) o; if (t.b() == type && t.gg() == region) return t.getNome(); }
        return "Copa continental";
    }

    private static JTable table(List<Line> lines, boolean small) {
        String[] names = { "", "Time", "P", "J", "V", "E", "D", "GP", "GC", "SG", "Forma" };
        JTable t = new JTable(new AbstractTableModel() {
            @Override public int getRowCount() { return lines.size(); }
            @Override public int getColumnCount() { return names.length; }
            @Override public String getColumnName(int column) { return names[column]; }
            @Override public Object getValueAt(int row, int column) { Line l = lines.get(row); return column == 1 ? l.club.getNome() : column > 1 && column < 10 ? (Object) l.n[column - 2] : l; }
        }) {
            /** The selected line is always the one of the player. */
            @Override public void changeSelection(int row, int column, boolean toggle, boolean extend) {}
        };
        int number = small ? 32 : 42;
        Tables.layout(t).fixed(0, "", 42, null).with(new Place()).grow("Time", "Time", 130, null).with(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { super.getTableCellRendererComponent(table, value, selected, false, row, column); best.ah club = lines.get(row).club; setIcon(Game.crest(club, 20)); setFont(Theme.font(Theme.CONTROL, club == best.f.B())); return this; }
        }).fixed("P", "P", number + 4, "Pontos").with(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { super.getTableCellRendererComponent(table, value, selected, false, row, column); setFont(Theme.font(Theme.CONTROL, true)); return this; }
        }).fixed("J", "J", number, "Jogos").fixed("V", "V", number, "Vitórias").fixed("E", "E", number, "Empates").fixed("D", "D", number, "Derrotas")
            .fixed("GP", "GP", number, "Gols feitos").above(small ? 440 : 0).fixed("GC", "GC", number, "Gols sofridos").above(small ? 440 : 0).fixed("SG", "SG", number, "Saldo de gols")
            .fixed("Forma", "Últimos 5", 112, "Últimos cinco jogos, o mais recente à direita").above(620).with(new Form()).apply();
        Tables.rows(t, small ? Tables.COMPACT : 32); t.setFocusable(false); t.setShowGrid(false); t.setIntercellSpacing(new Dimension(0, 0)); t.getTableHeader().setReorderingAllowed(false); t.getTableHeader().setResizingAllowed(false);
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).club == best.f.B()) t.setRowSelectionInterval(i, i);
        return t;
    }
    /** A cell drawn by hand over the color of its line. */
    private abstract static class Cell extends JComponent implements TableCellRenderer, Tables.Custom {
        Line line;
        private Color back;
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { line = (Line) value; back = Tables.rowColor(table, row, selected); return this; }
        @Override protected void paintComponent(Graphics g) { g.setColor(back); g.fillRect(0, 0, getWidth(), getHeight()); Graphics2D a = Icons.smooth(g); draw(g, a); a.dispose(); }
        abstract void draw(Graphics g, Graphics2D a);
        void middle(Graphics g, String s, double x) { FontMetrics m = g.getFontMetrics(); Ui.write(this, g, s, (int) Math.round(x - m.stringWidth(s) / 2d), (getHeight() - m.getHeight()) / 2 + m.getAscent()); }
    }
    /** The position, after the color of its zone. */
    private static final class Place extends Cell {
        @Override void draw(Graphics g, Graphics2D a) {
            int[] zones = zones(line.zone); double h = (getHeight() - 6) / (double) zones.length;
            for (int i = 0; i < zones.length; i++) if (zones[i] > 0) { a.setColor(Icons.zone(ZONES[zones[i]])); a.fill(new java.awt.geom.Rectangle2D.Double(0, 3 + i * h, 4, h)); }
            g.setFont(Theme.font(Theme.BODY, true)); g.setColor(Theme.TEXT); middle(g, String.valueOf(line.place), getWidth() / 2d + 2);
        }
    }
    /** The last results, one letter each. */
    private static final class Form extends Cell {
        @Override void draw(Graphics g, Graphics2D a) {
            g.setFont(Theme.font(Theme.CAPTION, true)); int n = line.form.length(), x = getWidth() - 8 - n * 19, y = (getHeight() - 17) / 2;
            for (int i = 0; i < n; i++, x += 19) {
                char r = line.form.charAt(i); a.setColor(r == 'V' ? Theme.ACCENT : r == 'E' ? Theme.LINE : Theme.DANGER_DEEP); a.fillRoundRect(x, y, 17, 17, 6, 6);
                g.setColor(r == 'V' ? Theme.ON_ACCENT : Theme.TEXT); middle(g, String.valueOf(r), x + 8.5);
            }
        }
    }
    private static final class Swatch implements Icon {
        private final Color color;
        Swatch(Color color) { this.color = color; }
        public int getIconWidth() { return 4; }
        public int getIconHeight() { return 14; }
        public void paintIcon(Component c, Graphics g, int x, int y) { g.setColor(color); g.fillRect(x, y, 4, 14); }
    }

    // ------------------------------------------------------------------ rounds

    private static final class Round { String date; final List<best.I> games = new ArrayList<>(); }

    private static List<Round> rounds(best.L phase) {
        List<Round> rounds = new ArrayList<>();
        for (Object o : c.a.SR.R()) {
            best.a day = (best.a) o; if (!day.j().contains(phase)) continue;
            Round r = new Round(); r.date = day.f(); for (Object g : day.h()) if (((best.I) g).ht() == phase) r.games.add((best.I) g);
            if (!r.games.isEmpty()) rounds.add(r);
        }
        return rounds;
    }
    private static JComponent games(List<Round> rounds, int played) {
        if (rounds.isEmpty()) return Ui.sheet(Ui.heading("Jogos"), Ui.empty("calendar-clock", "Rodadas ainda não marcadas", ""));
        String[] names = new String[rounds.size()]; for (int i = 0; i < names.length; i++) names[i] = "Rodada " + (i + 1);
        JComboBox<String> pick = Ui.input(new JComboBox<>(names)); JLabel date = Ui.muted(""); JPanel list = Ui.col(0);
        JButton back = Ui.iconButton(new JButton(), "chevron-left", "Rodada anterior"), next = Ui.iconButton(new JButton(), "chevron-right", "Próxima rodada");
        back.addActionListener(e -> pick.setSelectedIndex(pick.getSelectedIndex() - 1)); next.addActionListener(e -> pick.setSelectedIndex(pick.getSelectedIndex() + 1));
        Runnable show = () -> {
            int n = pick.getSelectedIndex(); Round r = rounds.get(n); back.setEnabled(n > 0); next.setEnabled(n < names.length - 1); date.setText(r.date); list.removeAll();
            for (best.I g : r.games) list.add(game(g)); list.revalidate(); list.repaint(); list.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
        };
        pick.setSelectedIndex(Math.max(0, Math.min(played, names.length) - 1)); pick.addActionListener(e -> show.run()); show.run();
        return Ui.sheet(Ui.row(6, Ui.grow(Ui.col(1, Ui.heading("Jogos"), date)), back, Ui.width(pick, 130), next), Ui.scrollColumn(Ui.pad(list, 0, 8, 10, 8)));
    }
    private static JComponent game(best.I g) {
        int[] p = g.hQ(); boolean penalties = g.e() && p != null && p[0] >= 0 && p[1] >= 0, own = g.hc() == best.f.B() || g.hd() == best.f.B();
        String score = !g.e() ? "x" : g.hu() + " x " + g.hw(); if (penalties) score = "(" + p[0] + ") " + score + " (" + p[1] + ")";
        JLabel home = Ui.right(own ? Ui.strong(name(g.hc())) : Ui.text(name(g.hc()))), away = own ? Ui.strong(name(g.hd())) : Ui.text(name(g.hd())), middle = Ui.center(g.e() ? Ui.strong(score) : Ui.muted(score));
        home.setToolTipText(name(g.hc())); away.setToolTipText(name(g.hd()));
        JPanel row = Ui.row(8, Ui.grow(Ui.width(home, 0)), new JLabel(Game.crest(g.hc(), 20)), Ui.width(middle, penalties ? 92 : 46), new JLabel(Game.crest(g.hd(), 20)), Ui.grow(Ui.width(away, 0)));
        Ui.pad(row, 0, 8, 0, 8);
        if (!own) return Ui.height(row, 34);
        Ui.Card mine = new Ui.Card(new BorderLayout()); mine.color(Theme.SELECTED); mine.add(row); return Ui.height(mine, 34);
    }
    static String name(best.ah club) { return club == null ? "A definir" : club.getNome(); }

    // ------------------------------------------------------------------ cup

    private JComponent knockout(best.at cup) {
        List<TableBracket.Stage> stages = stages(cup); int current = 0; for (int i = 0; i < stages.size(); i++) if (!stages.get(i).ties.isEmpty()) current = i;
        if (from < 0 || from >= stages.size()) for (from = current; from > 0 && stages.get(from - 1).ties.size() <= 8; ) from--;
        TableBracket bracket = new TableBracket(stages, from, best.f.B()); JScrollPane scroll = Ui.scroll(bracket); scroll.setColumnHeaderView(bracket.header()); scroll.getColumnHeader().setOpaque(false);
        String[] names = new String[stages.size()]; for (int i = 0; i < names.length; i++) names[i] = stages.get(i).name;
        // Until the draw Brasfoot keeps the ties of last year, whose games are no longer in the calendar.
        boolean old = false; for (TableBracket.Stage stage : stages) for (TableBracket.Tie t : stage.ties) old |= t.first.e() && TableBracket.date(t.first).isEmpty();
        JComponent head = head(cup, old ? "Edição anterior, a nova ainda não foi sorteada" : null);
        if (names.length > 2) head = Ui.col(12, head, Ui.row(10, Ui.muted("A partir de"), Ui.choices(from, n -> { from = n; refresh(); }, names)));
        return Ui.sheet(head, scroll);
    }
    private List<TableBracket.Stage> stages(best.at cup) {
        List<TableBracket.Stage> stages = new ArrayList<>();
        for (best.L part : Ui.<best.L[]>field(s, "wW")) {
            if (!(part instanceof f.z)) continue;
            f.z cupPart = (f.z) part; String[] names = cup.b(part); if (names == null) names = cupPart.zB(); int before = 0;
            for (int i = 0, n = Math.max(cupPart.zq() + 1, cupPart.zp().size()); i < n; i++) {
                int half = 1 << Math.min(6, n - 1 - i);
                // Only a cup without byes says beforehand how many ties the next stage has.
                TableBracket.Stage stage = new TableBracket.Stage(names != null && i < names.length ? names[i] : "Fase " + (i + 1), before == 2 * half ? half : 1);
                if (i < cupPart.zp().size()) { f.G all = (f.G) cupPart.zp().get(i); for (int k = 0; k < all.zW().size(); k++) stage.ties.add(new TableBracket.Tie(all, k)); }
                if (i == n - 1 && i > 0 && stage.ties.size() == 2) stage.ties.get(1).note = "Disputa do 3º lugar";
                before = stage.ties.isEmpty() ? stage.expected : stage.ties.size(); stages.add(stage);
            }
        }
        return stages;
    }

    // ------------------------------------------------------------------ statistics

    private JPanel stats() {
        JLabel trophy = Ui.field(s, "xJ"); trophy.setText("");
        JPanel holders = Ui.col(4, Ui.text(Ui.<JLabel>field(s, "xB")), Ui.text(Ui.<JLabel>field(s, "xC")), Ui.text(Ui.<JLabel>field(s, "xD")));
        JPanel history = Ui.card(12, Ui.heading("História"), Ui.row(14, Ui.grow(Ui.col(12, value("Último campeão", "xG"), Ui.stat("Maiores vencedores", holders))), trophy), value("Maior goleada", "xA"), value("Média de gols", "xE"));
        JPanel all = Ui.panel(new BorderLayout()); all.add(Ui.scrollColumn(Ui.col(16, ranking("Artilheiros", "Gols", SCORERS), ranking("Melhores médias", "Nota", RATINGS), history))); return all;
    }
    private JComponent value(String name, String field) { return Ui.stat(name, Ui.text(Ui.<JLabel>field(s, field))); }
    private JComponent ranking(String title, String measure, String[][] rows) {
        JPanel list = Ui.col(8, Ui.row(4, Ui.grow(Ui.heading(title)), figure(Ui.size(Ui.muted(measure), Theme.CAPTION, false)), figure(Ui.size(Ui.muted("Jogos"), Theme.CAPTION, false))));
        for (String[] r : rows) list.add(Ui.row(4, Ui.grow(Ui.width(Ui.text(Ui.<JLabel>field(s, r[0])), 0)), figure(Ui.strong(Ui.<JLabel>field(s, r[1]))), figure(Ui.muted(Ui.<JLabel>field(s, r[2])))));
        list.add(Ui.muted("Ainda não há jogos nesta competição.")); return Ui.card(0, list);
    }
    private static JLabel figure(JLabel l) { return Ui.width(Ui.center(l), 36); }
    /** Brasfoot writes "(ainda não definido)" on every line it cannot fill. */
    private void tidy() {
        for (String[][] rows : new String[][][] { SCORERS, RATINGS }) {
            Container list = null; boolean any = false;
            for (String[] r : rows) { JLabel name = Ui.field(s, r[0]); boolean there = !Ui.<JLabel>field(s, r[2]).getText().isEmpty(); list = name.getParent().getParent(); name.getParent().setVisible(there); remember(name); any |= there; }
            list.getComponent(list.getComponentCount() - 1).setVisible(!any);
        }
        for (String field : new String[] { "xG", "xB", "xA", "xE" }) { JLabel l = Ui.field(s, field); if (l.getText().startsWith("(ainda") || l.getText().contains("(0 G")) l.setText("-"); }
        for (String field : new String[] { "xC", "xD" }) { JLabel l = Ui.field(s, field); l.setVisible(!l.getText().isEmpty()); }
    }

    private static void remember(JLabel name) {
        String full = name.getText().replace(" ()", ""); Object old = name.getClientProperty("full");
        if (old == null || !full.equals(withoutClub((String) old))) { name.putClientProperty("full", full); name.setToolTipText(full); }
    }
    /** With little room the crest alone says the club. */
    private void names() {
        for (String[][] rows : new String[][][] { SCORERS, RATINGS }) for (String[] r : rows) { JLabel name = Ui.field(s, r[0]); String full = (String) name.getClientProperty("full"); if (full != null) name.setText(wide ? full : withoutClub(full)); }
    }
    private static String withoutClub(String full) { return full.replaceFirst(" \\([^(]*\\)$", ""); }

    /** Fills each line and continues below: as wide as they ask or, with a cell width, in equal columns. */
    private static final class Flow extends JPanel implements Flex.Flowing {
        private final int cell, gapX, gapY;
        Flow(int cell, int gapX, int gapY) { super(null); this.cell = cell; this.gapX = gapX; this.gapY = gapY; setOpaque(false); }
        private int flow(int width, boolean place) {
            Insets in = getInsets(); int room = width - in.left - in.right, x = 0, y = 0, high = 0, columns = cell == 0 ? 0 : Math.max(1, Math.min(getComponentCount(), (room + gapX) / (cell + gapX)));
            for (Component c : getComponents()) {
                Dimension d = c.getPreferredSize(); int w = cell == 0 ? Math.min(d.width, room) : (room - gapX * (columns - 1)) / columns;
                if (x > 0 && x + w > room) { x = 0; y += high + gapY; high = 0; }
                if (place) c.setBounds(in.left + x, in.top + y, w, d.height);
                x += w + gapX; high = Math.max(high, d.height);
            }
            return y + high + in.top + in.bottom;
        }
        @Override public int heightFor(int width) { return flow(width, false); }
        @Override public void doLayout() { flow(getWidth(), true); }
        @Override public Dimension getMinimumSize() { return new Dimension(60, 0); }
        @Override public Dimension getPreferredSize() {
            Container scroll = SwingUtilities.getAncestorOfClass(JScrollPane.class, this); int width = scroll == null || scroll.getWidth() == 0 ? 900 : scroll.getWidth() - 14;
            return new Dimension(width, flow(width, false));
        }
    }
}
