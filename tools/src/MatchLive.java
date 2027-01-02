package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

/**
 * The match being played (a.dV). Brasfoot's timer plays one minute at a time and says so to {@link #minute}: everything here is
 * a few components that paint themselves, and each one is painted again only when what it shows has changed.
 */
public final class MatchLive {
    private static final String KEY = "mods.match";
    /** Minutes of each half, with the time added. */
    private static final int[] MINUTES = { 48, 51 };
    private static final long CELEBRATION = 2500;
    private static final int TALL = 176, LOW = 92;

    private final JComponent s;
    /** Brasfoot asks its own table to paint everything after every event, so this one shows the same model and paints only the lines that change. */
    private JTable matches;
    private int[] lines = {};
    private final Board board;
    private final Squad squad = new Squad();
    private final MatchParts.Feed feed = new MatchParts.Feed(true);
    private final MatchParts.Numbers numbers = new MatchParts.Numbers();
    private final Ui.Tabs speeds = Ui.choices();
    private final JButton pause = new JButton(), sound = new JButton(), change = new JButton();
    private final JPanel body = Ui.panel(new BorderLayout());
    private components.v mine;
    private int row = -1, goals;
    private boolean paused;
    private best.A goal;
    private long celebrating;

    private MatchLive(JComponent screen) { s = screen; board = new Board(); }

    static void open(JComponent s, View v) { MatchLive match = new MatchLive(s); s.putClientProperty(KEY, match); match.compose(v); }

    // Brasfoot's calls (see patch/hooks/match.txt).
    public static void started(Object screen) { MatchLive m = of(screen); if (m != null) m.start(); }
    public static void minute(Object screen) { MatchLive m = of(screen); if (m == null) return; m.show(); Timer clock = m.clock(); if (m.paused && clock != null) clock.stop(); }
    public static void refresh(Object screen) { MatchLive m = of(screen); if (m != null) m.show(); }
    private static MatchLive of(Object screen) { return (MatchLive) ((JComponent) screen).getClientProperty(KEY); }
    private Timer clock() { return Ui.field(s, "GO"); }

    private void compose(View v) {
        // Names, score and last events are drawn by hand here. Brasfoot still writes them, every minute and as HTML, which is slow to read.
        for (String field : new String[] { "Ho", "Hp", "Hh", "Hi", "Hn", "xI", "Hj", "Hk", "zM", "Hs" }) Ui.<JComponent>field(s, field).setVisible(false);
        for (String field : new String[] { "xI", "Hj", "Hk" }) Ui.<JLabel>field(s, field).putClientProperty("html.disable", true);
        for (int i = 0; i < best.aq.rz.length; i++) { int n = i; JToggleButton b = speeds.add(String.valueOf(n + 1), null, false, () -> speed(n)); b.setToolTipText("Velocidade " + (n + 1) + (n == 0 ? ", a mais lenta" : n == best.aq.rz.length - 1 ? ", a mais rápida" : "") + " (F" + (n + 1) + ")"); b.setFocusable(false); key(KeyEvent.VK_F1 + n, () -> speed(n)); }
        pause.addActionListener(e -> pause(!paused)); sound.addActionListener(e -> sound()); change.addActionListener(e -> look(row));
        Ui.primary(change, "Substituições", "repeat").setToolTipText("Trocar jogadores e mudar a tática (Espaço)"); soundIcon();
        key(KeyEvent.VK_P, () -> pause(!paused)); key(KeyEvent.VK_SPACE, () -> look(row)); key(KeyEvent.VK_ENTER, () -> look(row));
        board.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { look(row); } });
        JLabel phase = Ui.field(s, "Ht"); phase.setText("");
        v.full("Partida").titled(Ui.title(Ui.<JLabel>field(s, "Hg"))).subtitle(Ui.muted(phase)).actions(Ui.muted("Velocidade"), speeds, sound, pause, change).body(body);
    }
    private void key(int code, Runnable action) {
        s.getInputMap().put(KeyStroke.getKeyStroke(code, 0), "mods" + code);
        s.getActionMap().put("mods" + code, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { action.run(); } });
    }

    // ------------------------------------------------------------------ one competition of the day

    private void start() {
        row = Ui.<Integer>field(s, "GW"); mine = row < 0 ? null : (components.v) a.dV.class.cast(s).qi().get(row); goals = 0; goal = null;
        JLabel phase = Ui.field(s, "Ht"), title = Ui.field(s, "Hg"); phase.setVisible(mine != null); change.setVisible(mine != null);
        // Brasfoot names the first competition of the day, which may not be the one of this match.
        if (mine != null && mine.tR().hy() != null) Ui.call(s, "a", mine.tR().hy(), mine.tR().ht()); else if (title.getText().startsWith("Informação")) title.setText("Jogos da rodada");
        int chosen = mine != null ? c.a.SR.getVelocidade() : c.a.SR.getVelocidadeNH(); speeds.select(chosen); pause(false); pace(c.a.SR.bD() ? 1 : delays()[chosen]);
        arrange(); show(); board.repaint(); EventQueue.invokeLater(board::requestFocusInWindow);
    }
    private int[] delays() { return mine != null ? best.aq.rz : best.aq.rA; }
    private void arrange() {
        body.removeAll(); board.arrange(); matches = list(); JComponent list = Ui.table(matches);
        if (mine == null) { body.add(Ui.col(16, board, Ui.grow(Ui.sheet(list)))); body.revalidate(); body.repaint(); return; }
        best.I game = mine.tR(); squad.game = game; squad.home = MatchParts.human(game.hc()); JLabel crest = new JLabel(), name = Ui.heading("");
        Runnable side = () -> { best.ah club = squad.home ? game.hc() : game.hd(); crest.setIcon(Game.crest(club, 22)); name.setText(club.getNome()); squad.update(); };
        side.run(); JComponent both = !MatchParts.human(game.hc()) || !MatchParts.human(game.hd()) ? Ui.size(Ui.muted("Energia"), Theme.CAPTION, false) : Ui.choices(0, n -> { squad.home = n == 0; side.run(); }, "Casa", "Fora");
        JComponent team = Ui.sheet(Ui.row(9, crest, Ui.grow(name), both), Ui.scrollColumn(squad)), middle = Ui.col(16, Ui.grow(Ui.sheet(Ui.heading("Lances"), Ui.scrollColumn(feed))), Ui.card(0, numbers)); int games = 0;
        for (Object x : a.dV.class.cast(s).qi()) if (((components.v) x).tR() != null) games++;
        JPanel columns = new JPanel(new Flex(false, 16)) {
            @Override public void doLayout() { boolean wide = getWidth() >= 1500; Ui.width(team, wide ? 380 : 290); if (getComponentCount() == 3) Ui.width((JComponent) getComponent(2), wide ? 460 : 370); super.doLayout(); }
        };
        columns.setOpaque(false); columns.add(Ui.align(team, "fill")); columns.add(Ui.grow(Ui.align(middle, "fill")));
        if (games > 1) columns.add(Ui.align(Ui.sheet(Ui.heading("Jogos da rodada"), list), "fill"));
        body.add(Ui.col(16, board, Ui.grow(columns))); body.revalidate(); body.repaint();
    }

    private JTable list() {
        JTable table = new JTable(Ui.<JTable>field(s, "Hs").getModel()); Tables.layout(table).grow(0, "", 200, null).with(new MatchParts.Line()).hide(1).hide(2).hide(3).hide(4).hide(5).apply(); Tables.rows(table, mine == null ? 38 : 44);
        table.setFocusable(false); table.setRowSelectionAllowed(false); table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); lines = new int[table.getRowCount()];
        table.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { int n = table.rowAtPoint(e.getPoint()); if (n >= 0 && ((components.v) table.getValueAt(n, 0)).tR() != null) look(n); } });
        if (row > 0) EventQueue.invokeLater(() -> table.scrollRectToVisible(table.getCellRect(Math.min(table.getRowCount() - 1, row + 6), 0, true)));
        return table;
    }

    // ------------------------------------------------------------------ one minute

    private void show() {
        for (int i = 0; i < lines.length; i++) { int now = MatchParts.Line.signature((components.v) matches.getValueAt(i, 0)); if (now != lines[i]) { lines[i] = now; matches.repaint(matches.getCellRect(i, 0, true)); } }
        if (mine != null) {
            best.I game = mine.tR(); int now = 0; best.A last = null;
            for (Object x : game.hE()) { best.A event = (best.A) x; if (event.isDone() && event.b() == MatchParts.GOAL && !MatchParts.pending(event)) { now++; if (last == null || event.en() * 100 + event.em() >= last.en() * 100 + last.em()) last = event; } }
            if (now > goals) { goal = last; celebrating = System.currentTimeMillis() + CELEBRATION; }
            goals = now; feed.show(game); numbers.show(game); squad.update();
        }
        board.update();
    }

    // ------------------------------------------------------------------ controls

    private void speed(int n) { speeds.select(n); Ui.call(s, "setVelocidade", n); pace(delays()[n]); }
    /** Brasfoot only reads the speed when it creates the timer, so its own speed keys did nothing. */
    private void pace(int delay) { Timer clock = clock(); if (clock == null) return; clock.setInitialDelay(delay); clock.setDelay(delay); if (clock.isRunning()) clock.restart(); }
    private void pause(boolean on) {
        paused = on; Ui.secondary(pause, on ? "Continuar" : "Pausar", on ? "play" : "pause").setToolTipText(on ? "Continuar a partida (P)" : "Parar o relógio (P)"); Ui.width(pause, 138);
        for (JButton b : new JButton[] { pause, sound, change }) b.setFocusable(false);
        Timer clock = clock(); if (clock != null) if (on) clock.stop(); else if (!clock.isRunning()) clock.restart();
        board.repaint();
    }
    private void sound() {
        boolean on = !c.a.SR.isUsaSons(); if (!on) a.dV.qb();
        c.a.SR.setUsaSons(on); if (on) Ui.call(s, "qf"); soundIcon();
    }
    private void soundIcon() { boolean on = c.a.SR.isUsaSons(); Ui.iconButton(sound, on ? "volume-2" : "volume-x", on ? "Desligar o som" : "Ligar o som").setFocusable(false); }
    /** Opens the line-ups of a match at once, with the clock stopped: Brasfoot would wait for the next minute. */
    private void look(int n) {
        Timer clock = clock(); if (n < 0 || clock == null || Shell.isOpen()) return;
        clock.stop(); Ui.call(s, "e", n, false); show(); if (!paused && clock() == clock) clock.restart();
    }

    // ------------------------------------------------------------------ the scoreboard

    private final class Board extends Ui.Card {
        private final JLabel place = Ui.field(s, "Hl"), crowd = Ui.field(s, "Hm"), time = Ui.field(s, "uh"); private final JLabel first = Ui.muted("");
        private final JPanel facts = Ui.row(20, Ui.fill(), Ui.icon(Ui.muted(place), "stadium", 15), Ui.icon(Ui.muted(crowd), "users", 15), Ui.pad(first, 0, 0, 0, 3), Ui.fill());
        private String shown = "";
        Board() { super(null); setFocusable(true); add(facts); }
        @Override public Dimension getPreferredSize() { return new Dimension(600, mine == null ? LOW : TALL); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public void doLayout() { facts.setBounds(20, 10, getWidth() - 40, 20); }
        void arrange() {
            facts.setVisible(mine != null); setCursor(Cursor.getPredefinedCursor(mine == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR)); if (mine == null) return;
            place.setVisible(!place.getText().isEmpty()); crowd.setVisible(mine.hU() > 0 && !crowd.getText().isEmpty()); if (crowd.isVisible()) crowd.setText(Game.number(mine.hU()));
            String leg = MatchParts.firstLeg(mine.tR()); first.setText(leg); first.setVisible(leg != null); facts.revalidate();
        }
        /** Most minutes only move the clock; the crests and the names stay as they are. */
        void update() {
            int w = getWidth(), h = getHeight(); String now = mine == null ? "" : mine.tT() + " " + mine.tU() + " " + (celebrating > System.currentTimeMillis() && goal != null) + " " + mine.tR().hE().size();
            if (!now.equals(shown)) { shown = now; repaint(); return; }
            repaint(w / 2 - 170, mine == null ? 12 : 94, 340, 28); repaint(0, h - 50, w, 48);
        }
        private String clockText() { return time.getText().replace(" - ", "  ") + (paused ? ", pausado" : ""); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g); int w = getWidth(), h = getHeight(), middle = w / 2; Graphics2D ink = Icons.smooth(g);
            if (mine == null) { center(g, clockText(), Theme.SECTION, Theme.TEXT, middle, 36); track(ink, g, w, h - 30); ink.dispose(); return; }
            best.I game = mine.tR(); boolean party = goal != null && celebrating > System.currentTimeMillis(), homeGoal = party && goal.et() == 0; Color tone = party && MatchParts.human(homeGoal ? game.hc() : game.hd()) ? Theme.ACCENT : Theme.DANGER;
            if (party) { ink.setPaint(new GradientPaint(homeGoal ? 0 : w, 0, Theme.tint(tone, 90), middle, 0, Theme.tint(tone, 0))); ink.fillRoundRect(homeGoal ? 1 : middle, 1, middle - 1, h - 2, 12, 12); }
            Font big = Theme.font(50, true); int cross = getFontMetrics(Theme.font(30, false)).stringWidth("x") + 36, base = 84; String one = String.valueOf(mine.tT()), two = String.valueOf(mine.tU());
            AgendaGames.text(this, g, "x", 30, false, Theme.MUTED, middle - (cross - 36) / 2, base - 6, 60);
            AgendaGames.text(this, g, one, 50, true, homeGoal ? tone : Theme.TEXT, middle - cross / 2 - getFontMetrics(big).stringWidth(one), base, 200); AgendaGames.text(this, g, two, 50, true, party && !homeGoal ? tone : Theme.TEXT, middle + cross / 2, base, 200);
            team(g, game.hc(), 0, middle - 110); team(g, game.hd(), 1, middle + 110);
            if (party) {
                String text = (MatchParts.ownGoal(goal) ? "Gol contra de " : "Gol de ") + MatchParts.name(goal.eo()); int long1 = getFontMetrics(Theme.font(Theme.CONTROL, true)).stringWidth(text) + 28;
                ink.setColor(tone); ink.fillRoundRect(middle - long1 / 2, 95, long1, 26, 26, 26); center(g, text, Theme.CONTROL, Theme.ON_ACCENT, middle, 113);
            } else center(g, clockText(), Theme.HEADING, paused ? Theme.WARNING : Theme.TEXT, middle, 113);
            track(ink, g, w, h - 29); marks(g, w, h - 29); ink.dispose();
        }
        private void center(Graphics g, String text, int size, Color color, int x, int y) { AgendaGames.text(this, g, text, size, true, color, x - getFontMetrics(Theme.font(size, true)).stringWidth(text) / 2, y, getWidth()); }
        /** Crest, name and who scored, from the score to the edge. */
        private void team(Graphics g, best.ah club, int side, int x) {
            boolean home = side == 0; int size = 68; Game.crest(club, size).paintIcon(this, g, home ? x - size : x, 36); x += home ? -size - 18 : size + 18; int room = home ? x - 24 : getWidth() - 24 - x;
            Font font = Theme.font(Theme.TITLE, true), small = Theme.font(Theme.BODY, false); List<String> lines = scorers(club, side, getFontMetrics(small), room); String name = Ui.shorten(getFontMetrics(font), club.getNome(), room); int base = lines.isEmpty() ? 79 : lines.size() == 1 ? 69 : 60;
            AgendaGames.text(this, g, name, Theme.TITLE, true, Theme.TEXT, home ? x - getFontMetrics(font).stringWidth(name) : x, base, room + 2);
            for (String line : lines) { base += 20; AgendaGames.text(this, g, line, Theme.BODY, false, Theme.MUTED, home ? x - getFontMetrics(small).stringWidth(line) : x, base, room + 2); }
        }
        private List<String> scorers(best.ah club, int side, FontMetrics m, int room) {
            Map<String, String> all = new LinkedHashMap<>();
            for (Object x : mine.tR().hE()) { best.A event = (best.A) x; if (event.isDone() && event.b() == MatchParts.GOAL && event.et() == side && !MatchParts.pending(event)) all.merge(MatchParts.name(event.eo()) + (MatchParts.ownGoal(event) ? " (contra)" : ""), event.em() + "'", (x1, x2) -> x1 + ", " + x2); }
            List<String> lines = new ArrayList<>();
            for (Map.Entry<String, String> e : all.entrySet()) {
                String text = e.getKey() + " " + e.getValue(); int last = lines.size() - 1;
                if (last >= 0 && (last == 1 || m.stringWidth(lines.get(last) + "   " + text) <= room)) lines.set(last, lines.get(last) + "   " + text); else lines.add(text);
            }
            return lines;
        }
        private int at(int half, int minute, int w) { double room = (w - 48 - 10) / 2d; return (int) Math.round(24 + (half == 2 ? room + 10 : 0) + room * Math.min(1, minute / (double) MINUTES[half - 1])); }
        /** Two halves that fill up as the time passes. */
        private void track(Graphics2D ink, Graphics g, int w, int y) {
            int half = a.dV.en(), minute = a.dV.qj();
            for (int i = 1; i <= 2; i++) {
                int from = at(i, 0, w), to = at(i, 99, w); ink.setColor(Theme.LINE); ink.fillRoundRect(from, y - 2, to - from, 5, 5, 5);
                int now = half > i ? to : half == i ? at(i, minute, w) : from; if (now > from) { ink.setColor(Theme.ACCENT); ink.fillRoundRect(from, y - 2, now - from, 5, 5, 5); }
                if (half == i) { ink.setColor(Theme.TEXT); ink.fillOval(now - 5, y - 5, 11, 11); }
            }
        }
        /** The events of the home team above the line, and those of the other one below it. */
        private void marks(Graphics g, int w, int y) {
            int[] last = { -99, -99 };
            for (Object x : mine.tR().hE()) {
                best.A event = (best.A) x; if (!event.isDone() || event.b() < MatchParts.GOAL || event.b() >= MatchParts.ASSIST || MatchParts.pending(event) || event.en() < 1 || event.en() > 2) continue;
                int side = event.et() == 0 ? 0 : 1, place = Math.max(at(event.en(), event.em(), w) - 7, last[side] + 16); last[side] = place; MatchParts.icon(event, 14).paintIcon(this, g, place, side == 0 ? y - 21 : y + 8);
            }
        }
    }

    // ------------------------------------------------------------------ the team of the player

    /** Who is playing and who is waiting, with the energy of each one. */
    private static final class Squad extends JComponent {
        private static final int ROW = 32, HEAD = 38;
        private best.I game;
        private boolean home;
        private List<best.F> playing = new ArrayList<>(), bench = new ArrayList<>();
        private int signature, left;

        void update() {
            List<best.F> now = players(home ? game.hp() : game.hq()), waiting = players(home ? game.hn() : game.ho()); int mark = home ? 1 : 2, changes = game.aR(home ? 0 : 1);
            for (best.F player : now) mark = mark * 31 + System.identityHashCode(player) + player.fp() * 131 + player.fT(); for (best.F player : waiting) mark = mark * 31 + System.identityHashCode(player) + player.fp();
            for (Object x : game.hE()) if (((best.A) x).isDone()) mark = mark * 31 + ((best.A) x).b(); mark = mark * 31 + changes;
            if (mark == signature) return;
            boolean other = now.size() != playing.size() || waiting.size() != bench.size(); signature = mark; playing = now; bench = waiting; left = changes; playing.sort(Comparator.comparingInt(MatchParts::place)); if (other) revalidate(); repaint();
        }
        private static List<best.F> players(List<?> from) { List<best.F> all = new ArrayList<>(); for (Object x : from) all.add((best.F) x); return all; }
        @Override public Dimension getPreferredSize() { return new Dimension(260, (playing.size() + bench.size()) * ROW + (bench.isEmpty() ? 0 : HEAD) + 8); }
        @Override protected void paintComponent(Graphics g) {
            int y = 0; Rectangle clip = g.getClipBounds();
            for (best.F player : playing) { if (y + ROW > clip.y && y < clip.y + clip.height) row(g, player, y, MatchParts.place(player), true); y += ROW; }
            if (bench.isEmpty()) return;
            String rest = left == 1 ? "1 troca restante" : left > 0 ? left + " trocas restantes" : "Sem trocas"; int w = getWidth(); g.setColor(Theme.LINE); g.fillRect(0, y, w, 1);
            AgendaGames.text(this, g, "Banco", Theme.BODY, true, Theme.TEXT, 16, y + 25, w); AgendaGames.text(this, g, rest, Theme.CAPTION, false, Theme.MUTED, w - 16 - getFontMetrics(Theme.font(Theme.CAPTION, false)).stringWidth(rest), y + 25, w); y += HEAD;
            for (best.F player : bench) { if (y + ROW > clip.y && y < clip.y + clip.height) row(g, player, y, player.getPosicao(), false); y += ROW; }
        }
        private void row(Graphics g, best.F player, int y, int place, boolean plays) {
            int w = getWidth(), base = y + ROW / 2 + 5, bar = Math.min(90, w / 4), x = w - 16 - 28 - bar, energy = Math.max(0, Math.min(100, player.fp())); String value = String.valueOf(energy);
            AgendaGames.text(this, g, best.aq.rI[place], Theme.BODY, true, Theme.MUTED, 16, base, 24); int icons = x - 10;
            for (Object o : game.hE()) { best.A event = (best.A) o; boolean his = event.eo() == player && !MatchParts.ownGoal(event) && event.b() != MatchParts.CHANGE || event.ep() == player && event.b() == MatchParts.CHANGE; if (!his || !event.isDone() || event.b() >= MatchParts.ASSIST || MatchParts.pending(event)) continue; icons -= 17; MatchParts.icon(event, 14).paintIcon(this, g, icons, y + 9); }
            AgendaGames.text(this, g, player.getNome(), Theme.CONTROL, false, plays ? Theme.TEXT : Theme.MUTED, 38, base, icons - 44);
            Graphics2D ink = Icons.smooth(g); ink.setColor(Theme.LINE); ink.fillRoundRect(x, y + 14, bar, 5, 5, 5); ink.setColor(Ui.level(energy)); ink.fillRoundRect(x, y + 14, bar * energy / 100, 5, 5, 5); ink.dispose();
            AgendaGames.text(this, g, value, Theme.BODY, false, Theme.TEXT, w - 16 - getFontMetrics(Theme.font(Theme.BODY, false)).stringWidth(value), base, 40);
        }
    }
}
