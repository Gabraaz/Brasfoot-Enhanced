package mods;

import java.awt.*;
import java.util.List;
import javax.swing.*;

/** A penalty during the match and the shootout that decides a tie. Both run by themselves, on timers of Brasfoot. */
public final class MatchPenalties {
    private static final String KICKS = "mods.kicks";
    private MatchPenalties() {}

    /** The kick (a.gb), told in four sentences. */
    static void kick(JComponent s, View v) {
        components.v match = Ui.field(s, "Db"); best.A event = Ui.field(s, "JO"); best.I game = match.tR(); JLabel said = Ui.field(s, "JU"), club = Ui.field(s, "vf"); club.setIcon(Game.crest(event.cu(), 30)); club.setText("Pênalti para " + event.cu().getNome());
        Ui.Paragraph words = Ui.height(Ui.paragraph(text(said)), 64);
        words.setFont(Theme.font(Theme.TITLE, true)); words.setForeground(Theme.TEXT); int before = match.tT() + match.tU();
        said.addPropertyChangeListener("text", e -> { words.setForeground(match.tT() + match.tU() > before ? Theme.ACCENT : event.b() == MatchParts.MISSED ? Theme.DANGER : Theme.TEXT); words.setText(text(said)); });
        JPanel photo = Ui.stage("penalti", "bottom", new BorderLayout()); best.F keeper = Ui.field(s, "JP");
        JPanel who = Ui.row(28, person("Batedor", Ui.field(s, "ef")), keeper == null ? null : person("Goleiro", keeper), Ui.fill());
        photo.add(Ui.pad(Ui.col(10, words, who), 0, 24, 22, 24), BorderLayout.SOUTH); Ui.height(photo, 400);
        v.card("Pênalti", 760).titled(Ui.size(Ui.heading(club), 18, true)).subtitle(event.em() + "' do " + event.en() + "º tempo, " + game.hc().getNome() + " " + match.tT() + " x " + match.tU() + " " + game.hd().getNome()).body(photo);
    }
    private static String text(JLabel said) { return Ui.plain(said.getText()).replace("penalty", "pênalti"); }
    private static JComponent person(String role, best.F player) { return Ui.col(1, Ui.muted(role), Ui.strong(player.getNome())); }

    /** Kick by kick until somebody wins (a.bg). */
    static void shootout(JComponent s, View v) {
        best.I game = Ui.field(s, "zz"); JLabel said = Ui.field(s, "zQ"), home = Ui.field(s, "zN"), away = Ui.field(s, "zR"), status = Ui.center(Ui.size(Ui.heading("Preparando as cobranças"), 18, true)); JButton next = Ui.primary(Ui.<JButton>field(s, "zK"), "Continuar", null);
        said.addPropertyChangeListener("text", e -> status.setText(said.getText())); next.setEnabled(false);
        for (JLabel l : new JLabel[] { home, away }) Ui.size(Ui.number(l), 44, true);
        Kicks kicks = new Kicks(Ui.field(s, "zJ")); s.putClientProperty(KICKS, kicks); String leg = MatchParts.firstLeg(game);
        JPanel score = Ui.col(2, Ui.row(16, home, Ui.size(Ui.muted("x"), Theme.SECTION, false), away), Ui.center(Ui.muted("no jogo, " + game.hu() + " x " + game.hw())));
        v.card("Disputa de pênaltis", 640).subtitle(game.hy().getNome() + (leg == null ? "" : ". " + leg)).body(Ui.col(16, Game.duel(game.hc(), score, game.hd(), 72), Ui.height(status, 30), Ui.line(), Ui.height(Ui.scrollColumn(kicks), 5 * Kicks.ROW), Ui.height(Ui.row(0, Ui.fill(), next), 40))).enter(next);
    }
    /** Called by Brasfoot, outside the event thread, after somebody steps up and after each kick. */
    public static void kick(Object screen) {
        JComponent s = (JComponent) screen;
        EventQueue.invokeLater(() -> {
            JButton next = Ui.field(s, "zK"); if (next.isVisible() && !next.isEnabled()) { next.setEnabled(true); next.requestFocusInWindow(); }
            Kicks kicks = (Kicks) s.getClientProperty(KICKS); if (kicks == null) return;
            kicks.revalidate(); kicks.repaint(); EventQueue.invokeLater(() -> kicks.scrollRectToVisible(new Rectangle(0, kicks.getHeight() - 1, 1, 1)));
        });
    }
    /** One line for each pair of kicks. */
    private static final class Kicks extends JComponent {
        static final int ROW = 36; private static final int TURNS = 5;
        private final List<?> all;
        Kicks(List<?> all) { this.all = all; }
        private int turns() { return Math.max(TURNS, (all.size() + 1) / 2); }
        @Override public Dimension getPreferredSize() { return new Dimension(400, turns() * ROW); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), middle = w / 2; Graphics2D ink = Icons.smooth(g); ink.setStroke(new BasicStroke(1.5f)); Font font = Theme.font(Theme.CONTROL, false);
            for (int i = 0; i < 2 * turns(); i++) {
                components.X kick = i < all.size() ? (components.X) all.get(i) : null; boolean home = i % 2 == 0; int y = i / 2 * ROW, x = home ? middle - 52 : middle + 28, top = y + (ROW - 24) / 2, base = y + ROW / 2 + 5; String turn = String.valueOf(i / 2 + 1);
                if (home) { if (i % 4 == 2) { g.setColor(Theme.STRIPE); g.fillRect(0, y, w, ROW); } AgendaGames.text(this, g, turn, Theme.BODY, true, Theme.MUTED, middle - getFontMetrics(Theme.font(Theme.BODY, true)).stringWidth(turn) / 2, base, 30); }
                int result = kick == null ? -2 : kick.ut(); ink.setColor(result == 1 ? Theme.ACCENT : result == 0 ? Theme.DANGER_DEEP : result == -1 ? Theme.WARNING : Theme.LINE);
                if (result >= 0) { ink.fillOval(x, top, 24, 24); Icons.of(result == 1 ? "check" : "x", 15, result == 1 ? Theme.ON_ACCENT : Theme.TEXT).paintIcon(this, g, x + 5, top + 5); } else ink.drawOval(x + 1, top + 1, 22, 22);
                if (kick != null) { String name = Ui.shorten(getFontMetrics(font), kick.x().getNome(), middle - 80); AgendaGames.text(this, g, name, Theme.CONTROL, false, result == 0 ? Theme.MUTED : Theme.TEXT, home ? x - 14 - getFontMetrics(font).stringWidth(name) : x + 38, base, middle); }
            }
            ink.dispose();
        }
    }
}
