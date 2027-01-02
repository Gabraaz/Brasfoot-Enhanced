package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** The window of the editor: every team on the left, the squad of one of them in the middle, and the team and the chosen player on the right. */
final class EditorWindow {
    private static final int FULL = 30, FULL_JUNIORS = 15;
    private static final Map<String, Icon> CRESTS = new HashMap<>();
    private static final Map<String, String> SIMPLE = new HashMap<>();
    /** A player found by the search, and where. */
    private static final class Hit { final e.t team; final e.g player; final boolean junior; Hit(e.t team, e.g player, boolean junior) { this.team = team; this.player = player; this.junior = junior; } }
    /** A country of the filter. */
    private static final class Place { final int id, teams; Place(int id, int teams) { this.id = id; this.teams = teams; } @Override public String toString() { return (id < 0 ? "Todos os países" : country(id)) + " (" + teams + ")"; } }

    private final d.n editor;
    private final JTable squad;
    private final JList<Object> list = new JList<>();
    private final JTextField search;
    private final JComboBox<Place> countries = Ui.input(new JComboBox<>());
    private final JComboBox<String> show = Ui.input(new JComboBox<>(new String[] { "Todos", "Sem escudo", "Sem camisa", "Repetidos" })), order = Ui.input(new JComboBox<>(new String[] { "Por nome", "Por país", "Por nível" }));
    private final JLabel found = Ui.muted(""), size = Ui.muted(""), starters = Ui.muted("");
    private final CardLayout listCards = new CardLayout(), playerCards = new CardLayout();
    private final JPanel listDeck = Ui.panel(listCards), playerDeck = Ui.panel(playerCards);
    private final Ui.Tabs groups = Ui.choices(0, this::group, "Principal", "Juniores");
    private final JButton newPlayer, random, edit, remove, transfer = Ui.secondary(new JButton(), "Transferir", "arrow-left-right"), deleteTeam;
    private final JLabel crest = Ui.center(new JLabel()), name = Ui.size(Ui.heading(""), Theme.SECTION, true), place = Ui.muted("");
    private final JLabel coach = Ui.strong(""), ground = Ui.strong(""), seats = Ui.strong(""), level = Ui.strong(""), fame = Ui.strong(""), file = Ui.strong("");
    private final JLabel[] kits = { new JLabel(), new JLabel(), new JLabel() };
    private final JLabel noKit = Ui.muted("Sem imagem de camisa");
    private final Ui.Paragraph missing = Ui.color(Ui.paragraph(""), Theme.WARNING);
    private final JComponent missingRow;
    private final JLabel playerName = Ui.size(Ui.heading(""), Theme.HEADING, true), playerAbout = Ui.muted(""), style = Ui.strong("");
    private final JLabel star = Ui.chip("Estrela", Theme.WARNING), world = Ui.chip("Top Mundial", Theme.INFO), starter = Ui.chip("Titular", Theme.ACCENT);
    private final JComponent colors = new JComponent() {
        @Override protected void paintComponent(Graphics g) {
            e.t t = editor.wI(); if (t == null) return; Graphics2D ink = Icons.smooth(g); ink.setColor(t.getCorF()); ink.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 6, 6)); ink.setColor(t.getCorT()); ink.fill(new RoundRectangle2D.Double(getWidth() - 40, 0, 40, getHeight(), 6, 6));
            ink.setColor(Theme.EDGE); ink.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 6, 6)); ink.dispose();
        }
    };
    /** The lists are being filled: what they report is not a choice of the user. */
    private boolean filling;

    EditorWindow(d.n editor) {
        this.editor = editor; squad = editor.wJ(); CRESTS.clear();
        search = search(Ui.field(editor, "Ej"), "Buscar time ou jogador");
        newPlayer = Ui.secondary(Ui.field(editor, "UG"), "Novo jogador", "user-plus"); random = Ui.secondary(Ui.field(editor, "afR"), "Criar aleatório", "dices");
        edit = Ui.secondary(Ui.field(editor, "UI"), "Editar", "pencil"); remove = Ui.iconButton(Ui.field(editor, "UH"), "trash-2", "Apagar jogador"); for (JButton x : new JButton[] { edit, transfer }) x.setMargin(new Insets(4, 8, 4, 8)); deleteTeam = Ui.danger(Ui.field(editor, "UD"), "Apagar", "trash-2");
        missingRow = Ui.row(10, Ui.align(new JLabel(Icons.of("triangle-alert", 17, Theme.WARNING)), "start"), Ui.grow(missing));
    }

    void compose() {
        JButton newTeam = Ui.primary(Ui.field(editor, "UC"), "Novo time", "plus"), editTeam = Ui.secondary(Ui.field(editor, "UF"), "Editar time", "pencil"), home = Ui.field(editor, "Kc"), quit = Ui.quiet(Ui.field(editor, "BZ"), "Sair do jogo", "log-out");
        act(newTeam, editor::wy); act(editTeam, editor::wA); act(deleteTeam, this::deleteTeam);
        act(newPlayer, () -> added(editor::wp)); act(random, () -> added(this::random)); act(edit, editor::wC); act(transfer, editor::wD); act(remove, this::deletePlayer);
        ActionListener[] leave = quit.getActionListeners(); for (ActionListener x : leave) quit.removeActionListener(x);
        quit.addActionListener(x -> { if (Shell.ask("Sair do jogo?", "O que você mudou no editor já está gravado.", "log-out", Theme.WARNING, "Sair do jogo", "Ficar") == 0) for (ActionListener y : leave) y.actionPerformed(x); });
        // Found by position in Brasfoot's own table, which stays out of sight and in the order of the files.
        editor.Vg.setRowSorter(null);

        JPanel filters = Ui.col(8, search, countries, Ui.row(8, Ui.grow(Ui.width(show, 10)), Ui.grow(Ui.width(order, 10)))); show.setToolTipText("Quais times mostrar. Repetidos: têm dois jogadores com o mesmo nome"); order.setToolTipText("Ordem da lista"); countries.setToolTipText("País do time");
        countries.setRenderer(new DefaultListCellRenderer() { @Override public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean selected, boolean focused) { super.getListCellRendererComponent(l, value, index, selected, focused); if (value != null) { int id = ((Place) value).id; setIcon(id < 0 ? Icons.of("globe", 16, Theme.MUTED) : Game.flag(id, 18)); setIconTextGap(8); } return this; } });
        listDeck.add(Ui.scroll(teams()), "list"); listDeck.add(Ui.empty("search", "Nada encontrado", "Tente outro nome ou mude os filtros."), "empty");
        JPanel left = Ui.width(Ui.sheet(Ui.col(10, Ui.row(8, Ui.heading("Times"), Ui.fill(), found), filters), listDeck), 300);

        JComboBox<?> position = Ui.width(Ui.input(Ui.<JComboBox<?>>field(editor, "Nq")), 120); position.setToolTipText("Posição do jogador aleatório");
        JPanel tools = Ui.col(10, Ui.row(12, Ui.heading("Elenco"), size, starters, Ui.fill(), groups), Ui.row(8, newPlayer, 8, position, random));
        JPanel middle = Ui.sheet(tools, squad());

        Ui.width(Ui.height(crest, 56), 56); Ui.height(colors, 8); JPanel pictures = Ui.row(10, kits[0], kits[1], kits[2], noKit);
        JPanel club = Ui.card(10, Ui.row(12, crest, Ui.grow(Ui.col(3, name, place))), colors, missingRow,
            Ui.col(6, pair("Técnico", coach), pair("Estádio", ground), pair("Capacidade", seats), pair("Nível inicial", level), pair("Reputação", fame), pair("Arquivo", file)), pictures, Ui.row(8, Ui.grow(editTeam), deleteTeam));
        JPanel chosen = Ui.col(10, Ui.col(3, playerName, playerAbout), Ui.row(6, starter, star, world), pair("Características", style), Ui.row(8, Ui.grow(edit), Ui.grow(transfer), remove));
        playerDeck.add(chosen, "player"); playerDeck.add(Ui.empty("user", "Nenhum jogador escolhido", "Escolha um na lista do elenco."), "empty");
        JPanel right = Ui.width(Ui.panel(new BorderLayout()), 320); right.add(Ui.scrollColumn(Ui.col(16, club, Ui.card(0, playerDeck))));

        search.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "clean");
        search.getActionMap().put("clean", new AbstractAction() { @Override public boolean isEnabled() { return !search.getText().isEmpty(); } @Override public void actionPerformed(ActionEvent x) { search.setText(""); } });
        Ui.typed(search, this::fill); countries.addActionListener(x -> { if (!filling) { fill(); follow(); } }); order.addActionListener(x -> fill());
        show.addActionListener(x -> {
            // Brasfoot marks the teams that have the problem and jumps to the first one.
            if (filling) return; int n = show.getSelectedIndex(); if (n > 0) Ui.click(Ui.field(editor, n == 1 ? "UM" : n == 2 ? "UL" : "UE")); fill(); follow(); sync();
        });

        // What is left in the old panels (labels in the colors of the club, search and filter buttons, the table of teams) was replaced above.
        Container content = editor.getContentPane(); for (Component x : content.getComponents()) x.setVisible(false); content.removeAll(); content.setLayout(new BorderLayout()); content.setBackground(Theme.BG);
        View view = new View(null).full("Editor de times").subtitle("Cada mudança é gravada na hora").actions(quit, newTeam).close(home).body(Ui.row(16, Ui.align(left, "fill"), Ui.grow(Ui.align(middle, "fill")), Ui.align(right, "fill"))).focus(search);
        View.Root root = view.build(); content.add(root);
        editor.addWindowListener(new WindowAdapter() { @Override public void windowOpened(WindowEvent x) { root.takeFocus(); } });
        countCountries(); fill();
        // Brasfoot chooses the first team right after showing the window.
        SwingUtilities.invokeLater(() -> { if (list.getModel().getSize() > 0) { list.setSelectedIndex(0); } sync(); });
    }
    private static JPanel pair(String label, JLabel value) { return Ui.row(12, Ui.muted(label), Ui.grow(Ui.right(value))); }

    // ------------------------------------------------------------------ teams

    private JList<Object> teams() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); list.setBackground(Theme.SURFACE); list.setFixedCellHeight(46); Row row = new Row(); list.setCellRenderer(row);
        MouseAdapter hover = new MouseAdapter() {
            private void over(int index) { if (index != row.hover) { row.hover = index; list.repaint(); } }
            @Override public void mouseMoved(MouseEvent x) { int i = list.locationToIndex(x.getPoint()); over(i >= 0 && list.getCellBounds(i, i).contains(x.getPoint()) ? i : -1); }
            @Override public void mouseExited(MouseEvent x) { over(-1); }
            @Override public void mouseClicked(MouseEvent x) { if (x.getClickCount() == 2 && row.hover >= 0) { editor.wA(); changed(); } }
        };
        list.addMouseListener(hover); list.addMouseMotionListener(hover);
        list.addListSelectionListener(x -> { Object v = list.getSelectedValue(); if (filling || x.getValueIsAdjusting() || v == null) return; if (v instanceof Hit) { Hit hit = (Hit) v; pick(hit.team, hit.player, hit.junior); } else pick((e.t) v, null, false); });
        return list;
    }
    private void pick(e.t team, e.g player, boolean junior) {
        int at = best.n.cZ().indexOf(team); if (at < 0) return;
        if (editor.wI() != team || editor.Vg.getSelectedRow() != at) { editor.Vg.clearSelection(); editor.Vg.setRowSelectionInterval(at, at); }
        if (player != null) { if (junior == editor.wK()) Ui.click(Ui.field(editor, junior ? "UN" : "UO")); editor.a(player); }
        sync();
    }
    private void countCountries() {
        Map<Integer, Integer> many = new HashMap<>(); int total = 0; for (Object t : best.n.cZ()) { many.merge(((e.t) t).getPais(), 1, Integer::sum); total++; }
        List<Place> all = new ArrayList<>(); for (Map.Entry<Integer, Integer> x : many.entrySet()) all.add(new Place(x.getKey(), x.getValue()));
        all.sort(Comparator.comparing(p -> simple(country(p.id)))); all.add(0, new Place(-1, total));
        int before = countries.getSelectedItem() == null ? -1 : ((Place) countries.getSelectedItem()).id; filling = true; countries.setModel(new DefaultComboBoxModel<>(all.toArray(new Place[0])));
        for (Place p : all) if (p.id == before) countries.setSelectedItem(p); filling = false;
    }
    /** Writes the list again, for the search and the filters in use. */
    private void fill() {
        String wanted = Ui.simple(search.getText()); int in = ((Place) countries.getSelectedItem()).id; boolean marked = show.getSelectedIndex() > 0;
        List<e.t> teams = new ArrayList<>(); List<Object> rows = new ArrayList<>(); List<Hit> hits = new ArrayList<>();
        for (Object o : best.n.cZ()) {
            e.t t = (e.t) o; if (in >= 0 && t.getPais() != in || marked && !t.isMark()) continue;
            if (simple(t.getNome()).contains(wanted)) teams.add(t);
            if (wanted.length() > 2) { find(t, t.getJogadores(), false, wanted, hits); find(t, t.getJuniores(), true, wanted, hits); }
        }
        Comparator<e.t> byName = Comparator.comparing(t -> simple(t.getNome())), by = order.getSelectedIndex() == 1 ? Comparator.comparing((e.t t) -> simple(country(t.getPais()))).thenComparing(byName) : order.getSelectedIndex() == 2 ? Comparator.comparingInt((e.t t) -> -t.getNivel()).thenComparing(byName) : byName;
        // Who starts with what was typed comes first.
        if (!wanted.isEmpty()) by = Comparator.comparing((e.t t) -> !simple(t.getNome()).startsWith(wanted)).thenComparing(by);
        teams.sort(by); hits.sort(Comparator.comparing((Hit x) -> !simple(x.player.getNome()).startsWith(wanted)).thenComparing(x -> simple(x.player.getNome())));
        rows.addAll(teams); rows.addAll(hits.subList(0, Math.min(200, hits.size())));
        filling = true; list.setListData(rows.toArray()); list.setSelectedIndex(rows.indexOf(editor.wI())); filling = false;
        if (list.getSelectedIndex() >= 0) list.ensureIndexIsVisible(list.getSelectedIndex()); else if (!rows.isEmpty()) list.ensureIndexIsVisible(0);
        found.setText(hits.isEmpty() ? Game.number(teams.size()) : (teams.isEmpty() ? "" : count(teams.size(), "time", "times") + ", ") + count(hits.size(), "jogador", "jogadores")); listCards.show(listDeck, rows.isEmpty() ? "empty" : "list");
    }
    private static void find(e.t team, List<?> players, boolean junior, String wanted, List<Hit> into) { for (Object p : players) if (simple(((e.g) p).getNome()).contains(wanted)) into.add(new Hit(team, (e.g) p, junior)); }
    /** After a filter, the team on the right is one of the list. */
    private void follow() { if (list.getSelectedIndex() < 0 && list.getModel().getSize() > 0) list.setSelectedIndex(0); }

    private void deleteTeam() {
        e.t team = editor.wI(); int at = list.getSelectedIndex(); if (best.n.cZ().size() < 2) return;
        if (Shell.ask("Apagar " + team.getNome() + "?", "O time sai da pasta do jogo com todos os jogadores e não dá para desfazer. Isso pode causar erros no jogo.", "trash-2", Theme.DANGER, "Apagar time", "Cancelar") != 0) return;
        // What Brasfoot does after its own question, which does not say which team it is about.
        try { Files.deleteIfExists(new File(best.n.cK, "teams/" + team.getFileRef() + ".ban").toPath()); } catch (java.io.IOException locked) { Shell.tell("O time não foi apagado", "O Windows não deixou apagar o arquivo teams/" + team.getFileRef() + ".ban. Feche o que estiver usando o arquivo e tente de novo."); return; }
        best.n.cZ().remove(team); editor.ah(null);
        CRESTS.clear(); fill(); int rows = list.getModel().getSize(); if (rows > 0 && list.getSelectedValue() != team) { filling = true; list.clearSelection(); filling = false; list.setSelectedIndex(Math.max(0, Math.min(at, rows - 1))); }
    }

    // ------------------------------------------------------------------ players

    private JComponent squad() {
        Tables.layout(squad).fixed(0, "Tit.", 46, "Titulares: clique na camisa para pôr ou tirar, até 15").fixed(1, "", 30, "Estrela ou Top Mundial").grow("Nome", "Nome", 170, null).fixed("Posicao", "Posição", 84, null)
            .fixed("Pais", "País", 88, "Nacionalidade").left().fixed("idade", "Idade", 58, null).fixed("Carac.", "Estilo", 82, "Características do jogador").above(540).fixed("Lado", "Lado", 84, "Lado preferido").above(640).apply();
        // Its listener fails when the click is below the last player.
        for (MouseListener x : squad.getMouseListeners()) if (x.getClass().getName().equals("d.B")) {
            squad.removeMouseListener(x);
            squad.addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent ev) { if (squad.rowAtPoint(ev.getPoint()) >= 0) x.mousePressed(ev); }
                @Override public void mouseClicked(MouseEvent ev) { boolean shirt = squad.columnAtPoint(ev.getPoint()) == 0; if (squad.rowAtPoint(ev.getPoint()) < 0 || ev.getButton() != MouseEvent.BUTTON1 || shirt && ev.getClickCount() > 1) return; x.mouseClicked(ev); if (ev.getClickCount() > 1) changed(); else if (shirt) sync(); }
            });
        }
        squad.getTableHeader().addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent ev) { sync(); } });
        squad.getSelectionModel().addListSelectionListener(x -> { if (!filling) SwingUtilities.invokeLater(this::showPlayer); });
        JPopupMenu menu = new JPopupMenu(); for (Object[] x : new Object[][] { { "Novo jogador", "user-plus", newPlayer }, { "Editar", "pencil", edit }, { "Transferir", "arrow-left-right", transfer }, { "Apagar", "trash-2", remove } }) { JMenuItem item = new JMenuItem((String) x[0], Icons.of((String) x[1], 16)); item.addActionListener(ev -> ((JButton) x[2]).doClick(0)); menu.add(item); }
        squad.setComponentPopupMenu(menu);
        squad.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ENTER"), "edit"); squad.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("DELETE"), "remove");
        squad.getActionMap().put("edit", press(edit)); squad.getActionMap().put("remove", press(remove));
        return Ui.orEmpty(squad, Ui.table(Ui.<JScrollPane>field(editor, "wi"), squad), Ui.empty("users", "Nenhum jogador aqui", "Use Novo jogador ou crie um aleatório."));
    }
    private static Action press(JButton button) { return new AbstractAction() { @Override public void actionPerformed(ActionEvent x) { button.doClick(0); } }; }
    private void group(int index) { Ui.click(Ui.field(editor, index == 0 ? "UO" : "UN")); sync(); }
    private List<?> players() { e.t t = editor.wI(); return t == null ? Collections.emptyList() : editor.wK() ? t.getJogadores() : t.getJuniores(); }
    private void random() {
        int before = players().size();
        // Among the juniors it looks for the new name in the main squad, and a match there stops it before the file is written.
        try { editor.Bb(); } catch (IllegalArgumentException | IndexOutOfBoundsException wrongRow) { if (players().size() == before) throw wrongRow; editor.wo(); }
    }
    /** Whoever was just created is the one selected. */
    private void added(Runnable action) {
        Set<Object> before = Collections.newSetFromMap(new IdentityHashMap<>()); before.addAll(players()); action.run();
        for (Object p : players()) if (!before.contains(p)) editor.a((e.g) p);
    }
    private void deletePlayer() {
        e.g player = editor.wL(); if (player == null) return;
        if (Shell.ask("Apagar " + player.getNome() + "?", "O jogador sai do " + editor.wI().getNome() + " e não dá para desfazer.", "trash-2", Theme.DANGER, "Apagar", "Cancelar") == 0) editor.wB();
    }

    // ------------------------------------------------------------------ what is on the screen

    /** The button does this and the screen shows the result. Brasfoot's own listener would run after ours. */
    private void act(JButton button, Runnable action) { for (ActionListener x : button.getActionListeners()) button.removeActionListener(x); button.addActionListener(x -> { action.run(); changed(); }); }
    private void changed() {
        sync(); countCountries(); fill();
        // A new team may not fit the filters in use.
        if (list.getSelectedIndex() < 0 && !(list.getSelectedValue() instanceof Hit) && search.getText().isEmpty() && best.n.cZ().contains(editor.wI())) { filling = true; countries.setSelectedIndex(0); show.setSelectedIndex(0); filling = false; fill(); }
    }
    /** Brasfoot changes its lists without telling the tables and forgets who is selected: this puts everything together again. */
    private void sync() {
        e.t team = editor.wI(); if (team == null) return; int at = best.n.cZ().indexOf(team); boolean juniors = !editor.wK(); e.g player = editor.wL();
        if (at >= 0 && editor.Vg.getSelectedRow() != at) { editor.Vg.setRowSelectionInterval(at, at); if (juniors) Ui.click(Ui.field(editor, "UN")); }
        List<?> all = players(); int row = all.indexOf(player); if (row < 0) row = Math.min(Math.max(0, squad.getSelectedRow()), all.size() - 1);
        filling = true; if (squad.getModel() instanceof d.ap) ((AbstractTableModel) squad.getModel()).fireTableDataChanged();
        editor.a(row < 0 ? null : (e.g) all.get(row)); if (row >= 0) { squad.setRowSelectionInterval(row, row); squad.scrollRectToVisible(squad.getCellRect(row, 0, true)); } filling = false;
        showTeam(team, all.size()); showPlayer();
    }
    private void showTeam(e.t team, int players) {
        boolean main = editor.wK(); int most = main ? FULL : FULL_JUNIORS, first = main ? team.getNumeroTitulares() : team.getNumeroTitularesJuniores(); groups.select(main ? 0 : 1);
        size.setText(players + " de " + most); size.setForeground(players >= most ? Theme.WARNING : Theme.MUTED); starters.setText(count(first, "titular", "titulares"));
        for (JButton x : new JButton[] { newPlayer, random }) { x.setEnabled(players < most); x.setToolTipText(players < most ? null : main ? "O elenco já está cheio" : "Os juniores já estão completos"); }
        crest.setIcon(crest(team, 56)); name.setText(team.getNome()); name.setToolTipText(team.getNome()); place.setIcon(Game.flag(team.getPais(), 18)); place.setIconTextGap(8); place.setText(country(team.getPais()) + (team.getPais() == 29 ? ", " + best.aq.rY[team.getEstado()] : ""));
        coach.setText(team.getTecnico()); coach.setToolTipText(team.getTecnico() + ", " + country(team.getTecNac())); ground.setText(team.getEstadio()); ground.setToolTipText(team.getEstadio()); seats.setText(Game.number(team.getCapacidade()) + " lugares"); level.setText(team.getNivel() + " de 25"); fame.setText(best.aq.pZ[team.getReputacao()]); file.setText(team.getFileRef()); file.setToolTipText("teams/" + team.getFileRef() + ".ban");
        int keepers = 0; for (Object p : team.getJogadores()) if (((e.g) p).getPosicao() == 0) keepers++; int others = Math.max(0, 11 - team.getJogadores().size() + keepers);
        missingRow.setVisible(keepers == 0 || others > 0); missing.setText("Ainda não entra no jogo: " + (others > 1 || keepers == 0 && others > 0 ? "faltam " : "falta ") + (keepers == 0 ? "1 goleiro" : "") + (keepers == 0 && others > 0 ? " e " : "") + (others > 0 ? count(others, "jogador de linha", "jogadores de linha") : "") + "."); colors.repaint();
        boolean any = false; String[] folders = { "camisas", "camisas2", "camisas3" }, fields = { "UR", "US", "UT" }, hints = { "Camisa 1", "Camisa 2", "Camisa 3" };
        for (int i = 0; i < 3; i++) { boolean has = new File(best.n.cK, "teams/" + folders[i] + "/" + team.getFileRef() + ".png").exists(); any |= has; kits[i].setVisible(has); kits[i].setToolTipText(hints[i]); if (has) kits[i].setIcon(Ui.fit(Ui.<JLabel>field(editor, fields[i]).getIcon(), 44)); }
        noKit.setVisible(!any); noKit.setToolTipText("Coloque a imagem " + team.getFileRef() + ".png na pasta teams/camisas");
    }
    private void showPlayer() {
        e.g p = editor.wL(); boolean some = p != null, main = editor.wK(); playerCards.show(playerDeck, some ? "player" : "empty"); edit.setEnabled(some); remove.setEnabled(some); transfer.setEnabled(some && main); transfer.setToolTipText(main ? "Mandar para outro time" : "Juniores não podem ser transferidos");
        if (!some) return;
        playerName.setText(p.getNome()); playerName.setToolTipText(p.getNome()); playerName.setIcon(Game.flag(p.getPais(), 20)); playerName.setIconTextGap(8); playerAbout.setText(best.aq.rH[p.getPosicao()] + ", lado " + best.aq.rL[p.getLado()].toLowerCase(Locale.ROOT) + ", " + p.getIdade() + " anos");
        star.setVisible(p.isEstrela()); world.setVisible(p.isTopMundial()); starter.setVisible(true); boolean plays = p.getStatus() == 1; starter.setText(plays ? "Titular" : "Reserva"); starter.setForeground(plays ? Theme.ACCENT : Theme.MUTED);
        style.setText(best.aq.qM[p.getCr1()] + " e " + best.aq.qM[p.getCr2()].toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ shared with the cards

    static JTextField search(JTextField field, String hint) {
        Ui.placeholder(Ui.input(field), hint); field.setText(""); field.putClientProperty("JTextField.leadingIcon", Icons.of("search", 15, Theme.MUTED)); field.putClientProperty("JTextField.showClearButton", true); return field;
    }
    static String country(int id) { return best.ac.valueOf("P" + id).getNome(); }
    /** The same few thousand names are compared after each key. */
    private static String simple(String s) { return SIMPLE.computeIfAbsent(s, Ui::simple); }
    private static String count(int n, String one, String many) { return Game.number(n) + " " + (n == 1 ? one : many); }
    static Icon crest(e.t team, int size) {
        return CRESTS.computeIfAbsent(team.getFileRef() + "|" + size, k -> {
            File picture = new File(best.n.cK, "teams/escudos/" + team.getFileRef() + ".png");
            try { if (picture.isFile()) return Ui.fit(new ImageIcon(ImageIO.read(picture)), size); } catch (java.io.IOException | RuntimeException broken) { /* Shown as a team without a crest. */ }
            return Icons.of("shield", size, Theme.FAINT);
        });
    }

    /** A team, or a player found by the search. */
    private static final class Row extends JPanel implements ListCellRenderer<Object> {
        private final JLabel picture = new JLabel(), name = Ui.text(""), note = Ui.size(Ui.muted(""), Theme.CAPTION, false), level = Ui.muted(""); private int hover = -1; private boolean chosen;
        Row() { super(new Flex(false, 10)); setOpaque(true); setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12)); add(Ui.width(Ui.center(picture), 26)); add(Ui.grow(Ui.col(1, name, note))); add(level); }
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
            chosen = selected; setBackground(selected ? Theme.SELECTED : hover == index ? Theme.RAISED : Theme.SURFACE); name.setFont(Theme.font(Theme.CONTROL, selected));
            if (value instanceof Hit) { Hit hit = (Hit) value; picture.setIcon(Game.flag(hit.player.getPais(), 20)); name.setText(hit.player.getNome()); note.setText(best.aq.rH[hit.player.getPosicao()] + (hit.junior ? " júnior do " : " do ") + hit.team.getNome()); level.setVisible(false); }
            else { e.t team = (e.t) value; picture.setIcon(crest(team, 26)); name.setText(team.getNome()); note.setText(country(team.getPais())); level.setText(String.valueOf(team.getNivel())); level.setVisible(true); }
            return this;
        }
        @Override protected void paintComponent(Graphics g) { super.paintComponent(g); if (chosen) { Graphics2D ink = Icons.smooth(g); ink.setColor(Theme.ACCENT); ink.fill(new RoundRectangle2D.Double(2, 6, 3, getHeight() - 12, 3, 3)); ink.dispose(); } }
    }
}
