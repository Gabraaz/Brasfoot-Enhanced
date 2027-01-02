package mods;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.TableCellRenderer;

/** What every screen of a match draws in the same way: events, numbers and lines of matches. */
final class MatchParts {
    static final int GOAL = 1, YELLOW = 2, SECOND_YELLOW = 3, RED = 4, INJURY = 5, CHANGE = 6, MISSED = 7, ASSIST = 8;
    private static final int OWN_GOAL = 2, PENALTY = 3;
    private MatchParts() {}

    static boolean human(best.ah club) { return Boolean.TRUE.equals(club.jZ()); }
    static boolean human(best.I game) { return human(game.hc()) || human(game.hd()); }
    static boolean ownGoal(best.A event) { return event.b() == GOAL && event.el() == OWN_GOAL; }
    /** A penalty of the player whose kick is still being shown. */
    static boolean pending(best.A event) { return event.b() == GOAL && event.el() == PENALTY && !event.eu(); }
    static String name(best.F player) { return player == null ? "" : player.getNome(); }
    /** From the goalkeeper to the attack, by the place on the pitch or, without one, by the position. */
    static int place(best.F player) { int place = player.fT(); return place >= 0 && place < best.aq.sE.length ? best.aq.sE[place][0] : player.getPosicao(); }
    static String minute(best.A event) { return event.em() == 0 && event.en() == 2 ? "Intervalo" : event.em() + "'"; }
    static Icon icon(best.A event, int size) {
        switch (event.b()) {
            case GOAL: return Icons.of("volleyball", size, ownGoal(event) ? Theme.DANGER : Theme.ACCENT);
            case YELLOW: return Icons.cards(1, 0, size); case SECOND_YELLOW: return Icons.cards(1, 1, size); case RED: return Icons.cards(0, 1, size);
            case INJURY: return Icons.of("bandage", size, Theme.DANGER); case CHANGE: return Icons.of("repeat", size, Theme.INFO); default: return Icons.of("circle-x", size, Theme.DANGER);
        }
    }
    /** The result of the first match of a tie, or null. */
    static String firstLeg(best.I game) { return game.hO() ? "Jogo de ida: " + game.hd().getNome() + " " + game.hK() + " x " + game.hL() + " " + game.hc().getNome() : null; }

    /** Goals, cards, injuries and changes, each on the side of its team or, in a narrow column, beside its crest. */
    static final class Feed extends JComponent {
        private static final int ROW = 36, NARROW = 400;
        private final boolean running;
        private final List<best.A> events = new ArrayList<>();
        private final Map<best.A, String> passes = new IdentityHashMap<>();
        private best.I shown;
        private int signature;
        /** While the match is running the newest event comes first, and a penalty only tells its end after it was taken. */
        Feed(boolean running) { this.running = running; }

        void show(best.I game) {
            int now = 7; for (Object x : game.hE()) { best.A event = (best.A) x; if (event.isDone()) now = now * 31 + event.b() * 2 + (running && pending(event) ? 1 : 0); }
            if (game == shown && now == signature) return;
            shown = game; signature = now; events.clear(); passes.clear(); best.A before = null;
            for (Object x : game.hE()) {
                best.A event = (best.A) x;
                if (event.b() == ASSIST) { if (before != null) passes.put(before, name(event.eo())); }
                else if (event.b() >= GOAL && event.b() < ASSIST && event.isDone() && !(running && pending(event))) events.add(event);
                before = event;
            }
            events.sort(Comparator.comparingInt((best.A event) -> event.en() * 100 + event.em())); if (running) Collections.reverse(events);
            revalidate(); repaint();
        }
        @Override public Dimension getPreferredSize() { return new Dimension(300, Math.max(3, events.size()) * ROW); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(); Rectangle clip = g.getClipBounds();
            if (events.isEmpty()) { String none = running ? "Nenhum lance registrado ainda" : "Nenhum gol, cartão ou troca"; AgendaGames.text(this, g, none, Theme.CONTROL, false, Theme.MUTED, (w - getFontMetrics(Theme.font(Theme.CONTROL, false)).stringWidth(none)) / 2, Math.min(getHeight() / 2 + 5, 90), w); return; }
            for (int i = Math.max(0, clip.y / ROW); i < events.size() && i * ROW < clip.y + clip.height; i++) row(g, events.get(i), i * ROW, w, i % 2 == 1);
        }
        private void row(Graphics g, best.A event, int y, int w, boolean odd) {
            if (odd) { g.setColor(Theme.STRIPE); g.fillRect(0, y, w, ROW); }
            boolean narrow = w < NARROW, home = event.et() == 0 && !narrow, goal = event.b() == GOAL; int middle = narrow ? 42 : w / 2, base = y + ROW / 2 + 5, gap = narrow ? 38 : 48; String when = minute(event), half = event.en() + "º tempo";
            Font strong = Theme.font(Theme.CONTROL, goal), small = Theme.font(Theme.CAPTION, false), clock = Theme.font(Theme.BODY, true);
            boolean pause = when.length() > 4; AgendaGames.text(this, g, when, Theme.BODY, true, Theme.TEXT, middle - getFontMetrics(clock).stringWidth(when) / 2, pause ? base : base - 6, w);
            if (!pause) AgendaGames.text(this, g, half, 11, false, Theme.MUTED, middle - getFontMetrics(Theme.font(11, false)).stringWidth(half) / 2, base + 7, w);
            int at = home ? middle - gap - 17 : middle + gap; icon(event, 17).paintIcon(this, g, at, y + (ROW - 17) / 2);
            int side = home ? at - 9 : at + 26, room = narrow ? w - side - 40 : middle - gap - 17 - 9 - 14; FontMetrics big = getFontMetrics(strong), little = getFontMetrics(small);
            String who = Ui.shorten(big, name(event.b() == CHANGE ? event.ep() : event.eo()), room), more = note(event); more = more == null ? "" : Ui.shorten(little, more, room); int long1 = big.stringWidth(who), long2 = little.stringWidth(more);
            // The detail goes beside the name or, without room for it, below.
            boolean below = long2 > 0 && (narrow || long1 + 8 + long2 > room);
            AgendaGames.text(this, g, who, Theme.CONTROL, goal, Theme.TEXT, home ? side - long1 : side, below ? base - 7 : base, long1 + 2);
            AgendaGames.text(this, g, more, Theme.CAPTION, false, Theme.MUTED, below ? home ? side - long2 : side : home ? side - long1 - 8 - long2 : side + long1 + 8, below ? base + 8 : base, long2 + 2);
            if (narrow) Game.crest(event.et() == 0 ? shown.hc() : shown.hd(), 18).paintIcon(this, g, w - 32, y + 9);
        }
        private String note(best.A event) {
            switch (event.b()) {
                case CHANGE: return event.eo() == null ? null : "sai " + name(event.eo());
                case MISSED: return "perdeu pênalti"; case INJURY: return "lesão"; case SECOND_YELLOW: return "segundo amarelo"; case RED: return "expulso";
                case GOAL: String[] kinds = { null, null, "contra", "de pênalti", "de falta", "olímpico" }; String kind = event.el() >= 0 && event.el() < kinds.length ? kinds[event.el()] : null, pass = passes.get(event); return pass == null ? kind : (kind == null ? "" : kind + ", ") + "passe de " + pass;
                default: return null;
            }
        }
    }

    /** The numbers of a match. It is one component for the whole match, painted again only when one of them changes. */
    static final class Numbers extends JComponent {
        private static final String[] NAMES = { "Posse de bola", "Finalizações", "No gol", "Para fora", "Desarmes", "Passes errados" };
        private int[] values = new int[12];
        void show(best.I game) {
            int[][] all = { game.hz(), game.hA(), game.hZ(), game.ia(), game.hB(), game.hC() }; int[] now = new int[12];
            for (int i = 0; i < 6; i++) { now[2 * i] = all[i][0]; now[2 * i + 1] = all[i][1]; }
            if (!Arrays.equals(now, values)) { values = now; repaint(); }
        }
        @Override public Dimension getPreferredSize() { return new Dimension(260, 6 * 36 - 8); }
        @Override public Dimension getMinimumSize() { return new Dimension(120, 6 * 36 - 8); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), middle = w / 2, room = middle - 3, step = Math.min(52, (getHeight() + 8) / 6); Graphics2D ink = Icons.smooth(g);
            for (int i = 0; i < 6; i++) {
                int y = i * step, home = values[2 * i], away = values[2 * i + 1], most = Math.max(1, Math.max(home, away)), left = room * home / most, right = room * away / most; String unit = i == 0 ? "%" : "", other = away + unit;
                AgendaGames.text(this, g, NAMES[i], Theme.BODY, false, Theme.MUTED, middle - getFontMetrics(Theme.font(Theme.BODY, false)).stringWidth(NAMES[i]) / 2, y + 14, w);
                AgendaGames.text(this, g, home + unit, Theme.BODY, true, Theme.TEXT, 0, y + 14, w); AgendaGames.text(this, g, other, Theme.BODY, true, Theme.TEXT, w - getFontMetrics(Theme.font(Theme.BODY, true)).stringWidth(other), y + 14, w);
                ink.setColor(Theme.LINE); ink.fillRoundRect(0, y + 21, room, 5, 5, 5); ink.fillRoundRect(middle + 3, y + 21, room, 5, 5, 5);
                ink.setColor(Theme.ACCENT); ink.fillRoundRect(room - left, y + 21, left, 5, 5, 5); ink.setColor(Theme.INFO); ink.fillRoundRect(middle + 3, y + 21, right, 5, 5, 5);
            }
            ink.dispose();
        }
    }

    /** A match of a list, or the name of the division above the matches: crests, names and the score. */
    static final class Line extends JComponent implements TableCellRenderer, Tables.Custom {
        private static final int WIDE = 860, FRESH = 2;
        private best.I game;
        private best.A last;
        private String title, place;
        private int home, away;
        private boolean live, own;
        private Color back;

        /** Changes together with what the line of a live match shows. */
        static int signature(components.v match) { best.A last = match.tV(); return last == null ? 1 : ((System.identityHashCode(last) * 31 + match.tT() * 100 + match.tU()) * 31 + last.b()) * 4 + (pending(last) ? 2 : 0) + (fresh(last) ? 1 : 0); }
        private static boolean fresh(best.A event) { return event.b() == GOAL && event.en() == a.dV.en() && a.dV.qj() - event.em() <= FRESH; }

        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            last = null; place = null; live = value instanceof components.v;
            if (live) {
                components.v match = (components.v) value; game = match.tR(); title = match.tS(); home = match.tT(); away = match.tU(); last = match.tV();
                if (game != null) place = game.ev() == null ? match.ik() : game.ev().dS() + (match.hU() > 0 ? ", " + Game.number(match.hU()) + " pessoas" : "");
            } else if (value instanceof components.V) {
                components.V match = (components.V) value; game = match.tR(); title = game == null ? Ui.<JLabel>field(match, "QU").getText() : null;
                if (game != null) { home = game.hu(); away = game.hw(); }
            }
            own = game != null && human(game); back = game == null ? Theme.SURFACE : Tables.rowColor(table, row, selected); setToolTipText(game == null ? null : game.hc().getNome() + " x " + game.hd().getNome() + (place == null ? "" : ". " + place)); return this;
        }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); g.setColor(back); g.fillRect(0, 0, w, h);
            if (game == null) { if (title != null) AgendaGames.text(this, g, title, Theme.BODY, true, Theme.MUTED, 18, h - 10, w - 32); return; }
            boolean wide = live && w >= WIDE, below = live && !wide; int middle = w / 2, line = below ? 14 : h / 2, side = wide ? 250 : 12, base = line + 5;
            int[] p = game.hQ(); boolean penalties = !live && p[0] >= 0 && p[1] >= 0; int half = penalties ? 48 : 30;
            if (own) { g.setColor(Theme.ACCENT); g.fillRect(0, 0, 3, h); }
            boolean goal = live && last != null && fresh(last) && !(own && pending(last)); boolean homeGoal = goal && last.et() == 0;
            Graphics2D ink = Icons.smooth(g); ink.setColor(goal ? Theme.SELECTED : live && own && c.a.SR.isUsaCorPlacar() ? Color.decode(ClubScreens.SCORE_COLORS[c.a.SR.getCorPlacar()]) : Theme.FIELD); ink.fillRoundRect(middle - half + 2, line - 11, 2 * half - 4, 22, 8, 8); ink.dispose();
            g.setFont(Theme.font(Theme.CONTROL, true)); FontMetrics m = g.getFontMetrics(); int cross = m.stringWidth(" x "); String one = home + "", two = away + "";
            if (penalties) { one = "(" + p[0] + ") " + one; two += " (" + p[1] + ")"; }
            AgendaGames.text(this, g, " x ", Theme.CONTROL, false, Theme.MUTED, middle - cross / 2, base, 40);
            AgendaGames.text(this, g, one, Theme.CONTROL, true, homeGoal ? Theme.ACCENT : Theme.TEXT, middle - cross / 2 - m.stringWidth(one), base, 80); AgendaGames.text(this, g, two, Theme.CONTROL, true, goal && !homeGoal ? Theme.ACCENT : Theme.TEXT, middle + cross / 2, base, 80);
            Game.crest(game.hc(), 20).paintIcon(this, g, middle - half - 26, line - 10); Game.crest(game.hd(), 20).paintIcon(this, g, middle + half + 6, line - 10);
            Font font = Theme.font(Theme.CONTROL, own); int room = middle - half - 34 - side; String name = Ui.shorten(getFontMetrics(font), game.hc().getNome(), room);
            AgendaGames.text(this, g, name, Theme.CONTROL, own, Theme.TEXT, middle - half - 34 - getFontMetrics(font).stringWidth(name), base, room + 2); AgendaGames.text(this, g, game.hd().getNome(), Theme.CONTROL, own, Theme.TEXT, middle + half + 34, base, room);
            if (wide && place != null) AgendaGames.text(this, g, place, Theme.BODY, false, Theme.MUTED, 14, base, side - 20);
            if (last == null || last.b() < GOAL || last.b() >= ASSIST || own && pending(last)) return;
            String what = name(last.b() == CHANGE ? last.ep() : last.eo()) + "  " + (minute(last).length() > 4 ? "no intervalo" : minute(last)); boolean strong = last.et() == 0 && c.a.SR.isNegritoCasa(); FontMetrics small = getFontMetrics(Theme.font(Theme.CAPTION, strong)); int tall = wide ? h / 2 : h - 12;
            int x = wide ? w - side + 10 : last.et() == 0 ? middle - 8 - 18 - Math.min(small.stringWidth(what), middle - 40) : middle + 8;
            icon(last, 13).paintIcon(this, g, x, tall - 7); AgendaGames.text(this, g, what, Theme.CAPTION, strong, strong ? Theme.TEXT : Theme.MUTED, x + 18, tall + 4, wide ? side - 30 : middle - 38);
        }
    }
}
