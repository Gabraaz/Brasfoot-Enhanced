package mods;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

/** What happened in a match: score, line-ups, events and numbers. */
final class AgendaReport {
    private static final int GOAL = 1, YELLOW = 2, SECOND_YELLOW = 3, RED = 4, INJURY = 5, CHANGE = 6, MISSED = 7, ASSIST = 8;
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

        JTable table = Ui.field(s, "DG"); timeline(table, game);
        JPanel numbers = Ui.card(9, Game.versus("Posse de bola", game.hz()[0], game.hz()[1], "%", null), Game.versus("Finalizações", game.hA()[0], game.hA()[1], "", null), Game.versus("No gol", game.hZ()[0], game.hZ()[1], "", null),
            Game.versus("Para fora", game.ia()[0], game.ia()[1], "", null), Game.versus("Desarmes", game.hB()[0], game.hB()[1], "", null), Game.versus("Passes errados", game.hC()[0], game.hC()[1], "", null));
        JComponent list = Ui.sheet(Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(s, "ut"), table), Ui.empty("clipboard-list", "Jogo sem lances", "Nenhum gol, cartão ou troca foi registrado.")));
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

    // ------------------------------------------------------------------ events

    /** Brasfoot's list, without the lines of the assists, which go beside their goals. */
    private static void timeline(JTable table, best.I game) {
        Map<best.A, String> help = new IdentityHashMap<>(); best.A before = null;
        for (Object x : game.hE()) { best.A event = (best.A) x; if (event.b() == ASSIST && before != null && event.eo() != null) help.put(before, event.eo().getNome()); before = event; }
        Tables.rows(table, 38); Tables.layout(table).hide(0).hide(2).grow(1, "", 200, null).with(new Event(game, help)).apply();
        TableRowSorter<TableModel> order = new TableRowSorter<>(table.getModel()); for (int i = 0; i < 3; i++) order.setSortable(i, false);
        order.setRowFilter(new RowFilter<TableModel, Integer>() { @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) { int kind = ((best.A) row.getValue(1)).b(); return kind >= GOAL && kind < ASSIST; } });
        table.setRowSorter(order);
    }
    private static final class Event extends JComponent implements TableCellRenderer, Tables.Custom {
        private final best.I game; private final Map<best.A, String> help; private best.A event; private Color back;
        Event(best.I game, Map<best.A, String> help) { this.game = game; this.help = help; }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) { event = (best.A) value; back = Tables.rowColor(table, row, false); return this; }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(), half = w / 2 - 44; boolean home = event.et() == 0; g.setColor(back); g.fillRect(0, 0, w, h);
            String when = event.em() == 0 && event.en() == 2 ? "Intervalo" : event.em() + "'" + (event.en() > 0 ? "  " + event.en() + "T" : ""), who = event.eo() == null ? "" : event.eo().getNome(), note = note();
            if (event.b() == CHANGE && event.ep() != null) who = event.ep().getNome();
            g.setFont(Theme.font(Theme.CAPTION, true)); int m = g.getFontMetrics().stringWidth(when); AgendaGames.text(this, g, when, Theme.CAPTION, true, Theme.MUTED, (w - m) / 2, h / 2 + 4, w);
            Icon icon = icon(event); int at = home ? w / 2 - 44 - 18 : w / 2 + 44; if (icon != null) icon.paintIcon(this, g, at, (h - icon.getIconHeight()) / 2);
            int room = half - 18 - 8 - 12; Font strong = Theme.font(Theme.BODY, event.b() == GOAL), small = Theme.font(Theme.CAPTION, false);
            String name = Ui.shorten(getFontMetrics(strong), who, room); int nw = getFontMetrics(strong).stringWidth(name); String more = note == null ? "" : Ui.shorten(getFontMetrics(small), note, room - nw - 8); int mw = getFontMetrics(small).stringWidth(more);
            int x = home ? at - 8 - nw : at + 18 + 8; AgendaGames.text(this, g, name, Theme.BODY, event.b() == GOAL, Theme.TEXT, x, h / 2 + 5, nw + 2);
            if (!more.isEmpty()) AgendaGames.text(this, g, more, Theme.CAPTION, false, Theme.MUTED, home ? x - 8 - mw : x + nw + 8, h / 2 + 5, mw + 2);
        }
        private String note() {
            if (event.b() == CHANGE) return event.eo() == null ? null : "sai " + event.eo().getNome();
            if (event.b() == MISSED) return "perdeu pênalti";
            if (event.b() == INJURY) return "lesão";
            if (event.b() != GOAL) return null;
            String[] kinds = { null, null, "contra", "de pênalti", "de falta", "olímpico" }; String kind = event.el() >= 0 && event.el() < kinds.length ? kinds[event.el()] : null, pass = help.get(event);
            return pass == null ? kind : (kind == null ? "" : kind + ", ") + "passe de " + pass;
        }
    }
    private static Icon icon(best.A event) {
        switch (event.b()) {
            case GOAL: return Icons.of("volleyball", 16, event.el() == 2 ? Theme.DANGER : Theme.ACCENT);
            case YELLOW: return Icons.cards(1, 0, 16); case SECOND_YELLOW: return Icons.cards(1, 1, 16); case RED: return Icons.cards(0, 1, 16);
            case INJURY: return Icons.of("bandage", 16, Theme.DANGER); case CHANGE: return Icons.of("repeat", 16, Theme.INFO); case MISSED: return Icons.of("circle-x", 16, Theme.DANGER); default: return null;
        }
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
                for (best.A event : events) if (event.eo() == player && event.b() <= RED) { Icon icon = icon(event); icon.paintIcon(this, ink, beside, top); top += 15; }
                String name = Ui.shorten(m, player.getNome(), (int) (w * .3)); Rectangle tag = new Rectangle(Math.max(4, Math.min(w - 12 - m.stringWidth(name), x - m.stringWidth(name) / 2 - 4)), y + high - 1, m.stringWidth(name) + 8, 16);
                for (int i = 0; i < names.size(); i++) if (names.get(i).intersects(tag)) { tag.y = names.get(i).y + 17; i = -1; }
                names.add(tag); words.add(name);
            }
            ink.setColor(Theme.tint(Theme.BG, 200)); for (Rectangle r : names) ink.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
            ink.dispose(); for (int i = 0; i < names.size(); i++) AgendaGames.text(this, g, words.get(i), Theme.CAPTION, true, Theme.TEXT, names.get(i).x + 4, names.get(i).y + 12, w);
        }
    }
}
