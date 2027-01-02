package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** The two steps of a new career: what will be played (a.hU) and who coaches which team (a.bV). */
final class CareerSetup {
    private CareerSetup() {}

    // ------------------------------------------------------------------ step 1

    static void world(JComponent s, View v) {
        JButton next = Ui.field(s, "Bw"), back = Ui.field(s, "Mg"), all = Ui.field(s, "Mf"), leagues = Ui.field(s, "Md"), state = Ui.field(s, "Mb"), region = Ui.field(s, "Me"), options = Ui.field(s, "Mc"); JLabel notice = Ui.field(s, "ug");
        JTable countries = Ui.field(s, "JG"), states = Ui.field(s, "Mz"); JCheckBox clubs = Ui.field(s, "Mj"), nationals = Ui.field(s, "Mh"), groups = Ui.field(s, "afz"), regionals = Ui.field(s, "Mk"), locals = Ui.field(s, "Mi");
        Tables.rows(countries, 34); Tables.layout(countries).fixed(0, "Jogar", 64, "Clique para incluir ou tirar o país").with(check()).grow(1, "País", 150, null).fixed(2, "Times", 70, "Times do país no jogo").apply();
        Tables.layout(states).grow(0, "Estado", 150, null).with(state()).fixed(1, "Times", 70, "Times do estado no jogo").apply();

        JLabel chosen = Ui.muted(""); Runnable count = () -> { int n = 0; for (int i = 0; i < countries.getRowCount(); i++) if (Integer.valueOf(1).equals(countries.getValueAt(i, 0))) n++; chosen.setText(n == 0 ? "Escolha pelo menos um país" : n == 1 ? "1 país escolhido" : n + " países escolhidos"); chosen.setForeground(n == 0 ? Theme.WARNING : Theme.MUTED); };
        countries.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { SwingUtilities.invokeLater(count); } }); all.addActionListener(e -> SwingUtilities.invokeLater(count)); count.run();
        countries.getInputMap().put(KeyStroke.getKeyStroke("SPACE"), "toggle"); countries.getActionMap().put("toggle", new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { int row = countries.getSelectedRow(); if (row < 0) return; ((b.P) countries.getModel()).ex(row); countries.repaint(); count.run(); } });
        needsRow(countries, leagues, "Escolha um país na lista"); if (state.isEnabled()) needsRow(states, state, "Escolha um estado na lista");
        twice(countries, leagues); twice(states, state);

        // Two checkboxes of the mod have no field: they are found in their panels.
        List<JCheckBox> cups = boxes(Ui.field(s, "wf"), clubs, nationals, groups), finals = boxes(Ui.field(s, "vd"));
        JPanel more = Ui.col(2, Ui.option(clubs, "Taças internacionais de clubes")); for (JCheckBox cup : cups) more.add(Ui.pad(Ui.row(0, Ui.option(cup, cup.getText().contains("Europeia") ? "Recopa Europeia em dois jogos" : "Recopa Sul-Americana em dois jogos")), 0, 24, 0, 0));
        more.add(Ui.option(nationals, "Competições de seleções")); more.add(Ui.option(groups, "Grupos reais na Copa do Mundo de 2026"));
        JPanel cup = Ui.row(0); for (JCheckBox b : finals) cup.add(Ui.option(b, "Finais das copas nacionais em dois jogos"));

        JPanel first = Ui.sheet(Ui.row(8, Ui.grow(Ui.col(1, heading(s, "Mo", "Ligas nacionais"), chosen)), Ui.quiet(all, "Marcar todos", "list-checks"), Ui.secondary(leagues, "Configurar", "sliders-horizontal")),
            Ui.col(0, Ui.grow(Ui.table(Ui.<JScrollPane>field(s, "ut"), countries)), Ui.line(), Ui.pad(cup, 10, 16, 10, 16)));
        JPanel second = Ui.col(16, Ui.grow(Ui.sheet(Ui.row(8, Ui.grow(Ui.col(1, heading(s, "Mp", "Estaduais"), Ui.muted("Campeonatos do Brasil"))), Ui.secondary(state, "Configurar", "sliders-horizontal")), Ui.col(0, Ui.grow(Ui.table(Ui.<JScrollPane>field(s, "My"), states)), Ui.line(), Ui.pad(Ui.row(0, Ui.option(locals, "Jogar os estaduais")), 10, 16, 10, 16)))),
            Ui.card(6, Ui.row(8, Ui.grow(heading(s, "Mq", "Regionais")), Ui.secondary(region, "Configurar", "sliders-horizontal")), Ui.option(regionals, "Jogar os regionais")));
        JRadioButton month = Ui.field(s, "Mw"), week = Ui.field(s, "Mx"), single = Ui.field(s, "Mv"), classic = Ui.field(s, "Mu"); month.setToolTipText("O clube paga os jogadores uma vez por mês"); week.setToolTipText("O clube paga os jogadores toda semana");
        single.setToolTipText("Cada jogador tem sete habilidades, como desarme, passe e finalização"); classic.setToolTipText("Cada jogador tem só a força geral");
        JPanel third = Ui.col(16, Ui.card(6, heading(s, "Mt", "Competições internacionais"), more),
            Ui.card(12, Ui.heading("Regras da carreira"), choice(Ui.muted(Ui.<JLabel>field(s, "Mr")), "Pagamento dos salários", Ui.option(month, "Mensal"), Ui.option(week, "Semanal")), choice(Ui.muted(Ui.<JLabel>field(s, "Ms")), "Força dos jogadores", Ui.option(single, "Individual"), Ui.option(classic, "Modo clássico")),
                Ui.row(12, Ui.grow(named(Ui.muted(Ui.<JLabel>field(s, "afB")), "Temporada de início")), Ui.width(Ui.input(Ui.<JComboBox<?>>field(s, "afA")), 120))),
            notice.isVisible() ? Ui.card(0, Ui.row(12, Ui.align(new JLabel(Icons.of("info", 18, Theme.WARNING)), "start"), Ui.grow(Ui.paragraph(Ui.plain(notice.getText()))))) : null);

        v.full("Novo jogo").subtitle(steps(0)).limit(1480).close(back).actions(Ui.quiet(options, "Preferências", "settings"), Ui.secondary(back, "Voltar", "arrow-left"), forward(next, "Continuar"))
            .body(Ui.row(16, part(first, 1.25), part(second, 1), part(third, 1.1)));
        SwingUtilities.invokeLater(next::requestFocusInWindow);
    }
    /** A part of the page that gets its share of the width, whatever is inside. */
    private static JComponent part(JComponent c, double weight) { return Ui.grow(Ui.width(Ui.align(c, "fill"), 0), weight); }
    private static JLabel heading(JComponent s, String field, String text) { return named(Ui.heading(Ui.<JLabel>field(s, field)), text); }
    private static JLabel named(JLabel l, String text) { l.setText(text); l.setOpaque(false); return l; }
    private static JPanel choice(JLabel name, String text, JRadioButton one, JRadioButton two) { return Ui.col(2, named(name, text), Ui.row(20, one, two)); }
    private static <T extends AbstractButton> T forward(T b, String text) { Ui.primary(b, text, "arrow-right"); b.setHorizontalTextPosition(SwingConstants.LEADING); return b; }
    private static void needsRow(JTable table, JButton button, String hint) { Runnable look = () -> { button.setEnabled(table.getSelectedRow() >= 0); button.setToolTipText(button.isEnabled() ? null : hint); }; table.getSelectionModel().addListSelectionListener(e -> look.run()); look.run(); }
    /** Two clicks on a name open its settings. The first column of the countries only marks them. */
    private static void twice(JTable table, JButton action) { table.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { int column = table.columnAtPoint(e.getPoint()); if (e.getClickCount() == 2 && action.isEnabled() && column >= 0 && !table.getColumnName(column).equals("Jogar")) action.doClick(0); } }); }
    private static List<JCheckBox> boxes(JPanel old, JCheckBox... known) { List<JCheckBox> found = new ArrayList<>(); for (Component c : old.getComponents()) if (c instanceof JCheckBox && !Arrays.asList(known).contains(c)) found.add((JCheckBox) c); return found; }
    private static TableCellRenderer check() {
        Icon yes = Icons.of("circle-check", 20, Theme.ACCENT), no = Icons.of("circle", 20, Theme.FAINT);
        return new DefaultTableCellRenderer() { @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) { super.getTableCellRendererComponent(t, null, selected, false, row, column); setIcon(Integer.valueOf(1).equals(value) ? yes : no); return this; } };
    }

    /** The names of the states as they are written. */
    private static TableCellRenderer state() {
        return new DefaultTableCellRenderer() { @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) { return super.getTableCellRendererComponent(t, best.aq.rY[(Integer) value].replace("Grosso Sul", "Grosso do Sul").replace("Grande ", "Grande do ").replace("Rondonia", "Rondônia"), selected, false, row, column); } };
    }

    /** Where the player is between the opening screen and the career. */
    private static JPanel steps(int now) {
        String[] names = { "Mundo", "Técnico e time" }; JPanel all = Ui.row(10);
        for (int i = 0; i < names.length; i++) {
            int n = i; JLabel step = Ui.size(Ui.text(names[i]), Theme.CONTROL, i == now); Ui.color(step, i == now ? Theme.TEXT : Theme.MUTED); step.setIconTextGap(8);
            step.setIcon(new Icon() {
                public int getIconWidth() { return 22; } public int getIconHeight() { return 22; }
                public void paintIcon(Component c, Graphics g, int x, int y) {
                    Graphics2D ink = Icons.smooth(g); ink.setColor(n == now ? Theme.ACCENT : Theme.RAISED); ink.fillOval(x, y, 22, 22); ink.dispose();
                    if (n < now) { Icons.of("check", 14, Theme.ACCENT).paintIcon(c, g, x + 4, y + 4); return; }
                    g.setFont(Theme.font(Theme.CAPTION, true)); g.setColor(n == now ? Theme.ON_ACCENT : Theme.MUTED); String s = String.valueOf(n + 1); Ui.write((JComponent) c, g, s, x + (22 - g.getFontMetrics().stringWidth(s)) / 2, y + 16);
                }
            });
            if (i > 0) all.add(new JLabel(Icons.of("chevron-right", 16, Theme.FAINT))); all.add(step);
        }
        return all;
    }

    // ------------------------------------------------------------------ step 2

    static void coach(JComponent s, View v) { new Coach(s, v); }

    private static final class Coach {
        private final JComponent s; private final JComboBox<?>[] lists; private final JLabel[] names; private final JCheckBox random; private final JLabel chosen; private final JTextField name;
        private final JPanel divisions = Ui.row(0), team = Ui.panel(new BorderLayout()), added = Ui.col(8); private final List<String> coaches = new ArrayList<>(); private final Teams teams = new Teams(); private final JTable table = new JTable(teams);
        private final JLabel title = Ui.heading(""); private int shown; private boolean filling;

        Coach(JComponent s, View v) {
            this.s = s; lists = Ui.field(s, "Bu"); names = Ui.field(s, "Bv"); random = Ui.field(s, "By"); chosen = Ui.field(s, "BN"); name = Ui.field(s, "uf");
            JComboBox<?> country = Ui.field(s, "ue"), nation = Ui.field(s, "BD"); JButton start = Ui.field(s, "Bw"), another = Ui.field(s, "Bx"), back = Ui.field(s, "BQ"); JLabel notice = Ui.field(s, "ug"), native_ = Ui.field(s, "vf");
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); Tables.rows(table, 38);
            Tables.layout(table).grow(0, "Time", 170, null).with(new DefaultTableCellRenderer() { @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused, int row, int column) { best.ah club = (best.ah) value; super.getTableCellRendererComponent(t, club.getNome(), selected, false, row, column); setIcon(Game.crest(club, 24)); setIconTextGap(10); return this; } })
                .fixed(1, "Força", 64, "Média dos 11 jogadores mais fortes").fixed(2, "Nível", 110, "Reputação do time").apply();
            table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && !filling && table.getSelectedRow() >= 0) pick(teams.clubs.get(table.getSelectedRow())); });

            // Each division is a combo box of Brasfoot, filled again for every country and coach. They still hold the choice.
            boolean[] waiting = { false }; ListDataListener changed = new ListDataListener() {
                public void intervalAdded(ListDataEvent e) { later(); } public void intervalRemoved(ListDataEvent e) { later(); } public void contentsChanged(ListDataEvent e) { later(); }
                private void later() { if (waiting[0]) return; waiting[0] = true; SwingUtilities.invokeLater(() -> { waiting[0] = false; fill(); }); }
            };
            for (JComboBox<?> list : lists) { list.getModel().addListDataListener(changed); list.getParent().setVisible(false); }
            chosen.addPropertyChangeListener("text", e -> show()); random.addActionListener(e -> SwingUtilities.invokeLater(this::show));
            // Written right after a coach was accepted, when his name and his team are still in place.
            native_.addPropertyChangeListener("text", e -> { coaches.add(name.getText().trim() + (random.isSelected() ? ", time aleatório" : ", " + chosen.getText())); coaches(); });
            ask(back);

            JPanel who = Ui.card(14, title, Ui.labeled("Nome", Ui.placeholder(Ui.input(name), "Como você quer ser chamado")), Ui.labeled("Nacionalidade", Ui.input(nation)));
            JPanel left = Ui.col(16, who, added, notice.getText().isEmpty() ? null : Ui.card(0, Ui.row(12, Ui.align(new JLabel(Icons.of("info", 18, Theme.WARNING)), "start"), Ui.grow(Ui.paragraph(Ui.plain(notice.getText()).trim())))));
            JPanel middle = Ui.sheet(Ui.col(12, Ui.row(12, Ui.grow(Ui.heading("Escolha o time")), Ui.width(Ui.input(country), 210)), Ui.row(8, divisions, Ui.fill())), Ui.col(0, Ui.grow(Ui.table(table)), Ui.line(), Ui.pad(Ui.row(0, Ui.option(random, "Escolher um time aleatório")), 10, 16, 10, 16)));
            Ui.Card right = new Ui.Card(new BorderLayout()); JPanel photo = new Portrait(); photo.add(Ui.pad(team, 24, 24, 24, 24), BorderLayout.SOUTH); right.add(photo);
            v.full("Novo jogo").subtitle(steps(1)).limit(1480).close(back).enter(start).actions(Ui.secondary(another, "Adicionar outro técnico", "user-plus"), Ui.secondary(back, "Voltar", "arrow-left"), forward(start, "Começar"))
                .body(Ui.row(16, Ui.width(Ui.align(left, "start"), 300), part(middle, 1.25), part(right, 1)));
            another.setToolTipText("Guarda este técnico e abre o cadastro do próximo"); coaches(); fill();
        }

        private best.ah club() { return Ui.field(s, "zu"); }
        private void pick(best.ah club) { boolean keys = table.isFocusOwner(); for (int i = 0; i < lists.length; i++) if (holds(lists[i], club)) { lists[i].setSelectedItem(club); break; } show(); if (keys) SwingUtilities.invokeLater(table::requestFocusInWindow); }
        private static boolean holds(JComboBox<?> list, best.ah club) { for (int i = 0; i < list.getItemCount(); i++) if (list.getItemAt(i) == club) return true; return false; }

        private void fill() {
            best.ah now = club(); shown = 0; while (shown < lists.length - 1 && !holds(lists[shown], now)) shown++;
            Ui.Tabs tabs = Ui.choices(); for (int i = 0; i < lists.length; i++) { int n = i; if (lists[i].getItemCount() > 0) tabs.add(names[i].getText().startsWith("Jogando") ? "Estaduais" : names[i].getText().replace(":", ""), null, i == shown, () -> { shown = n; list(); }).setEnabled(lists[i].isEnabled()); }
            divisions.removeAll(); divisions.add(tabs); divisions.revalidate(); divisions.repaint(); list(); show();
        }
        private void list() {
            filling = true; teams.clubs.clear(); teams.force.clear(); for (int i = 0; i < lists[shown].getItemCount(); i++) { best.ah club = (best.ah) lists[shown].getItemAt(i); teams.clubs.add(club); teams.force.add(AgendaGames.force(club)); }
            teams.fireTableDataChanged(); filling = false; mark();
        }
        private void mark() {
            int at = random.isSelected() ? -1 : teams.clubs.indexOf(club()); filling = true; if (at < 0) table.clearSelection(); else { table.setRowSelectionInterval(at, at); table.scrollRectToVisible(table.getCellRect(at, 0, true)); } filling = false;
        }
        private void show() {
            best.ah club = random.isSelected() ? null : club(); mark(); team.removeAll();
            if (random.isSelected()) team.add(Ui.row(16, new JLabel(Icons.of("dices", 56, Theme.TEXT)), Ui.grow(Ui.col(2, Ui.size(Ui.title("Time aleatório"), Theme.NUMBER, true), Ui.text("O sorteio aparece quando a carreira começar")))));
            else if (club != null) { int force = AgendaGames.force(club); String where = (club.getDivisao() > 0 ? club.getDivisao() + "ª divisão, " : "") + best.ac.bl(club.getPais());
                team.add(Ui.col(18, Ui.row(16, new JLabel(Game.crest(club, 72)), Ui.grow(Ui.col(2, Ui.size(Ui.title(club.getNome()), Theme.NUMBER, true), Ui.text(where)))), Ui.grid(3, 16, 0, fact("Força", force == 0 ? "-" : String.valueOf(force)), fact("Nível", AgendaGames.level(club)), fact("Caixa", Game.shortMoney(club.kb()))))); }
            team.revalidate(); team.repaint();
        }
        private static JComponent fact(String name, String value) { return Ui.stat(name, Ui.size(Ui.heading(value), Theme.HEADING, true)); }
        private void coaches() {
            title.setText(coaches.isEmpty() ? "Técnico" : "Técnico " + (coaches.size() + 1)); added.removeAll(); added.setVisible(!coaches.isEmpty());
            if (!coaches.isEmpty()) { JPanel card = Ui.card(8, Ui.heading("Técnicos prontos")); for (String c : coaches) card.add(Ui.row(8, new JLabel(Icons.of("circle-check", 17, Theme.ACCENT)), Ui.grow(Ui.paragraph(c)))); added.add(card); }
            added.revalidate();
        }
        /** Going back starts the world again, without the coaches already added. */
        private void ask(JButton back) {
            ActionListener[] own = back.getActionListeners(); for (ActionListener l : own) back.removeActionListener(l);
            back.addActionListener(e -> { if (coaches.isEmpty() || Shell.ask("Voltar ao passo anterior?", "Os técnicos já adicionados serão perdidos.", "circle-question-mark", Theme.WARNING, "Voltar", "Ficar aqui") == 0) for (ActionListener l : own) l.actionPerformed(e); });
        }
    }
    private static final class Teams extends AbstractTableModel {
        final List<best.ah> clubs = new ArrayList<>(); final List<Integer> force = new ArrayList<>();
        @Override public int getRowCount() { return clubs.size(); }
        @Override public int getColumnCount() { return 3; }
        @Override public Object getValueAt(int row, int column) { return column == 0 ? clubs.get(row) : column == 1 ? force.get(row) == 0 ? "-" : String.valueOf(force.get(row)) : AgendaGames.level(clubs.get(row)); }
    }
    /** The coach seen from behind, who stands at the right of the photo: the crop follows him and not the middle. */
    private static final class Portrait extends JPanel {
        private BufferedImage ready;
        Portrait() { super(new BorderLayout()); setBackground(Theme.BG); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight(); BufferedImage photo = Ui.picture("tecnico"); if (w <= 0 || h <= 0 || photo == null) { super.paintComponent(g); return; }
            if (ready == null || ready.getWidth() != w || ready.getHeight() != h) {
                double scale = Math.max(w / (double) photo.getWidth(), h / (double) photo.getHeight()); int pw = (int) Math.ceil(photo.getWidth() * scale), ph = (int) Math.ceil(photo.getHeight() * scale), x = Math.max(w - pw, Math.min(0, w / 2 - pw * 71 / 100));
                ready = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); Graphics2D ink = ready.createGraphics(); ink.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                ink.drawImage(photo, x, (h - ph) / 2, pw, ph, null); ink.setPaint(new GradientPaint(0, h * .45f, Theme.tint(Theme.BG, 0), 0, h * .85f, Theme.tint(Theme.BG, 240))); ink.fillRect(0, 0, w, h); ink.dispose();
            }
            g.drawImage(ready, 0, 0, null);
        }
    }
}
