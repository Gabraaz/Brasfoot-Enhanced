package mods;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** What happened in a match: score, line-ups, events and numbers. */
final class AgendaReport {
    private AgendaReport() {}

    static void compose(JComponent s, View v) {
        best.I game = ((components.v) Ui.field(s, "Db")).tR(); List<best.A> events = new ArrayList<>(); for (Object e : game.hE()) events.add((best.A) e);
        JLabel place = Ui.field(s, "Cg"), crowd = Ui.field(s, "Dy"), income = Ui.field(s, "Dz");
        for (JLabel l : new JLabel[] { place, crowd, income }) { Ui.muted(l); if (l.getText().isEmpty() || l.getText().equals("n/i")) l.setVisible(false); }
        Ui.icon(place, "stadium", 16); Ui.icon(crowd, "users", 16); Ui.icon(income, "banknote", 16); if (game.hU() > 0) crowd.setText(Game.number(game.hU()));
        // Name and score of each team, and the numbers written as HTML, are drawn again below.
        for (String old : new String[] { "zO", "zP", "xI" }) Ui.<JLabel>field(s, old).setVisible(false);
        String round = AgendaGames.round(game), shootout = AgendaGames.penalties(game);
        JPanel middle = Ui.col(2, Ui.center(Ui.size(Ui.heading(AgendaGames.score(game)), Theme.NUMBER, true)), shootout == null ? null : Ui.center(Ui.muted(shootout)));
        JPanel facts = Ui.row(20, Ui.fill(), Ui.icon(Ui.muted(game.hy().getNome() + (round.equals("-") ? "" : ", " + round)), "trophy", 16), Ui.icon(Ui.muted(AgendaGames.digits(AgendaGames.date(game))), "calendar", 16), place, crowd, income, Ui.fill());

        MatchParts.Feed feed = new MatchParts.Feed(false); feed.show(game); MatchParts.Numbers figures = new MatchParts.Numbers(); figures.show(game);
        JComponent list = Ui.sheet(Ui.heading("Lances"), Ui.scrollColumn(feed)), numbers = Ui.card(0, figures);
        JPanel center = new JPanel(null) {
            /** The numbers go below the events or, in a low window, beside them. */
            @Override public void doLayout() {
                int w = getWidth(), h = getHeight(), high = numbers.getPreferredSize().height, wide = 236; boolean below = h >= 520;
                list.setBounds(0, 0, below ? w : w - wide - 16, below ? h - high - 16 : h); numbers.setBounds(below ? 0 : w - wide, below ? h - high : 0, below ? w : wide, below ? high : h);
            }
        };
        center.setOpaque(false); center.add(list); center.add(numbers);
        JPanel pitches = new JPanel(new Flex(false, 16)) {
            /** Each pitch is as wide as its height asks for, and the middle keeps the rest. */
            @Override public void doLayout() { int wide = Math.max(240, Math.min(getWidth() / 4, (getHeight() - 52) * 340 / 540 + 24)); Ui.width((JComponent) getComponent(0), wide); Ui.width((JComponent) getComponent(2), wide); super.doLayout(); }
        };
        pitches.setOpaque(false); pitches.add(Ui.align(side(s, game.hc(), "AE", "AL", "DB", events), "fill")); pitches.add(Ui.grow(Ui.align(center, "fill"))); pitches.add(Ui.align(side(s, game.hd(), "Dc", "Dd", "DC", events), "fill"));
        v.page("Súmula").close(Ui.<JButton>field(s, "vm")).body(Ui.col(16, Ui.card(10, Game.duel(game.hc(), middle, game.hd(), 44), facts), Ui.grow(pitches)));
    }

    // ------------------------------------------------------------------ line-ups

    private static JComponent side(JComponent s, best.ah club, String places, String shirt, String formation, List<best.A> events) {
        JLabel shape = Ui.muted(Ui.<JLabel>field(s, formation)); shape.setToolTipText("Formação");
        return Ui.sheet(Ui.row(8, new JLabel(Game.crest(club, 20)), Ui.grow(Ui.strong(club.getNome())), shape), Ui.pad(Ui.col(0, Ui.grow(new Pitch(Ui.field(s, places), Ui.field(s, shirt), Ui.field(s, "AI"), events))), 0, 12, 12, 12));
    }
    /** The eleven on the pitch, in the places Brasfoot uses, at any size. */
    private static final class Pitch extends JComponent {
        private static final double WIDTH = 340, HEIGHT = 540; private static final int KEEPER = 1, LAST = 25, TOP = 37, BOTTOM = 489;
        private final List<?> places; private final ImageIcon shirt, keeper; private final List<best.A> events; private final int[][] spots = Ui.field(new components.ao(), "RL");
        Pitch(List<?> places, ImageIcon shirt, ImageIcon keeper, List<best.A> events) { this.places = places; this.shirt = shirt; this.keeper = keeper; this.events = events; setMinimumSize(new Dimension(120, 180)); setPreferredSize(new Dimension(300, 420)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D ink = Icons.smooth(g); int w = getWidth(), h = getHeight(); Game.pitch(ink, w, h);
            double scale = Math.min(w / WIDTH, h / HEIGHT); int size = (int) Math.round(Math.min(44, 42 * Math.max(.75, scale))); ink.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            Font font = Theme.font(Theme.CAPTION, true); FontMetrics m = getFontMetrics(font); List<Rectangle> names = new ArrayList<>(); List<String> words = new ArrayList<>();
            for (int n = KEEPER; n <= LAST; n++) {
                best.F player = ((components.ao) places.get(n)).x(); if (player == null) continue;
                Image image = (n == KEEPER ? keeper : shirt).getImage(); int high = size * image.getHeight(null) / Math.max(1, image.getWidth(null));
                int x = (int) ((spots[n][0] - 45 + 20) * w / WIDTH), y = 14 + (h - 14 - high - 28) * (spots[n][1] - TOP) / (BOTTOM - TOP);
                ink.drawImage(image, x - size / 2, y, size, high, null); int beside = x + size / 2 - 4, top = y;
                for (best.A event : events) if (event.eo() == player && event.b() <= MatchParts.RED) { Icon icon = MatchParts.icon(event, 16); icon.paintIcon(this, ink, beside, top); top += 15; }
                String name = Ui.shorten(m, player.getNome(), (int) (w * .3)); Rectangle tag = new Rectangle(Math.max(4, Math.min(w - 12 - m.stringWidth(name), x - m.stringWidth(name) / 2 - 4)), y + high - 1, m.stringWidth(name) + 8, 16);
                for (int i = 0; i < names.size(); i++) if (names.get(i).intersects(tag)) { tag.y = names.get(i).y + 17; i = -1; }
                names.add(tag); words.add(name);
            }
            ink.setColor(Theme.tint(Theme.BG, 200)); for (Rectangle r : names) ink.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
            ink.dispose(); for (int i = 0; i < names.size(); i++) AgendaGames.text(this, g, words.get(i), Theme.CAPTION, true, Theme.TEXT, names.get(i).x + 4, names.get(i).y + 12, w);
        }
    }
}
