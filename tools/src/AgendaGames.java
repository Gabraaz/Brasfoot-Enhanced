package mods;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** What the agenda asks Brasfoot about matches and teams, and the drawings its pages share. */
final class AgendaGames {
    static final Locale BRAZIL = new Locale("pt", "BR");
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", BRAZIL), SHORT = DateTimeFormatter.ofPattern("dd/MM/yyyy", BRAZIL);
    private AgendaGames() {}

    // ------------------------------------------------------------------ dates

    /** The day at this position of Brasfoot's season. */
    static LocalDate date(int day) { return date(((best.a) c.a.SR.R().get(day)).a()); }
    private static LocalDate date(Calendar k) { return LocalDate.of(k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH)); }
    static LocalDate today() { return date(c.a.SR.bb()); }
    static LocalDate date(best.I game) { return date(game.hM()); }
    static String words(LocalDate day) { return capital(LONG.format(day)); }
    static String digits(LocalDate day) { return SHORT.format(day); }
    static String capital(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // ------------------------------------------------------------------ matches

    /** Every match of a team in this season, in order. */
    static List<best.I> of(best.ah team) {
        List<best.I> games = new ArrayList<>();
        for (Object day : c.a.SR.R()) for (Object x : ((best.a) day).h()) { best.I game = (best.I) x; if (game.hc() == team || game.hd() == team) games.add(game); }
        return games;
    }
    static best.I next(List<best.I> games) { for (best.I game : games) if (!game.e()) return game; return null; }
    static boolean home(best.I game, best.ah team) { return game.hc() == team; }
    static best.ah rival(best.I game, best.ah team) { return home(game, team) ? game.hd() : game.hc(); }
    /** 1 for a win, 0 for a draw and -1 for a defeat. */
    static int outcome(best.I game, best.ah team) { return Integer.signum(home(game, team) ? game.hu() - game.hw() : game.hw() - game.hu()); }
    static String outcomeName(int outcome) { return outcome > 0 ? "Vitória" : outcome < 0 ? "Derrota" : "Empate"; }
    static Color outcomeColor(int outcome) { return outcome > 0 ? Theme.ACCENT : outcome < 0 ? Theme.DANGER : Theme.MUTED; }
    static String score(best.I game) { return game.hu() + " x " + game.hw(); }
    static String penalties(best.I game) { int[] p = game.hQ(); return p[0] >= 0 && p[1] >= 0 ? p[0] + " x " + p[1] + " nos pênaltis" : null; }
    static String sentence(best.I game) { return game.hc().getNome() + (game.e() ? " " + score(game) + " " : " x ") + game.hd().getNome() + ", " + game.hy().getNome() + ", " + digits(date(game)); }

    /** "3ª rodada" or "Semifinal - 1º jogo". A phase only names its current round, so it points to the one of this match for a moment. */
    static String round(best.I game) {
        best.L phase = game.ht();
        if (phase instanceof f.s) { int n = ((f.s) phase).yF().indexOf(game.hM()); return n < 0 ? "-" : (n + 1) + "ª rodada"; }
        if (!(phase instanceof f.z)) return "-";
        f.z cup = (f.z) phase; int stage = cup.zb(), leg = cup.zr();
        try {
            for (int n = 0; n < cup.zp().size(); n++) {
                f.G pairs = (f.G) cup.zp().get(n); boolean second = pairs.zX().contains(game);
                if (second || pairs.zW().contains(game)) { cup.fe(n); cup.fg(second ? 2 : 1); return cup.io(); }
            }
            return "-";
        } finally { cup.fe(stage); cup.fg(leg); }
    }

    // ------------------------------------------------------------------ teams

    /** Average of the strongest players of some positions, or 0 when the team has no squad yet. */
    static int force(best.ah team, int players, Integer... positions) {
        List<Integer> all = new ArrayList<>();
        for (Object p : team.kc()) if (positions.length == 0 || Arrays.asList(positions).contains(((best.F) p).getPosicao())) all.add(((best.F) p).fi());
        all.sort(Comparator.reverseOrder()); int n = Math.min(players, all.size()), sum = 0;
        for (int force : all.subList(0, n)) sum += force;
        return n == 0 ? 0 : Math.round((float) sum / n);
    }
    static int force(best.ah team) { return force(team, 11); }
    /** "Nacional", "Continental"... */
    static String level(best.ah team) { return best.aq.pZ[team.getReputacao()]; }

    // ------------------------------------------------------------------ drawings

    static void text(JComponent owner, Graphics g, String s, int size, boolean strong, Color color, int x, int baseline, int width) { g.setFont(Theme.font(size, strong)); g.setColor(color); Ui.write(owner, g, Ui.shorten(g.getFontMetrics(), s, width), x, baseline); }
    /** "V 2 x 1" over a tint of its color. Returns its width. */
    static int result(JComponent owner, Graphics g, best.I game, best.ah team, int x, int y) {
        int outcome = outcome(game, team); String s = outcomeName(outcome).charAt(0) + "  " + score(game); Font font = Theme.font(Theme.CAPTION, true); int w = owner.getFontMetrics(font).stringWidth(s) + 14;
        Graphics2D ink = Icons.smooth(g); ink.setColor(Theme.tint(outcomeColor(outcome), 38)); ink.fillRoundRect(x, y, w, 20, 8, 8); ink.dispose();
        text(owner, g, s, Theme.CAPTION, true, outcomeColor(outcome), x + 7, y + 14, w); return w;
    }

    /** One match as a line that can be pressed: the other team, when and where, and the result. */
    static JButton line(best.I game, best.ah team, String hint, Runnable action) {
        best.ah rival = rival(game, team); Icon crest = Game.crest(rival, 28); String note = digits(date(game)).substring(0, 5) + ", " + (home(game, team) ? "em casa" : "fora") + ", " + game.hy().getNome();
        JButton line = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D ink = Icons.smooth(g); int h = getHeight();
                if (getModel().isRollover()) { ink.setColor(Theme.RAISED); ink.fillRoundRect(0, 0, getWidth(), h, 10, 10); }
                if (isFocusOwner()) { ink.setColor(Theme.ACCENT); ink.drawRoundRect(0, 0, getWidth() - 1, h - 1, 10, 10); }
                ink.dispose(); crest.paintIcon(this, g, 8, (h - 28) / 2); int end = getWidth() - 8;
                if (game.e()) { int w = getFontMetrics(Theme.font(Theme.CAPTION, true)).stringWidth("V  " + score(game)) + 16; end -= w; result(this, g, game, team, end, (h - 20) / 2); end -= 8; }
                text(this, g, rival.getNome(), Theme.CONTROL, true, Theme.TEXT, 46, h / 2 - 3, end - 46); text(this, g, note, Theme.CAPTION, false, Theme.MUTED, 46, h / 2 + 14, end - 46);
            }
        };
        line.setContentAreaFilled(false); line.setBorderPainted(false); line.setOpaque(false); line.setRolloverEnabled(true); line.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        line.setPreferredSize(new Dimension(200, 46)); line.setMinimumSize(new Dimension(80, 46)); line.setToolTipText(hint); line.getAccessibleContext().setAccessibleName(sentence(game)); line.addActionListener(e -> action.run());
        return line;
    }
}
