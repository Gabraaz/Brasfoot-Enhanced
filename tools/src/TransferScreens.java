package mods;

import best.F;
import best.ah;
import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.*;

/** The latest transfers and changes of coach, the auctions and the offers for juniors. */
final class TransferScreens {
    private TransferScreens() {}
    static void register() {
        Screens.add("a.hC", TransferScreens::latest);
        Screens.add("a.iX", TransferScreens::sale);
        Screens.add("a.dz", TransferScreens::auction);
        Screens.add("a.cz", TransferScreens::offer);
    }

    // ------------------------------------------------------------------ a.hC

    private static void latest(JComponent s, View v) {
        JTable table = Ui.field(s, "LC"); JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar por nome"); JPanel sums = Ui.row(36); boolean players = table.getModel() instanceof b.W;
        Nav.at(s, players ? "Transferências de Jogadores" : "Últimas trocas de técnicos");
        TableRowSorter<TableModel> order = new TableRowSorter<>(table.getModel()); for (int i = 0; i < table.getColumnCount(); i++) { int column = i; order.setComparator(i, (x, y) -> compare(key(x, column), key(y, column))); }
        table.setRowSorter(order);
        if (players) Tables.layout(table).fixed("Data", "Data", 110, null).with(new Cell(0)).grow("Jogador", "Jogador", 200, null).with(new Cell(1)).grow("Origem", "Origem", 190, null).with(new Cell(2)).grow("Destino", "Destino", 190, null).with(new Cell(3)).fixed("Valor", "Valor", 110, null).with(new Cell(4)).apply();
        else Tables.layout(table).fixed("Data", "Data", 110, null).with(new Cell(0)).grow("Time", "Time", 190, null).with(new Cell(1)).grow("Entra", "Chega", 190, null).with(new Cell(2)).grow("Sai", "Sai", 190, null).with(new Cell(3)).apply();
        Runnable filter = () -> {
            String wanted = Ui.simple(search.getText()); int columns = table.getModel().getColumnCount();
            order.setRowFilter(wanted.isEmpty() ? null : new RowFilter<TableModel, Integer>() { @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) { for (int i = 1; i < columns; i++) if (Ui.simple(String.valueOf(key(row.getValue(i), i))).contains(wanted)) return true; return false; } });
        };
        Ui.typed(search, filter);
        JComponent whose = null;
        if (players) {
            ah club = Ui.field(s, "uk"); JComboBox<?> native_ = Ui.field(s, "GD"); List<?> shown = Ui.field(s, "uK");
            Runnable show = () -> { ((AbstractTableModel) table.getModel()).fireTableDataChanged(); sum(sums, shown, native_.getSelectedIndex() == 1 ? club : null); };
            // Brasfoot changes its list without telling the table.
            native_.addActionListener(e -> SwingUtilities.invokeLater(show)); show.run();
            whose = Ui.choices(1 - native_.getSelectedIndex(), n -> native_.setSelectedIndex(1 - n), club.getNome(), "Todos os times");
        }
        v.page(players ? "Últimas transferências" : "Últimas trocas de técnicos").limit(1320).close(Ui.<JButton>field(s, "vm")).focus(search).body(Ui.col(16, Ui.row(16, whose, Ui.width(search, 280), Ui.fill(), sums),
            Ui.grow(Ui.sheet(Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(s, "ut"), table), players ? Ui.empty("arrow-left-right", "Nenhuma transferência", "As compras e vendas aparecem aqui assim que acontecem.") : Ui.empty("user-cog", "Nenhuma troca de técnico", "As demissões e contratações aparecem aqui assim que acontecem."))))));
    }
    /** What the club paid and received in the transfers of the list. */
    private static void sum(JPanel sums, List<?> transfers, ah club) {
        sums.removeAll(); sums.setVisible(club != null);
        if (club != null) {
            long paid = 0, received = 0; int bought = 0, sold = 0;
            for (Object x : transfers) { best.ap t = (best.ap) x; if (t.lZ() == club.lk()) { bought++; paid += t.lY(); } else { sold++; received += t.lY(); } }
            sums.add(Ui.pair("Chegaram " + bought, Ui.strong(Game.money(paid)))); sums.add(Ui.pair("Saíram " + sold, Ui.strong(Game.money(received)))); sums.add(Ui.pair("Saldo", Ui.color(Ui.strong((received < paid ? "- " : "") + Game.money(Math.abs(received - paid))), received < paid ? Theme.DANGER : Theme.ACCENT)));
        }
        sums.revalidate(); sums.repaint();
    }
    /** What a column shows, in the form it is sorted by. */
    private static Object key(Object row, int column) {
        if (row instanceof best.ap) {
            best.ap t = (best.ap) row; String[] day = t.f().split("/");
            switch (column) { case 0: return String.format("%s%2s%2s", day[2], day[1], day[0]).replace(' ', '0'); case 1: return t.x().getNome(); case 2: return t.ma() < 0 ? "" : t.mc(); case 3: return t.lZ() < 0 ? "" : t.md(); default: return t.lY(); }
        }
        best.u t = (best.u) row;
        switch (column) { case 0: return String.format("%tY%<tm%<td", t.a()); case 1: return t.ct() < 0 ? "" : t.dR(); case 2: return t.dP() == null ? "" : t.dP().dS(); default: return t.dO() == null ? "" : t.dO().dS(); }
    }
    private static int compare(Object x, Object y) { return x instanceof Integer ? ((Integer) x).compareTo((Integer) y) : java.text.Collator.getInstance(AgendaGames.BRAZIL).compare(String.valueOf(x), String.valueOf(y)); }

    private static final class Cell extends DefaultTableCellRenderer {
        private final int kind;
        Cell(int kind) { this.kind = kind; }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            Object key = key(value, kind); String text = String.valueOf(key); Icon icon = null;
            if (kind == 0) text = text.substring(6) + "/" + text.substring(4, 6) + "/" + text.substring(0, 4);
            else if (kind == 4) text = (Integer) key == 0 ? "-" : Game.shortMoney((Integer) key);
            else if (value instanceof best.ap) { best.ap t = (best.ap) value; icon = kind == 1 ? Game.flag(t.x().getPais(), 18) : Game.crest(c.a.SR.x(kind == 2 ? t.ma() : t.lZ()), 20); }
            else if (kind == 1) icon = Game.crest(c.a.SR.x(((best.u) value).ct()), 20);
            super.getTableCellRendererComponent(table, text.isEmpty() ? "-" : text, selected, false, row, column); setIcon(icon); setIconTextGap(8);
            if (kind == 3 && !(value instanceof best.ap)) setForeground(Theme.MUTED);
            return this;
        }
    }

    // ------------------------------------------------------------------ a.iX and a.dz

    /** One of your players on auction: other coaches of this computer bid first, and then it says who bought the player. */
    private static void sale(JComponent s, View v) {
        F player = Ui.field(s, "uz"); components.an auction = Ui.field(s, "Nc"); ah seller = player.fg(); JButton bid = Ui.primary(Ui.<JButton>field(s, "Nf"), "Dar lance", "gavel"), pass = Ui.quiet(Ui.<JButton>field(s, "Ng"), "Passar", null), done = Ui.field(s, "zK"); JTextField amount = Ui.field(s, "uE");
        JPanel part = Ui.panel(new BorderLayout()), field = amount("Seu lance", "Mínimo", amount, Ui.field(s, "uH"), auction.lY(), true, Long.MAX_VALUE);
        Runnable show = () -> {
            boolean open = bid.isVisible(); part.removeAll();
            if (open) { ah bidder = Ui.<List<ah>>field(s, "Nd").get(Ui.<Integer>field(s, "index")); part.add(Ui.col(16, bidder(bidder), field)); }
            else part.add(result(auction.ve(), auction.vd(), "Tente outra vez com um preço menor."));
            if (open) Ui.quiet(done, "Encerrar", null); else Ui.primary(done, "Continuar", null);
            v.enter(open ? bid : done); part.revalidate(); part.repaint();
        };
        for (JButton each : new JButton[] { bid, pass }) each.addActionListener(e -> SwingUtilities.invokeLater(show));
        show.run();
        v.card("Leilão de " + player.getNome(), 560).close(done).body(Ui.col(16, Game.player(player), Game.skills(player), facts(player), Ui.line(), Ui.pair("Preço inicial", Ui.strong(Game.money(auction.lY()))), Ui.pair("Vendedor", Ui.strong(seller.getNome())), Ui.line(), part)).footer(done, pass, bid);
    }

    /** Players of other clubs on auction, one after the other. */
    private static void auction(JComponent s, View v) {
        List<?> all = a.dz.FY; JTextField amount = Ui.field(s, "Gf"); JLabel offer = Ui.field(s, "Gc"), skip = Ui.field(s, "Ge"), next = Ui.field(s, "Gd"), leave = Ui.field(s, "Gb");
        JButton bid = Ui.primaryButton("Dar lance", "gavel", () -> Ui.click(offer)), pass = Ui.button("Não dar lance", null, () -> Ui.click(skip)), other = Ui.primaryButton("Ver próximo leilão", "arrow-right", () -> Ui.click(next)), go = Ui.button("Continuar", "arrow-right", () -> Ui.click(leave));
        // A sale changes the club of the player at once.
        ah[] sellers = new ah[all.size()]; for (int i = 0; i < sellers.length; i++) sellers[i] = player(all, i).fg();
        String[] ends = new String[all.size()]; int[] drawn = { -1 }; JPanel lot = Ui.panel(new BorderLayout()), part = Ui.panel(new BorderLayout()), day = Ui.grid(3, 16, 16);
        Runnable show = () -> {
            int n = Ui.<Integer>field(s, "index"), least = Ui.<Integer>field(s, "FW"); F player = player(all, n); boolean open = amount.isVisible(), last = n + 1 == all.size();
            if (drawn[0] != n) { drawn[0] = n; lot.removeAll(); lot.add(Ui.col(18, Game.club(sellers[n], 52, "Está leiloando"), Ui.line(), Game.player(player), Game.skills(player), facts(player), player.fP() ? Ui.icon(Ui.color(Ui.text("Machucado até " + best.a.a(player.fo())), Theme.WARNING), "bandage", 16) : null)); }
            part.removeAll();
            if (open) part.add(Ui.col(16, bidder(Ui.field(s, "FV")), Ui.stat("Lance mínimo", Ui.size(Ui.heading(Game.money(least)), Theme.NUMBER, true)), amount("Seu lance", "Mínimo", amount, Ui.field(s, "Gl"), least, true, Long.MAX_VALUE), Ui.row(10, Ui.fill(), pass, bid)));
            else {
                ah buyer = Ui.<JLabel>field(s, "yA").getText().contains(" por ") ? player.fg() : null; int price = Ui.<Integer>field(s, "FZ"); ends[n] = buyer == null ? "Sem comprador" : buyer.getNome() + " por " + Game.money(price);
                part.add(Ui.col(20, result(buyer, price, "O jogador continua no " + sellers[n].getNome() + "."), last ? null : Ui.row(10, Ui.fill(), other)));
            }
            day.removeAll(); for (int i = 0; i < ends.length; i++) day.add(lot(player(all, i), sellers[i], ends[i], i == n));
            // Brasfoot's own buttons are labels, and the ones above take their place.
            for (JLabel old : new JLabel[] { offer, skip, next, leave }) old.setVisible(false);
            if (last && !open) Ui.primary(go, "Continuar", "arrow-right"); v.enter(open ? bid : last ? go : other); for (JPanel p : new JPanel[] { lot, part, day }) { p.revalidate(); p.repaint(); }
        };
        for (JButton each : new JButton[] { bid, pass, other }) each.addActionListener(e -> SwingUtilities.invokeLater(show));
        show.run();
        JPanel now = Ui.row(16, Ui.grow(Ui.align(Ui.card(0, lot), "start"), 3), Ui.grow(Ui.align(Ui.card(0, part), "start"), 2));
        v.full("Leilão de jogadores").limit(1120).subtitle(AgendaGames.digits(AgendaGames.today())).actions(go).focus(amount).body(Ui.scrollColumn(Ui.col(16, now, ends.length < 2 ? null : Ui.pad(Ui.heading("Leilões de hoje"), 12, 0, 0, 0), ends.length < 2 ? null : day)));
    }
    private static F player(List<?> all, int n) { return ((best.N) all.get(n)).iA(); }
    /** One of the auctions of the day: how it ended, or how much it takes to bid. */
    private static JComponent lot(F player, ah seller, String end, boolean now) {
        Ui.Card card = Ui.card(12, Ui.row(10, new JLabel(Game.crest(seller, 30)), Ui.grow(Ui.col(1, Ui.strong(player.getNome()), Ui.muted(best.aq.rH[player.getPosicao()] + " do " + seller.getNome()))), now && end == null ? Ui.chip("Agora", Theme.ACCENT) : null),
            Ui.pair(end == null ? "Lance mínimo" : end.contains(" por ") ? "Vendido" : "Resultado", Ui.strong(end == null ? Game.money(Math.round(player.fk() * .5)) : end)));
        return now ? card.edge(Theme.ACCENT) : card;
    }

    // ------------------------------------------------------------------ a.cz

    /** An offer for a junior of another club. The other players are negotiated (see {@link TransferNegotiation}). */
    private static void offer(JComponent s, View v) {
        F junior = Ui.field(s, "CY"); ah own = Ui.field(s, "ul"); JTextField input = Ui.field(s, "uE"); JLabel name = Ui.size(Ui.heading(junior.getNome()), Theme.HEADING, true); name.setIcon(Game.flag(junior.getPais(), 22)); name.setIconTextGap(8);
        JButton send = Ui.primary(Ui.<JButton>field(s, "uD"), "Enviar proposta", "handshake"), cancel = Ui.quiet(Ui.<JButton>field(s, "uC"), "Cancelar", null);
        JPanel price = amount("Sua proposta", "Valor do passe", input, Ui.field(s, "uH"), junior.fk(), false, own.kb());
        Runnable ready = () -> { String typed = input.getText(); send.setEnabled(typed.matches("\\d{1,6}") && Integer.parseInt(typed) > 0 && Integer.parseInt(typed) * 1000L <= own.kb()); };
        Ui.typed(input, ready); ready.run();
        v.card("Proposta por um júnior", 500).close(cancel).body(Ui.col(16, Ui.row(14, new JLabel(Game.crest(junior.fg(), 44)), Ui.grow(Ui.col(3, name, Ui.muted(Game.about(junior) + ", " + junior.fg().getNome())))),
            Ui.grid(3, 16, 0, Ui.stat("Valor do passe", Ui.strong(Game.money(junior.fk()))), Ui.stat("Salário", Ui.strong(Game.money(junior.fj()))), Ui.stat("Seu caixa", Ui.strong(Game.money(own.kb())))), Ui.line(), price)).footer(cancel, send).enter(send).focus(input);
    }

    private static JComponent bidder(ah club) { return Game.club(club, 44, club.ka().dS() + ", " + Game.money(club.kb()) + " em caixa"); }
    private static JComponent facts(F player) {
        int[] career = player.gw();
        return Ui.grid(3, 16, 12, Ui.stat("Valor do passe", Ui.strong(Game.money(player.fk()))), Ui.stat("Salário", Ui.strong(Game.money(player.fj()))), Ui.stat("Contrato até", Ui.strong(player.fQ())),
            Ui.stat("Jogos", Ui.strong(String.valueOf(career[0]))), Ui.stat("Gols", Ui.strong(String.valueOf(career[1]))), Ui.stat("Cartões", Ui.strong(career[2] + (career[2] == 1 ? " amarelo, " : " amarelos, ") + career[3] + (career[3] == 1 ? " vermelho" : " vermelhos"))));
    }
    private static JComponent result(ah buyer, int price, String hint) {
        if (buyer == null) return Ui.row(14, new JLabel(Icons.of("circle-x", 30, Theme.MUTED)), Ui.grow(Ui.col(3, Ui.heading("Ninguém comprou"), Ui.paragraph(hint))));
        return Ui.row(12, Ui.grow(Game.club(buyer, 52, "Comprou por " + Game.money(price))), Ui.chip("Vendido", Theme.ACCENT));
    }
    /** Brasfoot's field for an amount in thousands, with what it is worth in words and shortcuts that only fill it. */
    private static JPanel amount(String name, String base, JTextField input, JLabel said, int value, boolean least, long cash) {
        JLabel words = Ui.muted(""); JPanel quick = Ui.row(6); int first = (int) Math.ceil(value / 1000.0); Ui.input(input);
        Runnable read = () -> {
            String text = said.getText(), typed = input.getText(); boolean number = typed.matches("\\d{1,6}"), low = least && number && Integer.parseInt(typed) < first, poor = text.contains("maior") || text.contains("Sem") || number && Integer.parseInt(typed) * 1000L > cash;
            words.setText(!number ? "Digite o valor em milhares" : text.contains("vagas") ? "Seu elenco está cheio" : poor ? "Mais do que há em caixa" : low ? "Abaixo do mínimo" : Game.money(Integer.parseInt(typed) * 1000L));
            Ui.color(words, number && !low && !poor && !text.contains("vagas") ? Theme.TEXT : Theme.WARNING);
        };
        said.addPropertyChangeListener("text", e -> read.run()); if (!input.getText().matches("\\d+") || Integer.parseInt(input.getText()) < first) input.setText(String.valueOf(first)); read.run();
        for (int n : new int[] { 0, 10, 25, 50 }) quick.add(Ui.preset(n == 0 ? base : "+" + n + "%", () -> input.setText(String.valueOf((int) Math.ceil(first * (1 + n / 100.0))))));
        quick.add(Ui.fill()); return Ui.col(6, Ui.labeled(name + ", em milhares", words, input), quick);
    }
}
