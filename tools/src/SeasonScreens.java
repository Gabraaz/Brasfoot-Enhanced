package mods;

import best.ah;
import best.at;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;

/** The end of the season, titles, changes of job and the registration of Brasfoot. */
final class SeasonScreens {
    private SeasonScreens() {}
    static void register() {
        Screens.add("a.cR", SeasonScreens::end); Screens.add("a.dJ", SeasonScreens::champion);
        Screens.add("a.bl", SeasonScreens::dismissals); Screens.add("a.dm", SeasonScreens::dismissed);
        Screens.add("a.aP", SeasonCallUp::compose); Screens.add("a.jH", SeasonTournament::compose); Screens.add("a.da", SeasonScreens::registration);
    }
    /** Native components whose content appears in another form. */
    static void hide(Object screen, String... fields) { for (String f : fields) Ui.<JComponent>field(screen, f).setVisible(false); }

    // ------------------------------------------------------------------ end of the season

    private static void end(JComponent s, View v) {
        int year = Game.year(c.a.SR.H()); List<ah> mine = new ArrayList<>(); JPanel teams = Ui.panel(new GridLayout(1, 0, 16, 0));
        for (Object o : c.a.SR.M()) for (ah team : new ah[] { ((best.al) o).fg(), ((best.al) o).jo() }) if (team != null) { mine.add(team); teams.add(balance(team, team == ((best.al) o).jo())); }
        JComboBox<?> country = Ui.input(Ui.<JComboBox<?>>field(s, "ue"));
        if (!mine.isEmpty()) for (int i = 0; i < c.a.SR.N().size(); i++) if (((best.Z) c.a.SR.N().get(i)).jc() == mine.get(0).getPais()) country.setSelectedIndex(i);

        JPanel parts = Ui.panel(new GridLayout(1, 0, 16, 0));
        parts.add(part(s, "DU", "ut", "Nacionais", Ui.width(country, 190), mine));
        if (c.a.SR.isJogaIntClubes()) parts.add(part(s, "DT", "wi", "Internacionais", null, mine)); else hide(s, "DT", "wi");
        if (c.a.SR.isJogaEstadual() || c.a.SR.isJogaRegionais()) parts.add(part(s, "DS", "zf", "Regionais e estaduais", null, mine)); else hide(s, "DS", "zf");
        JButton next = Ui.primary(Ui.<JButton>field(s, "DO"), "Iniciar " + (year + 1), "arrow-right"); next.setHorizontalTextPosition(SwingConstants.LEADING);
        next.setToolTipText("Antes da primeira rodada você ainda pode marcar amistosos e criar um torneio");
        v.full("Fim da temporada " + year).actions(Ui.secondary(Ui.<JButton>field(s, "DP"), "Time do ano", "medal"), next).enter(next).focus(next).body(Ui.col(16, mine.isEmpty() ? null : teams, Ui.grow(parts)));
    }

    /** The season of a team of the user: where it finished and what it won. */
    private static JComponent balance(ah team, boolean national) {
        f.B league = national ? null : team.kF(); int place = league == null ? -1 : league.yi().P(team); JPanel won = Ui.col(6); int titles = 0;
        for (at cup : cups(team)) if (cup.mo() != null && cup.mo().ce() == team) { titles++; won.add(Ui.icon(Ui.strong(cup.getNome()), "trophy", 16)); }
        JLabel name = Ui.size(Ui.heading(team.getNome()), Theme.SECTION, true);
        String note = national ? "Seleção" : league == null ? "Sem divisão nacional" : place > 0 ? place + "º lugar, " + league.is() : league.is();
        if (titles == 0) won.add(Ui.muted("Sem títulos nesta temporada"));
        return Ui.card(0, Ui.row(16, new JLabel(Game.crest(team, 56)), Ui.grow(Ui.col(3, name, Ui.size(Ui.muted(note), Theme.HEADING, false))), titles > 3 ? Ui.size(Ui.heading(titles + " títulos"), Theme.SECTION, true) : won));
    }
    @SuppressWarnings("unchecked")
    private static List<at> cups(ah team) {
        List<at> all = new ArrayList<>(); best.Z country = c.a.SR.o(team.getPais());
        if (country != null) { all.addAll((Collection<at>) country.eb()); all.add(country.jq()); }
        all.addAll(Arrays.asList(c.a.SR.bB())); all.addAll(Arrays.asList(c.a.SR.bV())); for (Object state : c.a.SR.aE()) all.addAll((Collection<at>) ((best.w) state).eb());
        all.removeIf(java.util.Objects::isNull); return all;
    }

    /** One of the three lists. Brasfoot fills its tables with a line for each fact; here every competition is one block. */
    private static JComponent part(JComponent s, String table, String holder, String title, JComponent beside, List<ah> mine) {
        JTable rows = Ui.field(s, table); JPanel list = Ui.col(0); JScrollPane scroll = Ui.scrollColumn(Ui.pad(list, 0, 0, 8, 0)); hide(s, table, holder);
        Runnable fill = () -> {
            list.removeAll(); int state = -1;
            for (int i = 0; i < rows.getRowCount(); i++) {
                components.aB row = line(rows, i);
                if (row.getEstado() >= 0 && !row.to() && row.getEstado() != state) { state = row.getEstado(); list.add(state(state)); }
                if (row.to()) list.add(result(row.sT(), fact(rows, i + 1, 1), fact(rows, i + 2, 2), fact(rows, i + 3, 3), mine));
            }
            if (list.getComponentCount() == 0) list.add(Ui.pad(Ui.muted("Nenhuma competição terminou nesta temporada."), 12, 18, 12, 18));
            list.revalidate(); list.repaint(); SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
        };
        rows.addPropertyChangeListener("model", e -> fill.run()); fill.run();
        return Ui.sheet(Ui.height(Ui.row(12, Ui.grow(Ui.heading(title)), beside), 36), scroll);
    }
    private static components.aB line(JTable rows, int i) { return (components.aB) rows.getModel().getValueAt(i, 0); }
    /** A competition that was not decided has only its name. */
    private static components.aB fact(JTable rows, int i, int kind) { components.aB row = i < rows.getRowCount() ? line(rows, i) : null; return row != null && row.et() == kind ? row : null; }
    private static JComponent state(int n) {
        JLabel name = Ui.size(Ui.heading(best.aq.rY[n]), Theme.BODY, true); java.net.URL flag = SeasonScreens.class.getResource("/aesticons/" + n + ".png"); if (flag != null) name.setIcon(Ui.fit(new ImageIcon(flag), 20));
        JPanel p = Ui.pad(Ui.row(0, name), 7, 18, 7, 18); p.setOpaque(true); p.setBackground(Theme.RAISED); return p;
    }
    private static JComponent result(String name, components.aB first, components.aB second, components.aB scorer, List<ah> mine) {
        boolean ours = first != null && mine.contains(first.cu()) || second != null && mine.contains(second.cu());
        JPanel p = Ui.col(8, Ui.row(8, Ui.grow(Ui.size(Ui.muted(name), Theme.BODY, true)), ours ? Ui.chip(mine.contains(first.cu()) ? "Seu título" : "Seu time", Theme.ACCENT) : null));
        if (first == null || first.cu() == null) p.add(Ui.text("Sem campeão nesta temporada"));
        else p.add(Ui.grid(2, 14, 0, finalist(first, "Campeão", 34), finalist(second, "Vice", 26)));
        if (scorer != null && scorer.vA() != null) {
            JLabel player = Ui.text(scorer.vA()); player.setIcon(Game.crest(scorer.cu(), 18)); player.setIconTextGap(6); if (scorer.cu() != null) player.setToolTipText(scorer.vA() + ", " + scorer.cu().getNome());
            p.add(Ui.row(8, Ui.muted("Artilheiro"), Ui.grow(player), Ui.strong(scorer.vz() + ("1".equals(scorer.vz()) ? " gol" : " gols"))));
        }
        Ui.pad(p, 12, 18, 12, 18); if (ours) { p.setOpaque(true); p.setBackground(Theme.SELECTED); }
        return Ui.col(0, p, Ui.line());
    }
    private static JComponent finalist(components.aB who, String place, int size) {
        ah team = who == null ? null : who.cu(); String coach = who == null ? "" : who.vz(); boolean first = size > 30;
        JLabel name = first ? Ui.size(Ui.heading(team.getNome()), Theme.HEADING, true) : Ui.text(team == null ? "-" : team.getNome()), note = Ui.size(Ui.muted(coach.isEmpty() ? place : coach), Theme.CAPTION, false);
        note.setIcon(Icons.of(first ? "trophy" : "medal", 15, first ? Theme.WARNING : Theme.MUTED)); note.setIconTextGap(5);
        name.setToolTipText(name.getText()); note.setToolTipText(coach.isEmpty() ? place : place + ", técnico " + coach);
        return Ui.row(10, new JLabel(Game.crest(team, size)), Ui.grow(Ui.width(Ui.col(1, name, note), 0)));
    }

    // ------------------------------------------------------------------ a title

    private static void champion(JComponent s, View v) {
        JLabel cheer = Ui.field(s, "ug"), name = Ui.field(s, "uu"), coach = Ui.field(s, "Fs"), cup = Ui.field(s, "Sx"), trophy = Ui.field(s, "Ow"), close = Ui.field(s, "uh"); hide(s, "zM", "uh");
        Icon crest = Ui.fit(name.getIcon(), 112); for (Object o : c.a.SR.M()) for (ah team : new ah[] { ((best.al) o).fg(), ((best.al) o).jo() }) if (team != null && team.getNome().equals(name.getText())) crest = Game.crest(team, 112);
        name.setIcon(null); trophy.setIcon(Ui.fit(best.aq.x(Ui.<at>field(s, "aeJ").mA()[0]), 72)); trophy.setPreferredSize(null); trophy.setMinimumSize(null); trophy.setMaximumSize(null); cheer.setHorizontalAlignment(SwingConstants.LEADING);
        for (JLabel l : new JLabel[] { name, coach, cup }) l.setHorizontalAlignment(SwingConstants.LEADING);
        JButton go = Ui.primaryButton("Continuar", "arrow-right", () -> Ui.click(close)); go.setHorizontalTextPosition(SwingConstants.LEADING);
        JPanel words = Ui.col(0, Ui.align(new JLabel(crest), "start"), 20, Ui.size(Ui.heading(name), 30, true), Ui.size(Ui.heading(cheer), 64, true), 22,
            Ui.row(16, trophy, Ui.grow(Ui.col(3, Ui.size(Ui.heading(cup), Theme.TITLE, true), Ui.size(Ui.heading("Temporada " + Game.year(c.a.SR.H())), Theme.HEADING, false), Ui.size(Ui.text(coach), Theme.HEADING, false)))), 32, Ui.align(Ui.height(Ui.width(go, 170), 44), "start"));
        JPanel left = Ui.panel(new GridBagLayout()); GridBagConstraints at = new GridBagConstraints(); at.weightx = 1; at.anchor = GridBagConstraints.WEST; at.insets = new Insets(0, 96, 0, 24); left.add(words, at);
        JPanel photo = Ui.stage("campeao", "left", new BorderLayout()); photo.add(left);
        photo.add(Ui.pad(Ui.row(0, Ui.fill(), Ui.iconButton(Ui.button("", null, () -> Ui.click(close)), "x", "Fechar (Esc)")), 14, 0, 0, 18), BorderLayout.NORTH);
        v.full().close(close).enter(go).body(photo);
    }

    // ------------------------------------------------------------------ changes of job

    private static void dismissals(JComponent s, View v) {
        JTable list = Ui.field(s, "zV"); JButton next = Ui.primary(Ui.<JButton>field(s, "zK"), "Continuar", null); int n = list.getRowCount();
        Tables.layout(list).grow("Time", "Time", 190, null).grow("Demitido", "Saiu", 180, null).grow("Novo técnico", "Entrou", 180, null).with(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) {
                best.al coach = ((components.h) value).tk(); super.getTableCellRendererComponent(t, coach == null ? "Interino" : coach.dS(), selected, false, row, column); setForeground(coach == null ? Theme.MUTED : Theme.TEXT); return this;
            }
        }).fixed("Motivo", "Motivo", 150, null).left().apply();
        list.clearSelection();
        v.card("Demissões na rodada", 780).subtitle(n == 1 ? "1 técnico perdeu o emprego" : n + " técnicos perderam o emprego").close(next).footer(next).enter(next)
            .body(Ui.height(Ui.table(Ui.<JScrollPane>field(s, "ut"), list), Math.min(12, Math.max(3, n)) * 34 + 46));
    }

    private static void dismissed(JComponent s, View v) {
        ah club = Ui.field(s, "uk"); best.al successor = Ui.field(s, "Fo"); int reason = Ui.<Integer>field(s, "Fp"); JButton next = Ui.primary(Ui.<JButton>field(s, "zK"), "Continuar", null);
        hide(s, "Fq", "yA", "yB", "a_", "ug"); String why = best.aq.sg[reason];
        JPanel photo = Ui.stage("tecnico", "none", new BorderLayout()); Ui.Card frame = new Ui.Card(new BorderLayout()); frame.add(photo);
        JPanel words = Ui.col(16, Ui.row(12, new JLabel(Game.crest(club, 48)), Ui.grow(Ui.col(2, Ui.size(Ui.heading(club.getNome()), Theme.SECTION, true), Ui.muted(Ui.<JLabel>field(s, "Fs"))))), Ui.line(),
            Ui.stat("Motivo", Ui.color(Ui.paragraph(Character.toUpperCase(why.charAt(0)) + why.substring(1)), Theme.TEXT)), Ui.stat("Quem assume", Ui.strong(successor == null ? "Um interino" : successor.dS())), Ui.fill(),
            Ui.icon(Ui.strong("E agora?"), "briefcase", 16), Ui.paragraph(Ui.<JLabel>field(s, "Fr")));
        v.card(reason == 0 ? "Você pediu demissão" : "Você foi demitido", 820).close(next).footer(next).enter(next).body(Ui.height(Ui.row(24, Ui.width(Ui.align(frame, "fill"), 380), Ui.grow(Ui.align(words, "fill"))), 300));
    }

    // ------------------------------------------------------------------ registration

    /** The words are those of the owner of Brasfoot. */
    private static void registration(JComponent s, View v) {
        JPanel gains = Ui.col(12); for (String f : new String[] { "vx", "vy", "vz", "vA", "Bj", "vw", "zb", "zc", "zd" }) { JLabel l = Ui.field(s, f); l.setText(l.getText().trim().replaceFirst("^-\\s*", "")); gains.add(Ui.row(10, Ui.align(Ui.pad(new JLabel(Icons.of("check", 17, Theme.ACCENT)), 3, 0, 0, 0), "start"), Ui.grow(Ui.color(Ui.paragraph(l), Theme.TEXT)))); }
        JTextField name = Ui.input(Ui.<JTextField>field(s, "Ej")), code = Ui.input(Ui.<JTextField>field(s, "Ek")); JButton ok = Ui.field(s, "vb"); JLabel site = Ui.field(s, "Ef");
        Ui.size(Ui.icon(Ui.strong(site), "globe", 17), Theme.HEADING, true); Ui.color(site, Theme.INFO); site.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); site.setToolTipText("Abrir o site no navegador");
        JPanel about = Ui.card(14, Ui.paragraph(Ui.<JLabel>field(s, "uh")), Ui.paragraph(Ui.<JLabel>field(s, "ur")), Ui.line(), Ui.heading(Ui.<JLabel>field(s, "us")), gains);
        JPanel form = Ui.card(14, Ui.color(Ui.paragraph(Ui.<JLabel>field(s, "ze")), Theme.TEXT), Ui.align(site, "start"), Ui.paragraph(Ui.<JLabel>field(s, "Eg")), Ui.line(), Ui.color(Ui.paragraph(Ui.<JLabel>field(s, "Eh")), Theme.TEXT),
            Ui.col(6, Ui.muted(Ui.<JLabel>field(s, "a_")), name), Ui.col(6, Ui.muted(Ui.<JLabel>field(s, "Ei")), code), Ui.height(Ui.primary(ok, ok.getText(), "badge-check"), 42));
        v.full(Ui.<JLabel>field(s, "ug").getText()).limit(1160).close(Ui.<JButton>field(s, "ud")).enter(ok).focus(name).body(Ui.row(16, Ui.grow(Ui.align(about, "start")), Ui.width(Ui.align(form, "start"), 440)));
        hide(s, "ud");
    }
}
