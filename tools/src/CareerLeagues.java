package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import javax.swing.*;

/** How the leagues of a country (a.dG, with one a.dK for each division), the state ones (a.cw and a.cu), the regional and the international cups are played. */
final class CareerLeagues {
    private CareerLeagues() {}

    // ------------------------------------------------------------------ national leagues

    static void nationals(JComponent s, View v) {
        JButton save = Ui.field(s, "vb"), cancel = Ui.field(s, "uC"); JCheckBox cup = Ui.field(s, "Gp"); JLabel name = Ui.field(s, "vf"); CardLayout cards = new CardLayout(); JPanel editors = Ui.panel(cards), rail = Ui.col(8); ButtonGroup group = new ButtonGroup(); List<Runnable> looks = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            JComponent division = Ui.field(s, new String[] { "Gq", "Gr", "Gs", "Gt" }[i - 1]); String key = String.valueOf(i); int level = i; Pick pick = new Pick(); Ui.Paragraph text = Ui.paragraph(""); group.add(pick); pick.setSelected(i == 1); pick.addActionListener(e -> cards.show(editors, key)); rail.add(pick);
            editors.add(division(division, i, text), key);
            looks.add(() -> { String sum = summary(division); text.setText(sum); int missing = missing(s, level); String called = Ui.<JTextField>field(division, "GF").getText().trim(); pick.show(called.isEmpty() ? level + "ª divisão" : called, sum.substring(0, sum.indexOf('.')), missing == 0 ? "Times suficientes no país" : "Faltam " + missing + " times no país", missing == 0 ? Theme.MUTED : Theme.WARNING); });
        }
        // Brasfoot changes some fields when others change, so every sentence is written again after any of them.
        Runnable look = () -> { for (Runnable r : looks) r.run(); }; watch(editors, () -> SwingUtilities.invokeLater(look)); look.run();
        String[] parts = name.getText().split(" - ");
        rail.add(Ui.grow(Ui.space(1, 1))); rail.add(Ui.option(cup, "Novo formato na Copa do Brasil"));
        v.card("Ligas: " + (parts.length > 1 ? parts[1] : ""), 1040).subtitle(Ui.muted(parts.length > 2 ? parts[2] + " no jogo" : "")).close(cancel).body(Ui.row(24, Ui.width(Ui.align(rail, "fill"), 300), Ui.grow(Ui.align(editors, "fill")))).footer(Ui.secondary(cancel, "Cancelar", null), Ui.primary(save, "Salvar", "check")).enter(save);
    }
    /** How many teams this country lacks to fill the divisions up to this one. */
    private static int missing(JComponent s, int level) { int need = 0; int[] sizes = Ui.field(s, "CQ"); for (int i = 1; i <= level; i++) need += sizes[i]; return Math.max(0, Math.min(sizes[level], need - Ui.<Integer>field(s, "gF"))); }

    private static JComponent division(JComponent d, int level, Ui.Paragraph text) {
        JComboBox<?> size = Ui.field(d, "GD"), groups = Ui.field(d, "GA"), knockout = Ui.field(d, "GB"), down = Ui.field(d, "aeY"), direct = Ui.field(d, "aeZ"), places = Ui.field(d, "afa"); JCheckBox semi = Ui.field(d, "aeW"), last = Ui.field(d, "aeX");
        JLabel kind = Ui.muted(Ui.<JLabel>field(d, "GG")), up = Ui.text(Ui.<JLabel>field(d, "afh")), playoff = Ui.muted(Ui.<JLabel>field(d, "afd")), round = Ui.field(d, "afg"), way = Ui.muted(Ui.<JLabel>field(d, "aff")); up.setOpaque(false); playoff.setHorizontalAlignment(SwingConstants.LEFT); way.setText("Vagas pelo mata-mata"); way.setHorizontalAlignment(SwingConstants.LEFT);
        // The same box is the semifinal or the final, depending on how many places are played for.
        Ui.option(semi, round.getText() + " em dois jogos"); round.addPropertyChangeListener("text", e -> semi.setText(round.getText() + " em dois jogos"));
        JPanel format = Ui.row(14, Ui.width(Ui.labeled("Times", Ui.input(size)), 92), Ui.width(follow(groups, Ui.col(6, kind, Ui.input(groups))), 220), Ui.grow(Ui.labeled("Mata-mata", Ui.input(knockout))));
        JPanel rise = Ui.col(10, Ui.heading("Acesso"), up, level == 1 ? null : Ui.col(6, way, Ui.width(Ui.input(places), 92)), Ui.option(semi, null), Ui.option(last, "Final em dois jogos"));
        JPanel fall = Ui.col(10, Ui.heading("Rebaixamento"), Ui.row(14, Ui.width(Ui.labeled("Total", Ui.input(down)), 92), Ui.width(Ui.labeled("Direto", Ui.input(direct)), 92), Ui.fill()), playoff, Ui.option(Ui.<JCheckBox>field(d, "aeV"), "Playoff em dois jogos"));
        return Ui.col(16, text, Ui.row(14, half(Ui.labeled("Nome do campeonato", Ui.input(Ui.<JTextField>field(d, "GE")))), half(Ui.labeled("Nome da divisão", Ui.input(Ui.<JTextField>field(d, "GF"))))),
            Ui.line(), Ui.heading("Formato"), format, Ui.row(24, Ui.option(Ui.<JCheckBox>field(d, "Gz"), "Mata-mata em dois jogos"), Ui.option(Ui.<JCheckBox>field(d, "CI"), "Desempate por pênaltis")), Ui.line(), Ui.row(24, Ui.align(half(rise), "start"), Ui.align(half(fall), "start")));
    }
    private static JComponent half(JComponent c) { return Ui.grow(Ui.width(c, 0)); }
    /** Hides the name of a field together with the field, which Brasfoot hides by itself. */
    private static JComponent follow(JComponent field, JComponent holder) {
        holder.setVisible(field.isVisible()); field.addComponentListener(new ComponentAdapter() { @Override public void componentShown(ComponentEvent e) { holder.setVisible(true); } @Override public void componentHidden(ComponentEvent e) { holder.setVisible(false); } }); return holder;
    }
    private static void watch(Container in, Runnable look) {
        for (Component c : in.getComponents()) { if (c instanceof JComboBox) ((JComboBox<?>) c).addActionListener(e -> look.run()); else if (c instanceof JTextField) Ui.typed((JTextField) c, look); else if (c instanceof Container) watch((Container) c, look); }
    }
    /** "20 times, 2 grupos de 10, final. Sobem 4. Caem 2 direto e 2 disputam playoff." */
    private static String summary(JComponent d) {
        JComboBox<?> groups = Ui.field(d, "GA"), down = Ui.field(d, "aeY"), direct = Ui.field(d, "aeZ"); String knockout = String.valueOf(Ui.<JComboBox<?>>field(d, "GB").getSelectedItem()).replace("Oit./Quar./semi", "oitavas, quartas, semifinal ").replace("Quartas/semi", "quartas, semifinal").replace("Semi/", "semifinal/").replace(" /", "/").replace("/", " e ").toLowerCase(Locale.ROOT);
        String kind = !groups.isVisible() || groups.getSelectedItem() == null ? "" : ", " + groups.getSelectedItem().toString().toLowerCase(Locale.ROOT).replace("/", " e ") + (Ui.<JLabel>field(d, "GG").getText().startsWith("Turnos") ? " turnos" : "");
        int fall = number(down), playoff = Math.max(0, fall - number(direct)), rise = Ui.<Integer>field(d, "aeU");
        return number(Ui.<JComboBox<?>>field(d, "GD")) + " times" + kind + ", " + knockout + ". " + (rise == 0 ? "" : count(rise, "Sobe", "Sobem") + ". ")
            + (playoff == 0 ? count(fall, "Cai", "Caem") : count(fall - playoff, "Cai", "Caem") + " direto e " + playoff + (playoff == 1 ? " disputa" : " disputam") + " playoff") + ".";
    }
    private static String count(int n, String one, String many) { return (n == 1 ? one : many) + " " + n; }
    private static int number(JComboBox<?> c) { return c.getSelectedItem() instanceof Number ? ((Number) c.getSelectedItem()).intValue() : 0; }

    /** One division in the list at the left. */
    private static final class Pick extends JToggleButton {
        private String sum = "", state = ""; private Color tone = Theme.MUTED;
        Pick() { setOpaque(false); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setRolloverEnabled(true); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setPreferredSize(new Dimension(300, 82)); }
        void show(String name, String sum, String state, Color tone) { setText(name); this.sum = sum; this.state = state; this.tone = tone; setToolTipText(sum); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); Graphics2D ink = Icons.smooth(g); RoundRectangle2D shape = new RoundRectangle2D.Double(.5, .5, w - 1, h - 1, 12, 12); ink.setColor(isSelected() ? Theme.SELECTED : getModel().isRollover() ? Theme.RAISED_HOVER : Theme.RAISED); ink.fill(shape); if (isFocusOwner()) { ink.setColor(Theme.ACCENT); ink.draw(shape); } ink.dispose();
            line(g, getText(), Theme.CONTROL, true, Theme.TEXT, 25); line(g, sum, Theme.CAPTION, false, Theme.TEXT, 46); line(g, state, Theme.CAPTION, false, tone, 66);
        }
        private void line(Graphics g, String text, int size, boolean strong, Color color, int y) { g.setFont(Theme.font(size, strong)); g.setColor(color); Ui.write(this, g, Ui.shorten(g.getFontMetrics(), text, getWidth() - 28), 14, y); }
    }

    // ------------------------------------------------------------------ state leagues

    static void states(JComponent s, View v) {
        JDialog dialog = Ui.field(s, "ub"); JButton save = Ui.field(s, "vb"); JLabel name = Ui.field(s, "vf"); JPanel all = Ui.col(14); List<Runnable> looks = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            JComponent division = Ui.field(s, new String[] { "CT", "CU", "CV", "CW" }[i - 1]); int level = i; JLabel state = Ui.size(Ui.muted(""), Theme.CAPTION, false); JComboBox<?> system = Ui.field(division, "CM");
            Runnable look = () -> { int missing = missing(s, level); state.setText(missing == 0 ? "Times suficientes" : "Faltam " + missing + " times"); state.setForeground(missing == 0 ? Theme.MUTED : Theme.WARNING); }; looks.add(look);
            system.addActionListener(e -> SwingUtilities.invokeLater(() -> { for (Runnable r : looks) r.run(); }));
            JPanel phases = Ui.row(10); for (String phase : new String[] { "CJ", "CK", "CL" }) phases.add(Ui.width(Ui.input(Ui.<JComboBox<?>>field(division, phase)), 170));
            if (i > 1) all.add(Ui.line());
            all.add(Ui.row(16, Ui.width(Ui.align(Ui.col(2, Ui.heading(Ui.<JLabel>field(s, new String[] { "BH", "BI", "BJ", "BK" }[i - 1])), state), "start"), 130),
                Ui.grow(Ui.col(8, Ui.row(16, Ui.width(Ui.input(system), 326), Ui.option(Ui.<JCheckBox>field(division, "CI"), "Desempate por pênaltis")), phases))));
        }
        for (Runnable r : looks) r.run();
        String[] parts = name.getText().split(" - ");
        v.card(parts[0], 720).subtitle(Ui.muted(parts.length > 1 ? parts[1] + " no jogo" : "")).close(() -> Shell.dispose(dialog)).body(Ui.col(16, all, Ui.line(), Ui.option(Ui.<JCheckBox>field(s, "CS"), "Usar os grupos reais quando for possível")))
            .footer(Ui.secondary(Ui.<JButton>field(s, "vc"), "Restaurar tudo", "rotate-ccw"), Ui.primary(save, "Salvar", "check")).enter(save);
    }

    // ------------------------------------------------------------------ cups

    static void regionals(JComponent s, View v) {
        JDialog dialog = Ui.field(s, "ub"); JButton ok = Ui.field(s, "Fu"); JLabel name = Ui.muted(Ui.<JLabel>field(s, "vf")); name.setText("Quais campeonatos entram na temporada");
        v.card("Regionais", 460).subtitle(name).close(() -> Shell.dispose(dialog)).body(Ui.col(12, boxes(s, "JJ", "Rio-São Paulo", "JK", "Sul-Minas", "JL", "Copa do Nordeste", "JM", "Copa Verde"), Ui.line(), Ui.option(Ui.<JCheckBox>field(s, "JI"), "Sempre receber convite para os regionais")))
            .footer(Ui.primary(ok, "Salvar", "check")).enter(ok);
    }
    static void internationals(JComponent s, View v) {
        JDialog dialog = Ui.field(s, "ub"); JButton ok = Ui.field(s, "Fu"); JLabel first = Ui.heading(Ui.<JLabel>field(s, "vf")), watch = Ui.heading(Ui.<JLabel>field(s, "FE")); first.setText("Primeira temporada"); watch.setText("Ver os jogos mesmo sem times humanos");
        v.card("Torneios internacionais", 520).close(() -> Shell.dispose(dialog)).body(Ui.col(12, first, Ui.option(Ui.<JCheckBox>field(s, "CS"), "Usar os grupos reais quando for possível"), Ui.line(), watch,
            boxes(s, "Fv", "Liga dos Campeões", "Fw", "Libertadores", "FC", "Liga Europa", "Fx", "Sul-Americana", "FB", "Liga Africana", "Fy", "Liga Asiática", "Fz", "Liga Concacaf", "FA", "Liga Oceania"))).footer(Ui.primary(ok, "Salvar", "check")).enter(ok);
    }
    private static JPanel boxes(JComponent s, String... fields) { JPanel all = Ui.grid(2, 16, 4); for (int i = 0; i < fields.length; i += 2) all.add(Ui.option(Ui.<JCheckBox>field(s, fields[i]), fields[i + 1])); return all; }
}
