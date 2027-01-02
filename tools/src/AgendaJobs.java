package mods;

import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import javax.swing.table.*;

/** Teams looking for a coach: the job center (a.gE) and the invitations (a.gO). */
final class AgendaJobs {
    private AgendaJobs() {}

    static void center(JComponent s, View v) {
        JButton take = Ui.field(s, "aeM"), clubs = Ui.field(s, "Ib"), countries = Ui.field(s, "uZ"); best.al coach = Ui.field(s, "Es"); JTable table = Ui.field(s, "vn"); JPanel detail = Ui.panel(new BorderLayout());
        JPanel tools = tools(s); Runnable show = () -> {
            best.ah team = Ui.field(s, "Em"); boolean national = nationals(s); detail.removeAll(); take.setEnabled(team != null); take.setText(national ? "Assumir seleção" : "Assumir time"); tools.setVisible(team != null);
            detail.add(team == null ? Ui.card(0, Ui.grow(Ui.empty("briefcase", national ? "Nenhuma seleção procura técnico" : "Nenhum time procura técnico", "Volte depois de algumas rodadas: as vagas mudam durante a temporada."))) : about(team, national, coach, tools, null)); detail.revalidate(); detail.repaint();
        };
        Ui.primary(take, null, "briefcase"); ask(take, () -> confirm(Ui.field(s, "Em"), nationals(s), coach));
        // Brasfoot changes the model and the texts when the list changes.
        clubs.setVisible(false); countries.setVisible(false); for (String old : new String[] { "ug", "zP", "zh" }) Ui.<JLabel>field(s, old).setVisible(false);
        list(table); follow(table, show);
        Ui.Tabs kinds = Ui.choices(0, n -> { Ui.click(n == 0 ? clubs : countries); Tables.layout(table).apply(); show.run(); }, "Times", "Seleções"); JLabel hint = Ui.field(s, "uu"); hint.setText("Times e seleções que procuram técnico");
        v.page("Empregos").subtitle(Ui.muted(hint)).close(Ui.<JButton>field(s, "Kj")).actions(take).body(Ui.row(16, Ui.width(Ui.align(Ui.sheet(Ui.row(8, kinds, Ui.fill()), Ui.orEmpty(table, Ui.table(Ui.<JScrollPane>field(s, "zf"), table), Ui.empty("briefcase", "Nenhuma vaga aberta", ""))), "fill"), 440), Ui.grow(Ui.align(detail, "fill"))));
        show.run();
    }
    private static boolean nationals(JComponent s) { return Ui.<Integer>field(s, "w") == 1; }

    static void invitations(JComponent s, View v) {
        JButton take = Ui.field(s, "Ki"), refuse = Ui.field(s, "Kj"); best.al coach = Ui.field(s, "Es"); boolean national = nationals(s); JTable table = Ui.field(s, "vn"), squad = Ui.field(s, "zj"); JPanel detail = Ui.panel(new BorderLayout()); JPanel tools = tools(s);
        JLabel squadName = Ui.heading(Ui.<JLabel>field(s, "uh")), invited = Ui.heading(Ui.<JLabel>field(s, "ur")), name = Ui.muted(Ui.<JLabel>field(s, "Fs")); squadName.setText(national ? "Última convocação" : "Elenco atual"); invited.setText("Convites recebidos"); Ui.icon(name, "user", 16);
        Ui.<JLabel>field(s, "uu").setVisible(false); Ui.<JLabel>field(s, "ug").setVisible(false);
        columns(squad);
        JComponent players = Ui.sheet(squadName, Ui.orEmpty(squad, Ui.table(Ui.<JScrollPane>field(s, "ut"), squad), Ui.empty("users", "Sem convocação", "Esta seleção ainda não chamou jogadores.")));
        Runnable show = () -> { best.ah team = Ui.field(s, "Em"); detail.removeAll(); take.setEnabled(team != null); if (team != null) detail.add(about(team, national, coach, tools, players)); detail.revalidate(); detail.repaint(); };
        ask(take, () -> confirm(Ui.field(s, "Em"), national, coach));
        ask(refuse, () -> Shell.ask("Rejeitar todos os convites?", "Eles não ficam guardados. Você continua onde está.", "circle-question-mark", Theme.WARNING, "Rejeitar todos", "Voltar") == 0);
        list(table); follow(table, show);
        v.full(national ? "Convites para dirigir uma seleção" : "Convites para técnico").subtitle(name).close(refuse).actions(Ui.secondary(refuse, "Rejeitar todos", "x"), Ui.primary(take, national ? "Assumir seleção" : "Assumir time", "briefcase"))
            .body(Ui.row(16, Ui.width(Ui.align(Ui.sheet(invited, Ui.table(Ui.<JScrollPane>field(s, "wi"), table)), "fill"), 400), Ui.grow(Ui.align(detail, "fill"))));
        show.run();
    }

    // ------------------------------------------------------------------ pieces

    private static void list(JTable table) {
        DefaultTableCellRenderer force = new DefaultTableCellRenderer() { @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) { int n = value instanceof best.ah ? AgendaGames.force((best.ah) value) : 0; return super.getTableCellRendererComponent(t, n == 0 ? "-" : n, selected, false, row, column); } };
        Tables.rows(table, 40); Tables.layout(table).hide(0).grow(1, "Time", 170, null).fixed(2, "Origem", 120, "País e divisão, ou continente").left().fixed(3, "Força", 64, "Média dos 11 jogadores mais fortes").with(force).apply();
    }
    private static void columns(JTable squad) {
        boolean skills = c.a.SR.isHabilidadeIndividual(); Tables.layout(squad).fixed("P", "Pos.", 48, "Posição").fixed(skills ? 0 : 1, "", 40, null).fixed(2, "País", 80, null).left().above(760).grow("Nome", "Nome", 170, null).fixed("L", "Lado", 48, "Lado preferido: direito ou esquerdo").fixed("F", "Força", 60, null)
            .fixed("Gol", "Gol", 44, "Habilidade no gol").fixed("Des", "Des", 44, "Desarme").fixed("Arm", "Arm", 44, "Armação").fixed("Fin", "Fin", 44, "Finalização").fixed("Vel", "Vel", 44, "Velocidade").fixed("Tec", "Tec", 44, "Técnica").fixed("Pas", "Pas", 44, "Passe")
            .fixed("Salário", "Salário", 84, null).above(700).fixed("Valor", "Valor", 84, "Valor do passe").fixed("Car.", "Estilo", 80, "Características do jogador").above(820).fixed("GC", "Gols", 56, "Gols na carreira").fixed("A", "Assist.", 60, "Assistências").above(900).fixed("Idade", "Idade", 56, null)
            .fixed("V", "À venda", 68, null).above(1000).fixed("E", "Empréstimo", 88, "Disponível para empréstimo").above(1000).apply();
    }
    /** Brasfoot's own listener, added before, has already chosen the team. Listeners run from the last one to the first. */
    private static void follow(JTable table, Runnable show) { table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) SwingUtilities.invokeLater(show); }); }
    /** Brasfoot acts at once; here the native button only does it after a question. */
    private static void ask(JButton button, BooleanSupplier question) {
        ActionListener[] own = button.getActionListeners(); for (ActionListener l : own) button.removeActionListener(l);
        button.addActionListener(e -> { if (question.getAsBoolean()) for (ActionListener l : own) l.actionPerformed(e); });
    }
    private static boolean confirm(best.ah team, boolean national, best.al coach) {
        return Shell.ask("Assumir " + team.getNome() + "?", farewell(team, national, coach), "briefcase", Theme.ACCENT, "Assumir", "Voltar") == 0;
    }
    /** What happens to the team the coach has now. */
    private static String farewell(best.ah team, boolean national, best.al coach) {
        best.ah now = national ? coach.jo() : coach.fg();
        return now == null ? "Você passa a ser o técnico agora mesmo." : "Você deixa " + now.getNome() + " agora mesmo e outro técnico assume o lugar. Não dá para desfazer.";
    }
    private static JPanel tools(JComponent s) {
        return Ui.row(8, Ui.secondary(Ui.<JButton>field(s, "HR"), "Calendário", "calendar-days"), Ui.secondary(Ui.<JButton>field(s, "HY"), "Retrospecto", "chart-column"), Ui.secondary(Ui.<JButton>field(s, "aeN"), "Tabelas", "list-ordered"));
    }
    private static JComponent about(best.ah team, boolean national, best.al coach, JComponent tools, JComponent squad) {
        int force = AgendaGames.force(team); List<best.I> games = AgendaGames.of(team); String where = national ? best.aq.aeH[team.gg()] : best.AhPatch.displayInviteDivision(team) + "ª divisão, " + best.ac.bl(team.getPais());
        JPanel facts = Ui.grid(3, 20, 16, fact("Força", force == 0 ? "-" : String.valueOf(force)), fact("Nível", AgendaGames.level(team)), fact("Jogadores", String.valueOf(team.kw())), national ? null : fact("Caixa", Game.money(team.kb())), national || team.ev() == null ? null : fact("Estádio", team.ev().dS()), fact("Técnico atual", team.ka() == null ? "Sem técnico" : team.ka().dS()));
        JPanel top = Ui.card(16, Ui.row(16, Ui.grow(Game.club(team, 64, where)), Ui.align(tools, "start")), Ui.line(), facts, Ui.row(10, Ui.align(new JLabel(Icons.of("info", 17, Theme.INFO)), "start"), Ui.grow(Ui.paragraph(farewell(team, national, coach)))));
        if (squad != null) return Ui.col(16, top, Ui.grow(squad));
        JPanel before = Ui.col(0), after = Ui.col(0); int from = 0; while (from < games.size() && games.get(from).e()) from++;
        for (int i = from - 1; i >= Math.max(0, from - 10); i--) before.add(match(games.get(i), team)); for (int i = from; i < Math.min(games.size(), from + 10); i++) after.add(match(games.get(i), team));
        return Ui.col(16, top, Ui.grow(Ui.row(16, half(matches("Últimos jogos", before)), half(matches("Próximos jogos", after)))));
    }
    private static JComponent half(JComponent part) { return Ui.grow(Ui.width(Ui.align(part, "fill"), 0)); }
    private static JComponent fact(String name, String value) { return Ui.stat(name, Ui.size(Ui.heading(value), Theme.HEADING, true)); }
    private static JComponent match(best.I game, best.ah team) { JButton line = AgendaGames.line(game, team, null, () -> {}); line.setFocusable(false); line.setRolloverEnabled(false); line.setCursor(null); return line; }
    private static JComponent matches(String name, JPanel lines) { if (lines.getComponentCount() == 0) lines.add(Ui.pad(Ui.muted("Nenhum"), 0, 10, 8, 10)); return Ui.sheet(Ui.heading(name), Ui.scrollColumn(Ui.pad(lines, 0, 8, 8, 8))); }
}
