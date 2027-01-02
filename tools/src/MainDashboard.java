package mods;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.table.TableRowSorter;

/** The main screen of a career: the club and its next match, the squad, and the player selected in it. */
public final class MainDashboard {
    private static final String FILTER = "mods.position";
    private static final int SIDE = 336;
    private MainDashboard() {}
    static void register() {}

    /** Hooked at the end of the constructor of a.eg: Brasfoot builds a new main screen after every match or event. */
    public static void install(Object target) {
        JPanel screen = (JPanel) target;
        try { compose(screen); } catch (Throwable error) { Screens.report("a.eg", error); }
        SwingUtilities.invokeLater(SponsorScreens::settle);
    }
    /** Hooked at the end of a.eg.qA(), which fills the squad again. */
    public static void refreshRoster(Object target) { filter(Ui.field(target, "Iy")); }

    private static void compose(JPanel screen) {
        JTable roster = Ui.field(screen, "Iy");
        JComponent club = Ui.col(16, club(screen), match(screen)), player = player(screen), squad = squad(screen, roster);
        JPanel left = Ui.col(16, club);
        JScrollPane side = Ui.width(Ui.scrollColumn(Ui.pad(left, 0, 0, 0, 0)), SIDE);
        JPanel body = new JPanel(new Flex(false, 16)) {
            /** With little room the player goes below the club, so that the squad keeps its columns. */
            @Override public void doLayout() {
                boolean wide = getWidth() >= 1500;
                if (wide != (player.getParent() == this)) { if (wide) { Ui.width(player, SIDE); add(Ui.align(player, "start")); } else left.add(player); }
                super.doLayout();
            }
        };
        body.setOpaque(false); body.add(Ui.align(side, "fill")); body.add(Ui.grow(Ui.align(squad, "fill"))); left.add(player);
        JLabel notice = Ui.field(screen, "Eh");
        screen.removeAll(); screen.setLayout(new BorderLayout()); screen.setOpaque(true); screen.setBackground(Theme.BG);
        screen.add(Nav.install(screen), BorderLayout.NORTH); screen.add(Ui.pad(Ui.col(12, Ui.grow(body), notice.isVisible() ? Ui.muted(notice) : null), 20, 24, 20, 24));
    }

    private static JComponent club(JPanel screen) {
        JLabel crest = Ui.field(screen, "Fq"), money = Ui.field(screen, "Iw"), messages = Ui.field(screen, "ze");
        crest.setPreferredSize(new Dimension(60, 60)); crest.setText(""); crest.setHorizontalAlignment(SwingConstants.CENTER); crest.setIcon(Ui.fit(crest.getIcon(), 60));
        JPanel names = Ui.col(2, Ui.size(Ui.heading(Ui.<JLabel>field(screen, "ug")), Theme.SECTION, true), Ui.muted(Ui.<JLabel>field(screen, "a_")));
        JLabel board = Ui.field(screen, "ur"); JProgressBar boardBar = Ui.field(screen, "Hf"), fansBar = Ui.field(screen, "Ig");
        JPanel trust = Ui.col(6, Ui.muted("Confiança da diretoria"), Ui.meter(boardBar), 4, Ui.muted("Confiança da torcida"), Ui.meter(fansBar)); trust.setVisible(board.isVisible());
        JPanel links = Ui.grid(2, 8, 8, link(screen, "Ie", "Troféus", "trophy"), link(screen, "HY", "Retrospecto", "chart-column"), link(screen, "Ic", "Emprestados", "repeat"), link(screen, "HT", "Cores do time", "palette"));
        return Ui.card(14, Ui.row(14, crest, Ui.grow(names)), money.isVisible() ? Ui.col(0, native_(money, "wallet", "Abrir finanças"), native_(messages, "mail", "Abrir mensagens")) : null, trust, links);
    }
    /** A label that Brasfoot already made clickable, as a full line with its icon. */
    private static JComponent native_(JLabel label, String icon, String hint) {
        Ui.icon(Ui.strong(label), icon, 18); label.setIconTextGap(10); label.setToolTipText(hint); label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (icon.equals("mail")) { Runnable words = () -> { String n = label.getText(); if (n != null && n.matches("\\d+")) label.setText(n.equals("0") ? "Nenhuma mensagem nova" : n.equals("1") ? "1 mensagem não lida" : n + " mensagens não lidas"); }; words.run(); label.addPropertyChangeListener("text", e -> words.run()); }
        label.addMouseListener(new MouseAdapter() { @Override public void mouseEntered(MouseEvent e) { label.setForeground(Theme.ACCENT); } @Override public void mouseExited(MouseEvent e) { label.setForeground(Theme.TEXT); } });
        return Ui.height(label, 32);
    }
    private static JButton link(JPanel screen, String field, String text, String icon) { JButton b = Ui.quiet(Ui.<JButton>field(screen, field), text, icon); b.setFont(Theme.font(Theme.BODY, true)); b.setHorizontalAlignment(SwingConstants.LEADING); b.setMargin(new Insets(4, 8, 4, 6)); b.setToolTipText(null); return b; }

    private static JComponent match(JPanel screen) {
        JLabel title = Ui.field(screen, "vz"), crest = Ui.field(screen, "yt"), rival = Ui.field(screen, "vw"), round = Ui.field(screen, "Bj"), cup = Ui.field(screen, "uh"), compare = Ui.field(screen, "zb"); JButton lineup = Ui.field(screen, "HU");
        crest.setPreferredSize(new Dimension(60, 60)); crest.setText(""); crest.setHorizontalAlignment(SwingConstants.CENTER); crest.setIcon(Ui.fit(crest.getIcon(), 60)); crest.setToolTipText("Abrir o time");
        Ui.size(Ui.heading(rival), Theme.HEADING, true).setToolTipText("Abrir o time");
        JButton history = Ui.iconButton(new JButton(), "history", "Histórico de confrontos"); history.addActionListener(e -> Ui.click(compare));
        // "Paulista - 3º lugar" and, below it, "Paulista - 9ª rodada" become "Paulista" and "9ª rodada, você em 3º".
        Runnable phase = () -> {
            String name = String.valueOf(cup.getText()), stage = String.valueOf(round.getText()), place = name.matches(".* - \\d+º lugar") ? name.substring(name.lastIndexOf(" - ") + 3, name.length() - 6) : null;
            if (place != null) name = name.substring(0, name.lastIndexOf(" - "));
            if (stage.startsWith(name + " - ") && !name.isEmpty()) stage = stage.substring(name.length() + 3);
            if (place != null) { cup.setText(name); stage += ", você em " + place; }
            if (!stage.equals(round.getText())) round.setText(stage);
        };
        phase.run(); round.addPropertyChangeListener("text", e -> phase.run()); cup.addPropertyChangeListener("text", e -> phase.run());
        // "Próximo Jogo - Casa - clássico"
        String[] parts = title.getText().split(" ?[-(] ?"); JPanel marks = Ui.row(6, Ui.grow(Ui.heading("Próximo jogo")));
        for (int i = 1; i < parts.length; i++) { String s = parts[i].replace(")", "").trim(); if (!s.isEmpty()) marks.add(Ui.chip(Character.toUpperCase(s.charAt(0)) + s.substring(1), s.startsWith("cl") ? Theme.WARNING : Theme.MUTED)); }
        JButton play = Ui.height(Ui.primary(lineup, "Escalar time", "clipboard-list"), 44); play.setToolTipText("Enter");
        return Ui.card(14, marks, Ui.row(14, crest, Ui.grow(Ui.col(2, rival, Ui.muted(cup), Ui.muted(round))), compare.isVisible() ? history : null), play);
    }

    private static JComponent squad(JPanel screen, JTable roster) {
        Tables.layout(roster).fixed(0, "Nº", 52, "Número da camisa").badge().fixed("P", "Pos.", 48, "Posição").badge().fixed(2, "", 40, null).grow("Nome", "Nome", 200, null).fixed("L", "Lado", 48, "Lado preferido: direito ou esquerdo").above(780)
            .fixed("F", "Força", 60, null).grow("Energia", "Energia", 110, null).fixed("Salário", "Salário", 84, null).above(940).fixed("Passe", "Valor", 84, "Valor do passe").fixed("Valor", "Valor", 84, "Valor do passe")
            .fixed("G", "Gols", 52, "Gols na temporada").fixed("Car.", "Estilo", 80, "Características do jogador").above(1050).fixed("Idade", "Idade", 56, null).fixed("GC", "Carreira", 64, "Gols na carreira").above(1120).fixed("A", "Assist.", 62, "Assistências na temporada").above(860).fixed("NM", "Nota", 56, "Nota média")
            .fixed("Gol", "Gol", 44, "Habilidade no gol").fixed("Des", "Des", 44, "Desarme").fixed("Arm", "Arm", 44, "Armação").fixed("Fin", "Fin", 44, "Finalização").fixed("Vel", "Vel", 44, "Velocidade").fixed("Tec", "Tec", 44, "Técnica").fixed("Pas", "Pas", 44, "Passe").apply();
        JLabel count = Ui.field(screen, "Ef"); Ui.muted(count); Ui.icon(count, "users", 16); count.setToolTipText("Jogadores no elenco");
        Ui.Tabs positions = Ui.choices(0, n -> { roster.putClientProperty(FILTER, n - 1); filter(roster); }, "Todos", "Goleiros", "Laterais", "Zagueiros", "Meias", "Atacantes");
        return Ui.sheet(Ui.row(14, Ui.heading("Elenco"), count, Ui.fill(), positions), Ui.table(Ui.<JScrollPane>field(screen, "Ix"), roster));
    }
    @SuppressWarnings("unchecked") private static void filter(JTable roster) {
        Object wanted = roster.getClientProperty(FILTER);
        if (!(wanted instanceof Integer) || !(roster.getRowSorter() instanceof TableRowSorter)) return;
        int position = (Integer) wanted;
        ((TableRowSorter<javax.swing.table.TableModel>) roster.getRowSorter()).setRowFilter(position < 0 ? null : new RowFilter<Object, Object>() {
            @Override public boolean include(Entry<?, ?> row) { Object p = row.getValue(0); return !(p instanceof best.F) || ((best.F) p).getPosicao() == position; }
        });
        if (roster.getSelectedRow() < 0 && roster.getRowCount() > 0) roster.setRowSelectionInterval(0, 0);
    }

    private static JComponent player(JPanel screen) {
        JPanel card = Ui.field(screen, "If"); JLabel name = Ui.field(card, "uF"), force = Ui.field(card, "OM"), injury = Ui.field(card, "yA"), contract = Ui.field(card, "yB");
        Ui.size(Ui.heading(name), Theme.HEADING, true); Ui.size(Ui.heading(force), Theme.SECTION, true); Ui.color(force, Theme.ACCENT); force.setToolTipText("Força");
        // "F:54", next to the name.
        Runnable number = () -> { if (force.getText() != null && force.getText().startsWith("F:")) force.setText(force.getText().substring(2)); }; number.run(); force.addPropertyChangeListener("text", e -> number.run());
        Ui.muted(injury); Ui.color(injury, Theme.DANGER); Runnable health = () -> injury.setVisible(injury.getText() != null && !injury.getText().trim().isEmpty()); health.run(); injury.addPropertyChangeListener("text", e -> health.run());
        JPanel numbers = Ui.col(8, Ui.row(4, Ui.fill(), head("Temporada"), head("Carreira"), head("Torneio")));
        String[][] rows = { { "Jogos", "OS", "OQ", "OR" }, { "Gols", "OP", "ON", "OO" }, { "Assistências", "OJ", "OH", "OI" }, { "Nota média", "OX", "OV", "OW" } };
        for (String[] r : rows) { JPanel line = Ui.row(4, Ui.grow(Ui.muted(r[0]))); for (int i = 1; i < r.length; i++) line.add(Ui.width(Ui.right(Ui.strong(Ui.<JLabel>field(card, r[i]))), 66)); numbers.add(line); }
        JButton sell = Ui.secondary(Ui.<JButton>field(card, "GP"), "Vender", "tag"), renew = Ui.secondary(Ui.<JButton>field(card, "vc"), "Contrato", "file-pen-line"), keep = Ui.secondary(Ui.<JButton>field(card, "vb"), "Tirar da venda", "undo-2"), retire = Ui.secondary(Ui.<JButton>field(card, "OB"), "Aposentar", "hand"), stats = Ui.secondary(Ui.<JButton>field(card, "OC"), "Estatísticas", "chart-column");
        JPopupMenu menu = Ui.field(screen, "HB"); JButton more = Ui.secondary(new JButton(), "Mais", "ellipsis"); more.addActionListener(e -> menu.show(more, 0, more.getHeight() + 4));
        for (JButton b : new JButton[] { sell, renew, keep, retire, stats, more }) b.setMargin(new Insets(4, 6, 4, 6));
        return Ui.card(14, Ui.col(3, Ui.row(10, Ui.grow(name), force), Ui.muted(Ui.<JLabel>field(card, "OT")), Ui.muted(contract), injury),
            Ui.col(6, Ui.pair("Valor", Ui.strong(Ui.<JLabel>field(card, "Pb"))), Ui.pair("Salário", Ui.strong(Ui.<JLabel>field(card, "OY")))), Ui.line(), numbers, Ui.grid(2, 8, 8, renew, sell, keep, stats, retire, more));
    }
    private static JLabel head(String s) { return Ui.width(Ui.right(Ui.size(Ui.muted(s), Theme.CAPTION, false)), 66); }
}
