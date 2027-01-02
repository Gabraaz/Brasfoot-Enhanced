package mods;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** The ties of a cup, one column for each stage, with lines from the winners to their next tie. */
final class TableBracket extends JComponent implements Scrollable {
    private static final int ROW = 27, TIE = 2 * ROW, GAP = 28, LEAST = 186, EDGE = 18;

    /** Two clubs, their one or two games and who went on. */
    static final class Tie {
        final best.I first, second;
        final best.ah winner;
        String note;
        private int y;
        Tie(f.G stage, int n) {
            first = (best.I) stage.zW().get(n); second = stage.hO() && n < stage.zX().size() ? (best.I) stage.zX().get(n) : null;
            best.ah won = null; for (Object club : stage.zY()) if (club != null && (club == first.hc() || club == first.hd())) won = (best.ah) club;
            winner = won;
        }
        private best.ah club(int side) { return side == 0 ? first.hc() : first.hd(); }
        private boolean has(best.ah club) { return club != null && (club == first.hc() || club == first.hd()); }
        private static int goals(best.I game, best.ah club) { return game.hc() == club ? game.hu() : game.hw(); }
        private String leg(best.I game, best.ah club) { return game != null && game.e() ? String.valueOf(goals(game, club)) : ""; }
        private String total(best.ah club) {
            if (!first.e()) return "";
            return String.valueOf(goals(first, club) + (second != null && second.e() ? goals(second, club) : 0));
        }
        private String penalties(best.ah club) {
            best.I last = second != null ? second : first; int[] p = last.hQ();
            return !last.e() || p == null || p[0] < 0 || p[1] < 0 ? "" : "(" + (last.hc() == club ? p[0] : p[1]) + ")";
        }
        private String story() { return second == null ? line("", first) : "<html>" + line("Ida: ", first) + "<br>" + line("Volta: ", second) + "</html>"; }
        private static String line(String name, best.I game) {
            String home = TableStandings.name(game.hc()), away = TableStandings.name(game.hd());
            return name + home + (game.e() ? " " + game.hu() + " x " + game.hw() + " " : " x ") + away + (date(game).isEmpty() ? "" : ", " + date(game));
        }
    }
    /** The day of a game, or nothing when it is not in the calendar of this season. */
    static String date(best.I game) { List<?> days = c.a.SR.R(); int n = game.hM(); return n >= 0 && n < days.size() && ((best.a) days.get(n)).h().contains(game) ? ((best.a) days.get(n)).f() : ""; }
    static final class Stage {
        final String name; final List<Tie> ties = new ArrayList<>();
        /** How many ties it will have, for the ones that were not drawn yet. */
        final int expected;
        Stage(String name, int expected) { this.name = name; this.expected = expected; }
    }

    private final List<Stage> stages;
    private final best.ah own;
    private int step, offset;

    TableBracket(List<Stage> all, int from, best.ah own) {
        stages = all.subList(from, all.size()); this.own = own;
        // Each stage follows the order of the next one, so that no line crosses another.
        for (int i = stages.size() - 1; i > 0; i--) {
            List<Tie> next = stages.get(i).ties;
            if (!next.isEmpty()) stages.get(i - 1).ties.sort(Comparator.comparingInt(t -> { int n = target(t, next); return n < 0 ? Integer.MAX_VALUE : 2 * n + (next.get(n).club(0) == t.winner ? 0 : 1); }));
        }
        ToolTipManager.sharedInstance().registerComponent(this);
    }
    private static int target(Tie tie, List<Tie> next) { for (int i = 0; i < next.size(); i++) if (tie.winner != null && next.get(i).has(tie.winner)) return i; return -1; }

    /** The names of the stages, which stay above the ties while they scroll. */
    JComponent header() {
        return new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(TableBracket.this.getPreferredSize().width, 34); }
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.SURFACE); g.fillRect(0, 0, getWidth(), getHeight()); g.setFont(Theme.font(Theme.BODY, true)); FontMetrics m = g.getFontMetrics(); double column = column(getWidth());
                for (int i = 0; i < stages.size(); i++) { g.setColor(Theme.MUTED); Ui.write(this, g, Ui.shorten(m, stages.get(i).name, (int) column), (int) (EDGE + i * (column + GAP)) + 2, 21); }
            }
        };
    }
    private double column(int width) { return Math.min(380, (width - 2 * EDGE - GAP * (stages.size() - 1)) / (double) stages.size()); }
    private int height() { int most = 1; for (Stage s : stages) most = Math.max(most, Math.max(s.ties.size(), s.ties.isEmpty() ? s.expected : 0)); return most; }

    /** Puts every tie between the two it came from. */
    private void place() {
        int most = height(); step = Math.max(TIE + 14, Math.min(130, (getHeight() - 12) / most)); offset = (step - TIE) / 2;
        List<Tie> before = null;
        for (Stage s : stages) {
            int free = 0;
            for (int i = 0; i < s.ties.size(); i++) {
                Tie t = s.ties.get(i); int sum = 0, feeders = 0;
                if (before != null) for (Tie b : before) if (t.has(b.winner)) { sum += b.y; feeders++; }
                int wanted = feeders > 0 && t.note == null ? sum / feeders : before == null ? offset + i * step : free;
                t.y = Math.max(wanted, free); free = t.y + TIE + (i + 1 < s.ties.size() && s.ties.get(i + 1).note != null ? 44 : 14);
            }
            if (!s.ties.isEmpty()) before = s.ties;
        }
    }
    private int lowest() { int y = 0; for (Stage s : stages) for (Tie t : s.ties) y = Math.max(y, t.y + TIE); return y; }

    @Override protected void paintComponent(Graphics g) {
        place(); double column = column(getWidth()); Graphics2D a = Icons.smooth(g); a.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < stages.size(); i++) {
            Stage s = stages.get(i); int x = (int) (EDGE + i * (column + GAP)), w = (int) column;
            for (Tie t : s.ties) {
                int next = i + 1 < stages.size() ? target(t, stages.get(i + 1).ties) : -1;
                if (next >= 0) {
                    Tie n = stages.get(i + 1).ties.get(next); int side = n.club(0) == t.winner ? 0 : 1, middle = x + w + GAP / 2, from = t.y + TIE / 2, to = n.y + ROW * side + ROW / 2;
                    a.setColor(t.winner == own ? Theme.ACCENT : Theme.EDGE); Path2D p = new Path2D.Double(); p.moveTo(x + w, from); p.lineTo(middle, from); p.lineTo(middle, to); p.lineTo(x + w + GAP, to); a.draw(p);
                }
                paint(g, a, t, x, w);
            }
            if (s.ties.isEmpty()) waiting(g, a, s, x, w, height());
        }
        a.dispose();
    }
    private void paint(Graphics g, Graphics2D a, Tie t, int x, int w) {
        if (t.note != null) { g.setFont(Theme.font(Theme.CAPTION, true)); g.setColor(Theme.MUTED); Ui.write(this, g, t.note, x + 2, t.y - 9); }
        a.setColor(Theme.RAISED); a.fill(new RoundRectangle2D.Double(x, t.y, w, TIE, 10, 10));
        a.setColor(Theme.LINE); a.fillRect(x + 8, t.y + ROW, w - 16, 1);
        if (t.has(own)) { a.setColor(Theme.ACCENT); a.draw(new RoundRectangle2D.Double(x, t.y, w, TIE, 10, 10)); }
        String date = t.first.e() ? "" : date(t.first); if (!date.isEmpty()) date = date.substring(0, 5); int free = x + w - 10;
        if (!date.isEmpty()) { g.setFont(Theme.font(Theme.CAPTION, false)); g.setColor(Theme.MUTED); free = end(g, date, free, t.y + ROW - 5, 34); }
        for (int side = 0; side < 2; side++) {
            best.ah club = t.club(side); int y = t.y + side * ROW, line = y + 18, right = free; boolean won = club != null && club == t.winner, lost = t.winner != null && !won;
            Font strong = Theme.font(Theme.BODY, true), normal = Theme.font(Theme.BODY, false);
            Game.crest(club, 18).paintIcon(this, g, x + 9, y + (ROW - 18) / 2);
            if (club != null && t.first.e()) {
                g.setFont(strong); g.setColor(lost ? Theme.MUTED : Theme.TEXT); right = end(g, t.total(club), right, line, 16);
                g.setFont(normal); g.setColor(won ? Theme.ACCENT : Theme.MUTED); String p = t.penalties(club); if (!p.isEmpty()) right = end(g, p, right, line, 22);
                if (t.second != null) { g.setColor(Theme.FAINT); right = end(g, t.leg(t.second, club), right, line, 14); right = end(g, t.leg(t.first, club), right, line, 14); }
            }
            g.setFont(won ? strong : normal); g.setColor(lost || club == null ? Theme.MUTED : Theme.TEXT);
            Ui.write(this, g, Ui.shorten(g.getFontMetrics(), TableStandings.name(club), right - x - 36), x + 34, line);
        }
    }
    /** Writes up to a right edge and says where the text before it must end. */
    private int end(Graphics g, String s, int right, int line, int least) { int w = g.getFontMetrics().stringWidth(s); if (!s.isEmpty()) Ui.write(this, g, s, right - w, line); return right - Math.max(least, w) - 4; }

    private void waiting(Graphics g, Graphics2D a, Stage s, int x, int w, int most) {
        int n = Math.max(1, s.expected); double each = step * most / (double) n;
        for (int i = 0; i < n; i++) {
            int y = (int) (i * each + (each - TIE) / 2);
            a.setColor(Theme.LINE); a.draw(new RoundRectangle2D.Double(x, y, w, TIE, 10, 10));
            g.setFont(Theme.font(Theme.BODY, false)); g.setColor(Theme.FAINT); Ui.write(this, g, "A definir", x + 14, y + TIE / 2 + 5);
        }
    }

    @Override public String getToolTipText(MouseEvent e) {
        int i = (int) ((e.getX() - EDGE) / (column(getWidth()) + GAP)); if (i < 0 || i >= stages.size()) return null;
        for (Tie t : stages.get(i).ties) if (e.getY() >= t.y && e.getY() < t.y + TIE && e.getX() < EDGE + i * (column(getWidth()) + GAP) + column(getWidth())) return t.story();
        return null;
    }
    @Override public Dimension getPreferredSize() {
        if (getHeight() > 0) place();
        return new Dimension(2 * EDGE + stages.size() * LEAST + (stages.size() - 1) * GAP, Math.max(height() * (TIE + 14), lowest() > getHeight() ? lowest() + 12 : 0) + 12);
    }
    @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(600, 300); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 40; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return (o == SwingConstants.VERTICAL ? r.height : r.width) - 60; }
    @Override public boolean getScrollableTracksViewportWidth() { return getParent().getWidth() > getPreferredSize().width; }
    @Override public boolean getScrollableTracksViewportHeight() { return getParent().getHeight() > getPreferredSize().height; }
}
