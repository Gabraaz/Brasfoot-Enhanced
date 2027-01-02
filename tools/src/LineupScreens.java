package mods;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;

/** The lineup, saved tactics, substitutions and who takes the penalties. */
final class LineupScreens {
    private static final int SIDE = 360;
    private LineupScreens() {}
    static void register() {
        Screens.add("a.bz", LineupScreens::lineup);
        Screens.add("a.il", LineupScreens::saved);
        Screens.add("a.cD", LineupScreens::substitutions);
        Screens.add("a.C", LineupScreens::order);
        Screens.add("a.gh", LineupScreens::taker);
    }

    private static void lineup(JComponent s, View v) {
        LineupBoard board = new LineupBoard(s, false); best.ah club = board.club(); boolean home = board.game().hc() == club;
        JLabel summary = summary(); board.onChange(() -> summary.setText(board.summary()));
        JLabel rival = Ui.size(Ui.heading(Ui.<JLabel>field(s, "Bk")), Theme.HEADING, true), shirt = Ui.field(s, "Bj"), grass = Ui.strong(Ui.<JLabel>field(s, "Bm"));
        rival.setIcon(null); shirt.setToolTipText("Uniforme do adversário");
        JPanel against = Ui.row(12, new JLabel(Game.crest(home ? board.game().hd() : board.game().hc(), 40)), Ui.grow(Ui.col(1, Ui.muted(home ? "Adversário, visitante" : "Adversário, mandante"), rival)), shirt);
        JPanel kits = Ui.row(6); AbstractButton[] choices = { Ui.field(s, "Bc"), Ui.field(s, "Ba"), Ui.field(s, "Bb") };
        for (int i = 0; i < choices.length; i++) { AbstractButton kit = choices[i]; kit.setText(null); kit.setBorderPainted(true); kit.setMargin(null); kit.setToolTipText("Jogar com o uniforme " + (i + 1)); kit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); kit.setHorizontalAlignment(SwingConstants.CENTER); kits.add(Ui.width(Ui.height(kit, 46), 46)); }
        board.onChange(() -> { for (int i = 0; i < choices.length; i++) choices[i].setBorder(new LineBorder(club.kW() == i ? Theme.ACCENT : Theme.LINE, 2, true)); });
        JCheckBox keep = Ui.option(Ui.<JCheckBox>field(s, "Be"), "Escalação padrão"); keep.setToolTipText("Começar sempre com a última escalação usada");
        JComboBox<?> automatic = Ui.input(Ui.<JComboBox<?>>field(s, "Bf")); automatic.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean chosen, boolean focused) { return super.getListCellRendererComponent(list, "Selecione opção".equals(value) ? "Formação" : "Resetar tudo".equals(value) ? "Limpar campo" : value, index, chosen, focused); }
        });
        JPanel side = Ui.col(16, Ui.card(12, against, Ui.row(12, Ui.grow(Ui.stat("Gramado", grass)), Ui.muted("Uniforme"), kits)),
            Ui.card("Tática", keep, Ui.grid(2, 12, 10, Ui.labeled("Time automático", automatic), Ui.labeled("Estilo de jogo", Ui.input(Ui.<JComboBox<?>>field(s, "Bg"))), Ui.labeled("Marcação", Ui.input(Ui.<JComboBox<?>>field(s, "Bh"))), Ui.labeled("Ataques", Ui.input(Ui.<JComboBox<?>>field(s, "Bi"))))),
            Ui.card("Funções", null, board.jobs()));
        JCheckBox juniors = Ui.option(Ui.<JCheckBox>field(s, "Bd"), "Ver juniores"); JPanel list = Ui.col(0, Ui.grow(Ui.table(board.squad)), Ui.line(), Ui.pad(Ui.paragraph("Arraste ou clique em dois jogadores para trocar. Dois cliques levam para uma vaga livre."), 8, 14, 9, 14));
        v.full("Escalação").subtitle(summary).close(Ui.<JButton>field(s, "Bo")).actions(Ui.secondary(Ui.<JButton>field(s, "vb"), "Táticas salvas", "clipboard-list"), Ui.primary(Ui.<JButton>field(s, "Bn"), "Jogar", "play")).enter(Ui.<JButton>field(s, "Bn"))
            .body(Ui.row(16, fill(board.pitch), fill(juniors.isVisible() ? Ui.sheet(Ui.row(10, Ui.heading("Elenco"), Ui.fill(), juniors), list) : Ui.sheet(list)), Ui.align(Ui.width(Ui.scrollColumn(side), SIDE), "fill")));
        board.refresh();
    }
    /** With some zooms of Windows its letters take more room than they ask for: the margin keeps the last ones in sight. */
    private static JLabel summary() { return Ui.muted(""); }
    /** One of the two halves of the page: as wide as the other, whatever is in it, and as tall as the page. */
    private static <T extends JComponent> T fill(T c) { return Ui.align(Ui.grow(Ui.width(c, 0)), "fill"); }

    private static void saved(JComponent s, View v) {
        JComboBox<Object> stored = Ui.field(s, "Bf"); JButton load = Ui.primary(Ui.<JButton>field(s, "vb"), "Carregar", "folder-open"), delete = Ui.danger(Ui.<JButton>field(s, "vc"), "Apagar", "trash-2"), save = Ui.secondary(Ui.<JButton>field(s, "GP"), "Salvar", "save");
        JTextField name = Ui.placeholder(Ui.input(Ui.<JTextField>field(s, "Ej")), "Nome da tática"); JDialog dialog = Ui.field(s, "ub");
        JList<Object> list = new JList<>(stored.getModel()); list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); list.setFixedCellHeight(34); list.setBackground(Theme.FIELD); list.setFont(Theme.font(Theme.CONTROL, false)); list.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        CardLayout cards = new CardLayout(); JPanel place = Ui.height(Ui.panel(cards), 212); place.add(Ui.scroll(list), "list"); place.add(Ui.empty("clipboard-list", "Nenhuma tática salva", "Dê um nome ao time que está em campo e salve."), "empty");
        Runnable update = () -> { boolean some = stored.getItemCount() > 0; cards.show(place, some ? "list" : "empty"); load.setEnabled(some); delete.setEnabled(some); save.setEnabled(!name.getText().trim().isEmpty()); if (some) list.setSelectedIndex(stored.getSelectedIndex()); };
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && list.getSelectedIndex() >= 0 && list.getSelectedIndex() != stored.getSelectedIndex()) stored.setSelectedIndex(list.getSelectedIndex()); });
        list.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && list.getSelectedIndex() >= 0) load.doClick(0); } });
        Ui.typed(name, update);
        // Brasfoot deletes at once; this one cannot be undone.
        ActionListener own = delete.getActionListeners()[0]; delete.removeActionListener(own);
        delete.addActionListener(e -> { if (Shell.ask("Apagar tática", "Apagar " + stored.getSelectedItem() + "? Não dá para desfazer.", "trash-2", Theme.DANGER, "Apagar", "Cancelar") == 0) { own.actionPerformed(e); update.run(); } });
        save.addActionListener(e -> SwingUtilities.invokeLater(() -> { stored.setSelectedIndex(stored.getItemCount() - 1); name.setText(""); }));
        name.addActionListener(e -> save.doClick(0));
        v.card("Táticas salvas", 480).close(() -> Shell.dispose(dialog))
            .body(Ui.col(12, place, Ui.row(10, Ui.fill(), delete, load), 2, Ui.line(), 2, Ui.labeled("Salvar o time que está em campo", Ui.row(10, Ui.grow(name), save))));
        update.run();
    }

    private static void substitutions(JComponent s, View v) {
        LineupBoard board = new LineupBoard(s, true); best.I game = board.game(); boolean during = !Ui.<Boolean>field(s, "Dg"), plays = game.hc().jZ() || game.hd().jZ(), numbers = Ui.<components.v>field(s, "Db").ei();
        JLabel summary = summary(), manager = Ui.strong(""), hint = Ui.muted(""), first = Ui.muted(Ui.<JLabel>field(s, "Dl"));
        JPanel home = club(s, "zO", "DB", "Dw", game.hc()), away = club(s, "zP", "DC", "Dx", game.hd());
        JTable events = Ui.field(s, "DG"); Tables.layout(events).fixed(0, "", 40, null).fixed(2, "", 40, null).apply();
        board.onChange(() -> {
            boolean left = board.club() == game.hc(); summary.setText(board.club().getNome() + ", " + board.summary()); manager.setText(board.club().ka() == null ? "-" : board.club().ka().dS()); hint.setText(board.editable() ? "Arraste ou clique em quem sai e em quem entra." : "Você só observa este time."); Ui.<JLabel>field(s, left ? "DB" : "DC").setText(board.formation());
            for (JPanel side : new JPanel[] { home, away }) ((Ui.Card) side).color((side == home) == left ? Theme.SELECTED : Theme.RAISED);
            for (String name : new String[] { "zO", "zP" }) Ui.<JLabel>field(s, name).setBorder(null);
            first.setVisible(!first.getText().isEmpty()); events.revalidate(); events.repaint();
        });
        JLabel minute = Ui.strong(Ui.<JLabel>field(s, "Dv")), half = Ui.muted(Ui.<JLabel>field(s, "DE")); minute.setText(during ? minute.getText() : "Intervalo"); if (during) half.setText(half.getText() + " tempo");
        JLabel stadium = detail(s, "Cg", "stadium", "Estádio"), crowd = detail(s, "Dy", "users", null), income = detail(s, "Dz", "banknote", "Renda");
        JPanel score = Ui.card(8, Ui.row(8, Ui.icon(minute, "clock", 16), half, Ui.fill(), first), home, away, 2, stadium, Ui.row(18, crowd, income));
        CardLayout cards = new CardLayout(); JPanel pages = Ui.panel(cards); Ui.Tabs tabs = Ui.tabs();
        page(tabs, cards, pages, "Lances", Ui.orEmpty(events, Ui.table(Ui.<JScrollPane>field(s, "ut"), events), Ui.empty("whistle", "Nada aconteceu ainda", "Gols, cartões e trocas aparecem aqui.")));
        if (numbers) page(tabs, cards, pages, "Números", numbers(game));
        page(tabs, cards, pages, "Funções", Ui.pad(Ui.col(0, board.jobs()), 16, 18, 16, 18));
        JPanel side = Ui.col(16, score, Ui.grow(Ui.sheet(tabs, pages)));
        JPanel tactics = Ui.card(0, Ui.grid(2, 12, 10, tactic(s, "Estilo de jogo", "Do", "Dt"), tactic(s, "Marcação", "Dp", "Du"), tactic(s, "Ataques", "Dn", "Dr"), Ui.col(6, Ui.muted("Técnico"), Ui.height(manager, 36))));
        JLabel left = Ui.color(Ui.strong(Ui.<JLabel>field(s, "DA")), Theme.WARNING);
        v.full(plays ? "Substituições" : "Escalações").subtitle(summary).close(Ui.<JButton>field(s, "Dm")).actions(Ui.primary(Ui.<JButton>field(s, "Dm"), "Voltar ao jogo", "play"))
            .body(Ui.row(16, fill(board.pitch), fill(Ui.col(16, Ui.grow(Ui.sheet(Ui.col(2, Ui.row(10, Ui.heading("Banco"), Ui.fill(), left), hint), Ui.table(board.squad))), tactics)), Ui.align(Ui.width(side, SIDE), "fill")));
        board.refresh();
    }
    /** A club with its score. Brasfoot shows its lineup when the name or the score is clicked. */
    private static JPanel club(JComponent s, String name, String formation, String goals, best.ah club) {
        JLabel title = Ui.strong(Ui.<JLabel>field(s, name)), score = Ui.size(Ui.heading(Ui.<JLabel>field(s, goals)), Theme.SECTION, true); title.setText(club.getNome()); title.setIcon(Game.crest(club, 26));
        for (JLabel l : new JLabel[] { title, score }) { l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); l.setToolTipText("Ver a escalação de " + club.getNome()); }
        Ui.Card card = new Ui.Card(new Flex(false, 10)); card.add(Ui.grow(title)); card.add(Ui.muted(Ui.<JLabel>field(s, formation))); card.add(score); return Ui.pad(card, 7, 12, 7, 14);
    }
    private static JLabel detail(JComponent s, String field, String icon, String hint) { JLabel l = Ui.icon(Ui.muted(Ui.<JLabel>field(s, field)), icon, 15); if (hint != null) l.setToolTipText(hint); return l; }
    private static JPanel tactic(JComponent s, String name, String choice, String fixed) { return Ui.col(6, Ui.muted(name), Ui.input(Ui.<JComboBox<?>>field(s, choice)), Ui.height(Ui.strong(Ui.<JLabel>field(s, fixed)), 36)); }
    private static void page(Ui.Tabs tabs, CardLayout cards, JPanel pages, String name, JComponent body) { pages.add(body, name); tabs.add(name, null, pages.getComponentCount() == 1, () -> cards.show(pages, name)); }
    private static JComponent numbers(best.I game) {
        String[][] rows = { { "Posse de bola", "fW" }, { "Finalizações", "fY" }, { "No gol", "fZ" }, { "Para fora", "ga" }, { "Desarmes", "gb" }, { "Passes errados", "gc" } };
        JPanel all = Ui.pad(Ui.col(12), 14, 18, 16, 18); for (String[] row : rows) { int[] both = Ui.field(game, row[1]); all.add(Game.versus(row[0], both[0], both[1], row[1].equals("fW") ? "%" : "", null)); }
        return Ui.scrollColumn(all);
    }

    private static void order(JComponent s, View v) {
        JTable players = Ui.field(s, "vr"); takers(players, true); JButton play = Ui.primary(Ui.<JButton>field(s, "vq"), "Começar a disputa", "play"); JLabel club = Ui.strong(Ui.<JLabel>field(s, "ug"));
        v.card("Ordem dos batedores", 560).subtitle(club).footer(Ui.secondary(Ui.<JButton>field(s, "vb"), "Subir", "arrow-up"), Ui.secondary(Ui.<JButton>field(s, "vc"), "Descer", "arrow-down"), play).enter(play)
            .body(Ui.height(Ui.table(Ui.<JScrollPane>field(s, "ut"), players), 11 * Tables.ROW + 46));
    }

    private static void taker(JComponent s, View v) {
        JTable players = Ui.field(s, "zS"); takers(players, false); JButton shoot = Ui.primary(Ui.<JButton>field(s, "vq"), "Bater", "goal"); best.A penalty = Ui.field(s, "JO");
        JLabel club = Ui.strong(Ui.<JLabel>field(s, "vf")); club.setText(penalty.cu().getNome());
        // Starts on whoever Brasfoot had already chosen, so that leaving it as it is changes nothing.
        int chosen = Ui.<java.util.List<?>>field(s, "vp").indexOf(penalty.eo()); if (chosen >= 0) players.setRowSelectionInterval(chosen, chosen);
        v.card("Pênalti: quem vai bater?", 560).subtitle(club).footer(shoot).enter(shoot).body(Ui.height(Ui.table(Ui.<JScrollPane>field(s, "ut"), players), 11 * Tables.ROW + 46));
    }
    private static void takers(JTable players, boolean numbered) {
        boolean skills = c.a.SR.isHabilidadeIndividual();
        Tables.layout(players).fixed(0, "Pos", 52, "Posição").grow(1, "Nome", 180, null).with(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean chosen, boolean focused, int row, int column) { String name = ((best.F) value).getNome(); return super.getTableCellRendererComponent(table, numbered ? row + 1 + ".  " + name : name, chosen, focused, row, column); }
        }).fixed(2, skills ? "Finalização" : "Força", skills ? 92 : 64, null).fixed(3, "Energia", 110, null).fixed(4, "Estilo", 90, "Características").apply();
    }
}
