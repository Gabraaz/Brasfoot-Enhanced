package mods;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** Standings, rounds, head to head and the team of the round. */
final class TableScreens {
    private TableScreens() {}
    static void register() {
        Screens.add("a.ay", (s, v) -> new TableStandings(s).open(v));
        // The older version of the same screen, with fewer competitions and no statistics.
        Screens.add("a.al", (s, v) -> new TableStandings(new a.ay(Ui.field(s, "ub"), Ui.field(s, "wb"))).open(v));
        Screens.add("a.aL", TableScreens::rivals);
        Screens.add("a.iu", TableScreens::eleven);
    }

    /** Every game between two clubs, compared again as soon as one of them changes. */
    private static void rivals(JComponent s, View v) {
        JComboBox<?> one = Ui.input(Ui.<JComboBox<?>>field(s, "yr")), other = Ui.input(Ui.<JComboBox<?>>field(s, "ys")); JButton compare = Ui.field(s, "yq"); JTable games = Ui.field(s, "vN"); JPanel summary = Ui.col(20);
        compare.setVisible(false);
        Runnable show = () -> {
            best.ah home = Ui.field(s, "ym"), away = Ui.field(s, "yn"); summary.removeAll();
            if (other.getItemCount() == 0) summary.add(Ui.empty("swords", "Nenhum confronto registrado", "Este time ainda não enfrentou ninguém nesta carreira. Escolha outro."));
            else {
                int[] wins = { number(s, "yC"), number(s, "yE"), number(s, "yD") };
                summary.add(Game.duel(home, Ui.col(0, Ui.center(Ui.number(new JLabel(String.valueOf(number(s, "yG"))))), Ui.center(Ui.muted(number(s, "yG") == 1 ? "jogo" : "jogos"))), away, 72));
                summary.add(Ui.col(10, Ui.row(8, Ui.strong(Ui.<JLabel>field(s, "yC")), Ui.fill(), Ui.muted(Ui.<JLabel>field(s, "yE")), Ui.fill(), Ui.strong(Ui.<JLabel>field(s, "yD"))), Ui.share(wins, Theme.ACCENT, Theme.EDGE, Theme.INFO),
                    Ui.row(8, Ui.muted(Ui.<JLabel>field(s, "yw")), Ui.fill(), Ui.muted(Ui.<JLabel>field(s, "yx")))));
                summary.add(Ui.line()); summary.add(best(s, home, "yy")); summary.add(best(s, away, "yz"));
            }
            summary.revalidate(); summary.repaint();
        };
        boolean[] queued = { false };
        java.awt.event.ActionListener change = e -> { if (!queued[0]) { queued[0] = true; SwingUtilities.invokeLater(() -> { queued[0] = false; if (other.getItemCount() > 0) Ui.click(compare); show.run(); }); } };
        one.addActionListener(change); other.addActionListener(change); show.run();
        Tables.layout(games).fixed("Data", "Data", 110, null).grow(1, "Mandante", 170, null).right().with(new Side(true)).fixed(2, "Placar", 110, null).grow(3, "Visitante", 170, null).with(new Side(false)).grow("Competição", "Competição", 190, null).above(620).apply();
        JComponent left = Ui.card(22, Ui.grid(2, 12, 0, Ui.labeled("Time", one), Ui.labeled("Adversário", other)), summary);
        v.page("Confrontos").close(Ui.<JButton>field(s, "vm")).body(Ui.row(16, Ui.width(Ui.align(left, "start"), 480), Ui.grow(Ui.align(Ui.sheet(Ui.heading("Jogos nesta temporada"),
            Ui.orEmpty(games, Ui.table(Ui.<JScrollPane>field(s, "ut"), games), Ui.empty("calendar-x", "Nenhum jogo nesta temporada", "Os jogos entre os dois times aparecem aqui assim que forem marcados."))), "fill"))));
    }
    /** A club of a game, with its crest on the side of the score. */
    private static final class Side extends javax.swing.table.DefaultTableCellRenderer {
        private final boolean home;
        Side(boolean home) { this.home = home; setHorizontalTextPosition(home ? LEADING : TRAILING); }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            best.ah club = home ? ((best.I) value).hc() : ((best.I) value).hd(); super.getTableCellRendererComponent(table, TableStandings.name(club), selected, false, row, column); setIcon(Game.crest(club, 20)); return this;
        }
    }
    private static int number(JComponent s, String field) { String digits = Ui.<JLabel>field(s, field).getText().replaceAll("\\D", ""); return digits.isEmpty() ? 0 : Integer.parseInt(digits); }
    private static JComponent best(JComponent s, best.ah club, String field) { JLabel l = Ui.text(Ui.<JLabel>field(s, field)); if (l.getText().isEmpty()) l.setText("Ainda não venceu"); return Ui.stat("Maior vitória: " + club.getNome(), l); }

    /** Places of the eleven on the pitch, in the order of Brasfoot: across and down, from 0 to 1. */
    private static final double[][] PLACES = { { .5, .9 }, { .87, .7 }, { .32, .75 }, { .68, .75 }, { .13, .7 }, { .3, .52 }, { .7, .52 }, { .3, .33 }, { .7, .33 }, { .32, .13 }, { .68, .13 } };
    private static final int[] SLOTS = { 1, 9, 3, 5, 2, 11, 13, 14, 16, 22, 24 };

    private static void eleven(JComponent s, View v) {
        boolean season = Ui.<Integer>field(s, "w") == 1; Nav.at(s, season ? "Time do Ano" : "Time da Rodada"); JComboBox<?> country = Ui.input(Ui.<JComboBox<?>>field(s, "ue")), division = Ui.input(Ui.<JComboBox<?>>field(s, "vv")), round = Ui.input(Ui.<JComboBox<?>>field(s, "MG"));
        // The team of the current year only exists after the last round.
        if (season && round.getItemCount() > 1 && Ui.<f.B>field(s, "vu").zI().size() < round.getItemCount()) round.setSelectedIndex(round.getItemCount() - 2);
        List<?> slots = Ui.field(s, "AE"); JPanel list = Ui.col(0), body = Ui.panel(new BorderLayout());
        JButton back = Ui.iconButton(new JButton(), "chevron-left", season ? "Ano anterior" : "Rodada anterior"), next = Ui.iconButton(new JButton(), "chevron-right", season ? "Próximo ano" : "Próxima rodada");
        back.addActionListener(e -> round.setSelectedIndex(round.getSelectedIndex() - 1)); next.addActionListener(e -> round.setSelectedIndex(round.getSelectedIndex() + 1));
        Pitch pitch = new Pitch(); JComponent full = Ui.row(16, Ui.grow(Ui.align(pitch, "fill"), 3), Ui.grow(Ui.width(Ui.align(Ui.sheet(Ui.heading("Escalação"), Ui.scrollColumn(Ui.pad(list, 0, 18, 12, 18))), "fill"), 380), 1));
        JPanel empty = Ui.sheet(Ui.empty("shirt", season ? "Nenhum time do ano ainda" : "Nenhum time da rodada ainda", season ? "Ele é escolhido no fim de cada temporada." : "Ele é escolhido depois de cada rodada desta divisão."));
        Runnable show = () -> {
            int n = round.getSelectedIndex(); back.setEnabled(n > 0); next.setEnabled(n >= 0 && n < round.getItemCount() - 1); list.removeAll(); pitch.players.clear(); pitch.clubs.clear(); pitch.star = Ui.field(s, "MF");
            for (int slot : SLOTS) { components.ao place = (components.ao) slots.get(slot); pitch.players.add(place.x()); pitch.clubs.add(Ui.field(place, "cg")); }
            for (int i = 0; i < SLOTS.length; i++) { best.F player = pitch.players.get(i); if (player != null) list.add(line(player, pitch.clubs.get(i), player == pitch.star)); }
            if (pitch.star != null && !pitch.players.contains(pitch.star)) list.add(line(pitch.star, pitch.star.fg(), true));
            body.removeAll(); body.add(list.getComponentCount() == 0 ? empty : full); body.revalidate(); body.repaint();
        };
        boolean[] queued = { false };
        java.awt.event.ActionListener change = e -> { if (!queued[0]) { queued[0] = true; SwingUtilities.invokeLater(() -> { queued[0] = false; show.run(); }); } };
        country.addActionListener(change); division.addActionListener(change); round.addActionListener(change); show.run();
        v.page(season ? "Time do ano" : "Time da rodada").close(Ui.<JButton>field(s, "vm"))
            .body(Ui.col(16, Ui.row(10, Ui.width(country, 220), Ui.width(division, 150), 14, back, Ui.width(round, 150), next, Ui.fill()), Ui.grow(body)));
    }
    private static JComponent line(best.F player, best.ah club, boolean star) {
        JLabel position = Ui.width(Ui.muted(best.aq.rI[player.getPosicao()]), 22), name = Ui.strong(player.getNome());
        if (star) { name.setIcon(Icons.of("star", 15, Theme.WARNING)); name.setHorizontalTextPosition(SwingConstants.LEADING); name.setToolTipText("Melhor jogador do ano"); }
        return Ui.height(Ui.row(12, position, new JLabel(Game.crest(club, 28)), Ui.grow(Ui.col(1, name, Ui.muted(TableStandings.name(club))))), 52);
    }

    /** The eleven on a field seen from above. */
    private static final class Pitch extends JComponent {
        final List<best.F> players = new ArrayList<>(); final List<best.ah> clubs = new ArrayList<>(); best.F star;
        @Override public Dimension getPreferredSize() { return new Dimension(560, 400); }
        @Override public Dimension getMinimumSize() { return new Dimension(300, 200); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); Graphics2D a = Icons.smooth(g); Game.pitch(a, w, h);
            int crest = Math.max(30, Math.min(56, h / 15)), size = h > 700 ? Theme.HEADING : Theme.CONTROL;
            for (int i = 0; i < players.size(); i++) {
                best.F player = players.get(i); if (player == null) continue;
                int x = (int) (PLACES[i][0] * w), y = (int) (PLACES[i][1] * h) - crest / 2; Game.crest(clubs.get(i), crest).paintIcon(this, g, x - crest / 2, y - crest / 2);
                g.setFont(Theme.font(size, true)); FontMetrics m = g.getFontMetrics(); String name = player.getNome(); int tw = m.stringWidth(name), top = y + crest / 2 + 5;
                a.setColor(Theme.tint(Theme.BG, 215)); a.fillRoundRect(x - tw / 2 - 9, top, tw + 18, size + 10, 12, 12);
                if (player == star) { a.setColor(Theme.WARNING); a.drawRoundRect(x - tw / 2 - 9, top, tw + 18, size + 10, 12, 12); }
                g.setColor(Theme.TEXT); Ui.write(this, g, name, x - tw / 2, top + (size + 10 - m.getHeight()) / 2 + m.getAscent());
            }
            a.dispose();
        }
    }
}
