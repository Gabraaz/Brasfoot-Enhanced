package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.text.DateFormat;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Browse every country, division and club in the career, inspect their squads, and negotiate transfers or loans. */
final class TeamScreens {
    private static final String[] POS_TIPS = { "Todos os jogadores", "Goleiros", "Laterais", "Zagueiros", "Meias", "Atacantes" };
    private static final String[] SKILL_NAMES = { "Gol", "Desarme", "Armação", "Finalização", "Velocidade", "Técnica", "Passe" };

    private TeamScreens() {}

    static void register() {
        Screens.add("a.iA", TeamScreens::teams);
    }

    private static void teams(JComponent s, View v) {
        best.ah own = Ui.field(s, "ul");
        boolean national = Boolean.TRUE.equals(Ui.<Boolean>field(s, "yp"));
        boolean skills = c.a.SR.isHabilidadeIndividual();

        JTable roster = Ui.field(s, "zj");
        JScrollPane rosterScroll = Ui.field(s, "ut");
        JTable career = Ui.field(s, "MU");
        JScrollPane careerScroll = Ui.field(s, "zg");

        JLabel crest = Ui.field(s, "Fq");
        JLabel clubName = Ui.field(s, "uu");
        JLabel coach = Ui.field(s, "MS");
        JLabel reputation = Ui.field(s, "MR");
        JLabel origin = Ui.field(s, "MQ");
        JLabel cash = Ui.field(s, "MP");
        JLabel nativeInfo = Ui.field(s, "MN");
        JProgressBar boardBar = Ui.field(s, "Hf");
        JProgressBar fansBar = Ui.field(s, "Ig");

        JButton calendar = Ui.field(s, "HR");
        JButton juniors = Ui.field(s, "HW");
        JButton trophies = Ui.field(s, "Ie");
        JButton history = Ui.field(s, "HY");
        JButton transfers = Ui.field(s, "Ic");
        JButton loan = Ui.field(s, "MJ");
        JButton buy = Ui.field(s, "FN");
        JButton close = Ui.field(s, "vm");

        // ------------------------------------------------------------------ club catalog (left column)

        List<CountryEntry> countries = new ArrayList<>();
        List<ClubRow> allClubs = new ArrayList<>();
        Map<best.ah, ClubRow> byClub = new IdentityHashMap<>();
        buildCatalog(s, countries, allClubs, byClub);

        JLabel clubsCount = Ui.size(Ui.muted(""), Theme.CAPTION, false);
        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar clube...");
        search.putClientProperty("JTextField.leadingIcon", Icons.of("search", 15, Theme.MUTED));
        search.putClientProperty("JTextField.showClearButton", Boolean.TRUE);

        JComboBox<CountryEntry> countryBox = Ui.input(new JComboBox<>(countries.toArray(new CountryEntry[0])));
        countryBox.setRenderer(new CountryRenderer());
        JComboBox<DivisionEntry> divisionBox = Ui.input(new JComboBox<>());
        JPanel pickers = Ui.col(8, countryBox, divisionBox);

        DefaultListModel<ClubRow> clubModel = new DefaultListModel<>();
        JList<ClubRow> clubList = new JList<>(clubModel);
        clubList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clubList.setBackground(Theme.SURFACE);
        clubList.setOpaque(true);
        clubList.setFixedCellHeight(40);
        int[] hoveredClub = { -1 };
        boolean[] searchMode = { false };
        clubList.setCellRenderer(new ClubCell(own, hoveredClub, searchMode));
        MouseAdapter clubHover = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent evt) {
                int idx = clubList.locationToIndex(evt.getPoint());
                Rectangle cell = idx >= 0 ? clubList.getCellBounds(idx, idx) : null;
                if (cell == null || !cell.contains(evt.getPoint())) idx = -1;
                if (idx != hoveredClub[0]) {
                    int prev = hoveredClub[0];
                    hoveredClub[0] = idx;
                    if (prev >= 0 && prev < clubModel.getSize()) clubList.repaint(clubList.getCellBounds(prev, prev));
                    if (idx >= 0 && idx < clubModel.getSize()) clubList.repaint(clubList.getCellBounds(idx, idx));
                }
                if (idx >= 0 && idx < clubModel.getSize()) {
                    ClubRow item = clubModel.getElementAt(idx);
                    String tip = item.club.getNome() + " (" + item.place + ")";
                    if (!Objects.equals(tip, clubList.getToolTipText())) clubList.setToolTipText(tip);
                } else if (clubList.getToolTipText() != null) {
                    clubList.setToolTipText(null);
                }
            }
            @Override public void mouseExited(MouseEvent evt) {
                int prev = hoveredClub[0];
                hoveredClub[0] = -1;
                if (prev >= 0 && prev < clubModel.getSize()) clubList.repaint(clubList.getCellBounds(prev, prev));
            }
        };
        clubList.addMouseMotionListener(clubHover);
        clubList.addMouseListener(clubHover);

        CardLayout clubDeckLayout = new CardLayout();
        JPanel clubDeck = Ui.panel(clubDeckLayout);
        clubDeck.add(Ui.scroll(clubList), "list");
        clubDeck.add(Ui.empty("search", "Nenhum clube encontrado", "Tente outro nome ou limpe a busca."), "empty");

        // ------------------------------------------------------------------ squad table (center column)

        configureRoster(roster, skills);
        JLabel squadCount = Ui.muted("");
        Ui.icon(squadCount, "users", 15);
        squadCount.setToolTipText("Jogadores no elenco");

        int[] posFilter = { -1 };
        Runnable[] syncPlayerRef = new Runnable[1];
        Runnable[] syncClubRef = new Runnable[1];

        Runnable applyPosFilter = () -> {
            if (roster.getRowSorter() instanceof TableRowSorter) {
                @SuppressWarnings("unchecked")
                TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) roster.getRowSorter();
                int wanted = posFilter[0];
                sorter.setRowFilter(wanted < 0 ? null : new RowFilter<TableModel, Integer>() {
                    @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) {
                        Object val = row.getValue(0);
                        return !(val instanceof best.F) || ((best.F) val).getPosicao() == wanted;
                    }
                });
            }
            if (roster.getRowCount() > 0 && roster.getSelectedRow() < 0) {
                roster.setRowSelectionInterval(0, 0);
                roster.scrollRectToVisible(roster.getCellRect(0, 0, true));
            }
            if (syncClubRef[0] != null) syncClubRef[0].run();
            if (syncPlayerRef[0] != null) syncPlayerRef[0].run();
        };

        Ui.Tabs posTabs = Ui.choices(0, idx -> {
            posFilter[0] = idx - 1;
            applyPosFilter.run();
        }, "Todos", "G", "L", "Z", "M", "A");
        Component[] posButtons = posTabs.getComponents();
        for (int idx = 0; idx < posButtons.length && idx < POS_TIPS.length; idx++) {
            if (posButtons[idx] instanceof JComponent) ((JComponent) posButtons[idx]).setToolTipText(POS_TIPS[idx]);
        }

        JComponent rosterArea = Ui.orEmpty(roster, Ui.table(rosterScroll, roster),
            Ui.empty("users", "Nenhum jogador nesta posição", "Escolha outra posição ou volte para Todos."));
        JPanel center = Ui.sheet(Ui.row(12, Ui.heading("Elenco"), squadCount, Ui.fill(), posTabs), rosterArea);

        // ------------------------------------------------------------------ club card (right top)

        JLabel colorBar = new JLabel();
        crest.setText("");
        Ui.center(crest);
        Ui.width(Ui.height(crest, 48), 48);
        Ui.size(Ui.heading(clubName), Theme.SECTION, true);
        JLabel ownChip = Ui.chip("Seu clube", Theme.ACCENT);
        Ui.muted(origin);
        Ui.muted(reputation);

        Ui.strong(coach);
        coach.setHorizontalTextPosition(SwingConstants.LEADING);
        coach.setIconTextGap(4);
        coach.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent evt) {
                best.ah club = Ui.field(s, "uk");
                if (club != null && club.ka() != null) coach.setForeground(Theme.ACCENT);
            }
            @Override public void mouseExited(MouseEvent evt) {
                coach.setForeground(Theme.TEXT);
            }
        });

        JLabel stadiumVal = Ui.strong("-");
        JLabel squadVal = Ui.strong("-");
        JLabel extraMoneyLabel = Ui.muted("Folha salarial");
        JLabel extraMoneyVal = Ui.strong("-");

        JLabel boardPct = Ui.size(Ui.strong("0%"), Theme.CAPTION, true);
        JLabel fansPct = Ui.size(Ui.strong("0%"), Theme.CAPTION, true);
        Ui.meter(boardBar);
        Ui.meter(fansBar);
        Runnable syncMeters = () -> {
            int bv = boardBar.getValue();
            int fv = fansBar.getValue();
            boardPct.setText(bv + "%");
            fansPct.setText(fv + "%");
            boardBar.setForeground(Ui.level(bv));
            fansBar.setForeground(Ui.level(fv));
        };
        boardBar.addChangeListener(evt -> syncMeters.run());
        fansBar.addChangeListener(evt -> syncMeters.run());
        JPanel trustRow = Ui.grid(2, 14, 0,
            Ui.col(5, Ui.row(6, Ui.size(Ui.muted("Diretoria"), Theme.CAPTION, false), Ui.fill(), boardPct), boardBar),
            Ui.col(5, Ui.row(6, Ui.size(Ui.muted("Torcida"), Theme.CAPTION, false), Ui.fill(), fansPct), fansBar));

        JButton calBtn = clubLink(calendar, "Calendário", "calendar-days", "Calendário do clube");
        JButton junBtn = clubLink(juniors, "Juniores", "sprout", "Academia de juniores");
        JButton troBtn = clubLink(trophies, "Troféus", "trophy", "Galeria de troféus");
        JButton hisBtn = clubLink(history, "Retrospecto", "chart-column", "Retrospecto do clube");
        JButton traBtn = clubLink(transfers, "Transferências", "arrow-left-right", "Transferências do clube");

        JPanel clubFacts = Ui.col(6,
            Ui.pair("Técnico", coach),
            Ui.pair("Estádio", stadiumVal),
            Ui.pair("Valor do elenco", squadVal),
            Ui.row(12, extraMoneyLabel, Ui.fill(), extraMoneyVal));
        JPanel clubHead = Ui.row(10, colorBar, crest, Ui.grow(Ui.col(3,
            Ui.row(8, Ui.grow(clubName), ownChip),
            Ui.row(6, origin, Ui.muted("·"), reputation))));
        JPanel clubActions = Ui.col(6, Ui.grid(3, 6, 0, calBtn, junBtn, troBtn), Ui.grid(2, 6, 0, hisBtn, traBtn));
        Ui.Card clubCard = Ui.card(12, clubHead, Ui.line(), clubFacts, trustRow, clubActions);

        // ------------------------------------------------------------------ selected player card (right bottom)

        JLabel playerName = Ui.size(Ui.heading(""), Theme.HEADING, true);
        JLabel starBadge = Ui.width(new JLabel(), 16);
        JLabel playerForce = Ui.color(Ui.size(Ui.heading(""), Theme.SECTION, true), Theme.ACCENT);
        playerForce.setToolTipText("Força");
        playerForce.setVisible(!skills);
        JLabel playerAbout = Ui.muted("");

        JLabel saleChip = Ui.chip("À venda", Theme.ACCENT);
        JLabel loanChip = Ui.chip("Empréstimo", Theme.INFO);
        JLabel loanedChip = Ui.chip("Emprestado", Theme.WARNING);
        JLabel injuryChip = Ui.chip("", Theme.DANGER);
        JPanel chipsRow = Ui.row(6, saleChip, loanChip, loanedChip);
        JPanel injuryRow = Ui.row(0, injuryChip);

        JButton fullStatsBtn = Ui.iconButton(new JButton(), "chart-column", "Ver estatísticas completas (duplo clique)");
        fullStatsBtn.addActionListener(evt -> {
            best.F picked = selectedPlayer(roster);
            if (picked != null) best.S.a(picked, null);
        });

        JLabel[] skillVals = new JLabel[SKILL_NAMES.length];
        JPanel skillsGrid = null;
        if (skills) {
            skillsGrid = Ui.grid(4, 10, 8);
            for (int idx = 0; idx < SKILL_NAMES.length; idx++) {
                skillVals[idx] = Ui.strong("-");
                skillsGrid.add(Ui.stat(SKILL_NAMES[idx], skillVals[idx]));
            }
        }

        JLabel passVal = Ui.strong("-");
        JLabel wageVal = Ui.strong("-");
        JLabel styleVal = Ui.strong("-");
        JLabel gamesVal = Ui.strong("-");
        JLabel goalsVal = Ui.strong("-");
        JLabel assistsVal = Ui.strong("-");
        JLabel ratingVal = Ui.strong("-");
        JPanel info = Ui.col(10,
            skillsGrid,
            skills ? Ui.line() : null,
            Ui.col(6, Ui.pair("Valor do passe", passVal), Ui.pair("Salário", wageVal), Ui.pair("Estilo", styleVal)),
            Ui.line(),
            Ui.grid(4, 8, 0,
                Ui.stat("Jogos", gamesVal),
                Ui.stat("Gols", goalsVal),
                Ui.stat("Assist.", assistsVal),
                Ui.stat("Nota", ratingVal)));

        configureCareer(career);
        JComponent careerHolder = Ui.table(careerScroll, career);
        JLabel disciplineVal = Ui.size(Ui.muted(""), Theme.CAPTION, false);
        Icon buyIcon = Icons.of("tag", 17);
        Icon offerIcon = Icons.of("handshake", 17);
        Ui.secondary(loan, "Empréstimo", "repeat");
        Ui.primary(buy, "Fazer proposta", "handshake");
        loan.setMargin(new Insets(4, 8, 4, 8));
        buy.setMargin(new Insets(4, 8, 4, 8));
        Ui.height(loan, 38);
        Ui.height(buy, 38);

        JPanel playerFilled = Ui.col(10,
            Ui.col(3, Ui.row(8, Ui.grow(Ui.row(6, playerName, starBadge)), playerForce), playerAbout),
            chipsRow,
            injuryRow,
            info,
            Ui.line(),
            Ui.row(8, Ui.heading("Carreira"), Ui.fill(), disciplineVal, fullStatsBtn),
            Ui.grow(Ui.height(careerHolder, 168)));

        CardLayout playerCardLayout = new CardLayout();
        JPanel playerSwitch = Ui.panel(playerCardLayout);
        playerSwitch.add(playerFilled, "player");
        playerSwitch.add(Ui.empty("user", "Nenhum jogador selecionado", "Escolha um jogador na tabela para ver detalhes e negociar."), "empty");
        Ui.Card playerCard = Ui.grow(Ui.card(0, Ui.grow(playerSwitch)));

        // ------------------------------------------------------------------ header actions (cash + jump to own club)

        JLabel cashLabel = Ui.muted("Seu caixa");
        Ui.icon(cashLabel, "wallet", 16);
        Ui.strong(cash);
        cash.setIcon(null);
        JPanel cashBox = Ui.row(8, cashLabel, cash);
        cashBox.setToolTipText("Dinheiro disponível no seu clube");
        cashBox.setVisible(!national && cash.isVisible());

        JButton myClubBtn = Ui.quiet(new JButton(), "Meu clube", "house");
        myClubBtn.setToolTipText("Voltar para o seu clube");
        myClubBtn.setVisible(!national && own != null);

        // ------------------------------------------------------------------ state synchronization

        boolean[] syncingActions = { false };
        Runnable syncActions = () -> {
            if (syncingActions[0]) return;
            syncingActions[0] = true;
            try {
                best.ah club = Ui.field(s, "uk");
                best.F player = selectedPlayer(roster);
                boolean mine = club == own;
                boolean loaned = player != null && Boolean.TRUE.equals(player.gl());
                boolean forSale = player != null && Boolean.TRUE.equals(player.ft());
                boolean forLoan = player != null && Boolean.TRUE.equals(player.fz());
                boolean canBuy = player != null && !mine && !national && !loaned;
                boolean canLoan = canBuy && forLoan;

                // Native sG() disables FN when the player is not transfer-listed; keep FN active for any eligible offer.
                String buyText = forSale ? "Comprar" : "Fazer proposta";
                if (!buyText.equals(buy.getText())) buy.setText(buyText);
                Icon wantIcon = forSale ? buyIcon : offerIcon;
                if (buy.getIcon() != wantIcon) buy.setIcon(wantIcon);
                if (buy.isEnabled() != canBuy) buy.setEnabled(canBuy);
                buy.setToolTipText(canBuy ? null
                    : player == null ? "Escolha um jogador na lista"
                    : national ? "Não é possível negociar pela seleção"
                    : mine ? "Este jogador já é do seu clube"
                    : "Jogador emprestado não pode ser negociado");

                if (loan.isEnabled() != canLoan) loan.setEnabled(canLoan);
                loan.setToolTipText(canLoan ? null
                    : player == null ? "Escolha um jogador na lista"
                    : national ? "Não é possível pedir empréstimo pela seleção"
                    : mine ? "Este jogador já é do seu clube"
                    : loaned ? "Jogador já está emprestado"
                    : "Não está disponível para empréstimo");
            } finally {
                syncingActions[0] = false;
            }
        };

        Runnable syncPlayer = () -> {
            best.F player = selectedPlayer(roster);
            if (player == null) {
                playerCardLayout.show(playerSwitch, "empty");
                fullStatsBtn.setEnabled(false);
                syncActions.run();
                return;
            }
            playerCardLayout.show(playerSwitch, "player");
            fullStatsBtn.setEnabled(true);

            playerName.setText(player.getNome());
            playerName.setIcon(Game.flag(player.getPais(), 22));
            playerName.setToolTipText(player.getNome());
            if (Boolean.TRUE.equals(player.gm())) {
                starBadge.setIcon(Icons.star(14, Theme.DANGER));
                starBadge.setToolTipText("Top mundial");
                starBadge.setVisible(true);
            } else if (Boolean.TRUE.equals(player.ff())) {
                starBadge.setIcon(Icons.star(14, Theme.WARNING));
                starBadge.setToolTipText("Estrela");
                starBadge.setVisible(true);
            } else {
                starBadge.setVisible(false);
            }
            if (!skills) playerForce.setText(Integer.toString(player.fi()));
            playerAbout.setText(Game.about(player));

            boolean forSale = Boolean.TRUE.equals(player.ft());
            boolean forLoan = Boolean.TRUE.equals(player.fz());
            boolean loaned = Boolean.TRUE.equals(player.gl());
            boolean hurt = player.fP() && player.fo() > 0L;
            saleChip.setVisible(forSale);
            loanChip.setVisible(forLoan);
            loanedChip.setVisible(loaned);
            chipsRow.setVisible(forSale || forLoan || loaned);
            if (hurt) {
                injuryChip.setText("Lesão até " + DateFormat.getDateInstance().format(player.fo()));
                injuryRow.setVisible(true);
            } else {
                injuryRow.setVisible(false);
            }

            if (skills) {
                int[] values = { player.gK(), player.gN(), player.gO(), player.gP(), player.gJ(), player.gL(), player.gM() };
                for (int idx = 0; idx < values.length; idx++) {
                    skillVals[idx].setText(Integer.toString(values[idx]));
                    skillVals[idx].setForeground(values[idx] >= 70 ? Theme.ACCENT : values[idx] >= 45 ? Theme.TEXT : Theme.MUTED);
                }
            }

            passVal.setText(Game.money(player.fk()));
            wageVal.setText(Game.money(player.fj()));
            String style = characteristic(player.getCr1()) + " / " + characteristic(player.getCr2());
            styleVal.setText(style);
            styleVal.setToolTipText(style);

            int[] totals = player.gw();
            gamesVal.setText(Integer.toString(totals[0]));
            goalsVal.setText(Integer.toString(totals[1]));
            assistsVal.setText(Integer.toString(totals[5]));
            String avg = player.gx();
            ratingVal.setText(avg == null || avg.trim().isEmpty() || "--".equals(avg) ? "-" : avg);
            disciplineVal.setText(totals[4] == 0 ? "" : totals[4] == 1 ? "1 contusão" : totals[4] + " contusões");

            syncActions.run();
        };
        syncPlayerRef[0] = syncPlayer;

        Runnable syncClub = () -> {
            best.ah club = Ui.field(s, "uk");
            if (club == null) return;
            Color primaryColor = club.kB() != null ? club.kB() : Theme.ACCENT;
            Color secondaryColor = club.kC() != null ? club.kC() : Theme.LINE;
            colorBar.setIcon(Icons.bar(primaryColor, secondaryColor));
            crest.setIcon(Game.crest(club, 48));
            clubName.setToolTipText(club.getNome());
            ownChip.setVisible(club == own);
            origin.setIcon(Game.flag(club.getPais(), 16));
            origin.setToolTipText(origin.getText());
            myClubBtn.setEnabled(club != own);

            best.al manager = club.ka();
            if (manager != null) {
                coach.setIcon(Icons.of("chevron-right", 14, Theme.MUTED));
                coach.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                coach.setToolTipText(manager.dS() + " (clique para ver perfil e ranking)");
                trustRow.setVisible(true);
            } else {
                coach.setIcon(null);
                coach.setCursor(Cursor.getDefaultCursor());
                coach.setToolTipText(null);
                trustRow.setVisible(false);
            }
            syncMeters.run();

            best.v stadium = club.ev();
            if (stadium != null && stadium.dS() != null && !stadium.dS().trim().isEmpty()) {
                int cap = stadium.dW();
                String capText = String.format(Locale.GERMANY, "%,d", cap);
                stadiumVal.setText(cap > 0 ? stadium.dS() + " · " + capText : stadium.dS());
                stadiumVal.setToolTipText(cap > 0 ? stadium.dS() + " (" + capText + " lugares)" : stadium.dS());
            } else {
                stadiumVal.setText("-");
                stadiumVal.setToolTipText(null);
            }

            long totalPass = 0L;
            long totalWage = 0L;
            List<?> players = club.kc();
            for (Object item : players) {
                best.F pl = (best.F) item;
                totalPass += pl.fk();
                totalWage += pl.fj();
            }
            squadVal.setText(Game.shortMoney(totalPass));
            squadVal.setToolTipText(Game.money(totalPass));

            if (Boolean.TRUE.equals(club.jZ()) && !national) {
                extraMoneyLabel.setText("Dinheiro em caixa");
                extraMoneyVal.setText(Game.shortMoney(club.kb()));
                extraMoneyVal.setToolTipText(Game.money(club.kb()));
            } else {
                extraMoneyLabel.setText("Folha salarial");
                extraMoneyVal.setText(Game.shortMoney(totalWage));
                extraMoneyVal.setToolTipText(Game.money(totalWage));
            }

            int total = players.size();
            int shown = roster.getRowCount();
            squadCount.setText(posFilter[0] >= 0 ? shown + " de " + total : total == 1 ? "1 jogador" : total + " jogadores");
        };
        syncClubRef[0] = syncClub;

        // ------------------------------------------------------------------ club navigation wiring

        boolean[] updatingCatalog = { false };

        Consumer<ClubRow> showPlace = row -> {
            updatingCatalog[0] = true;
            try {
                countryBox.setSelectedItem(row.country);
                divisionBox.removeAllItems();
                for (DivisionEntry div : row.country.divisions) divisionBox.addItem(div);
                divisionBox.setSelectedItem(row.division);
                divisionBox.setVisible(row.country.divisions.size() > 1);
            } finally {
                updatingCatalog[0] = false;
            }
        };

        Runnable fillClubList = () -> {
            updatingCatalog[0] = true;
            try {
                String query = Ui.simple(search.getText());
                boolean searching = !query.isEmpty();
                searchMode[0] = searching;
                pickers.setVisible(!searching);
                clubList.setFixedCellHeight(searching ? 48 : 40);

                clubModel.clear();
                best.ah current = Ui.field(s, "uk");
                int matchIdx = -1;
                if (searching) {
                    for (ClubRow row : allClubs) {
                        if (row.key.contains(query)) {
                            if (row.club == current) matchIdx = clubModel.getSize();
                            clubModel.addElement(row);
                        }
                    }
                    int found = clubModel.getSize();
                    clubsCount.setText(found == 1 ? "1 encontrado" : found + " encontrados");
                } else {
                    DivisionEntry div = (DivisionEntry) divisionBox.getSelectedItem();
                    if (div != null) {
                        for (ClubRow row : div.rows) {
                            if (row.club == current) matchIdx = clubModel.getSize();
                            clubModel.addElement(row);
                        }
                    }
                    int count = clubModel.getSize();
                    clubsCount.setText(count == 1 ? "1 clube" : count + " clubes");
                }

                clubDeckLayout.show(clubDeck, clubModel.isEmpty() ? "empty" : "list");
                if (matchIdx >= 0) {
                    clubList.setSelectedIndex(matchIdx);
                    clubList.ensureIndexIsVisible(matchIdx);
                } else {
                    clubList.clearSelection();
                }
            } finally {
                updatingCatalog[0] = false;
            }
        };

        Runnable fillDivisions = () -> {
            updatingCatalog[0] = true;
            try {
                divisionBox.removeAllItems();
                CountryEntry country = (CountryEntry) countryBox.getSelectedItem();
                if (country != null) {
                    for (DivisionEntry div : country.divisions) divisionBox.addItem(div);
                    best.ah current = Ui.field(s, "uk");
                    ClubRow curRow = byClub.get(current);
                    if (curRow != null && curRow.country == country) divisionBox.setSelectedItem(curRow.division);
                    divisionBox.setVisible(country.divisions.size() > 1);
                } else {
                    divisionBox.setVisible(false);
                }
            } finally {
                updatingCatalog[0] = false;
            }
            fillClubList.run();
        };

        boolean[] reindexing = { false };
        Consumer<best.ah> openClub = target -> {
            if (target == null) return;
            best.ah currentClub = Ui.field(s, "uk");
            if (target != currentClub) {
                reindexing[0] = true;
                try {
                    Ui.call(s, "F", target);
                    // Native mK() sorts uK after fireTableDataChanged(); fire again so the RowSorter sees the sorted list.
                    if (roster.getModel() instanceof AbstractTableModel) {
                        ((AbstractTableModel) roster.getModel()).fireTableDataChanged();
                    }
                    if (roster.getRowCount() > 0) {
                        roster.setRowSelectionInterval(0, 0);
                        roster.scrollRectToVisible(roster.getCellRect(0, 0, true));
                        Object top = roster.getModel().getValueAt(roster.convertRowIndexToModel(0), 0);
                        if (top instanceof best.F) Ui.call(s, "s", top);
                    }
                } finally {
                    reindexing[0] = false;
                }
            }
            syncClub.run();
            syncPlayer.run();
        };

        Consumer<best.ah> jumpToClub = target -> {
            if (target == null) return;
            if (!search.getText().isEmpty()) search.setText("");
            ClubRow row = byClub.get(target);
            if (row != null) showPlace.accept(row);
            openClub.accept(target);
            fillClubList.run();
        };

        countryBox.addActionListener(evt -> { if (!updatingCatalog[0]) fillDivisions.run(); });
        divisionBox.addActionListener(evt -> { if (!updatingCatalog[0]) fillClubList.run(); });
        clubList.addListSelectionListener(evt -> {
            if (updatingCatalog[0] || evt.getValueIsAdjusting()) return;
            ClubRow chosen = clubList.getSelectedValue();
            if (chosen != null) openClub.accept(chosen.club);
        });
        Ui.typed(search, () -> {
            if (search.getText().trim().isEmpty()) {
                ClubRow cur = byClub.get(Ui.<best.ah>field(s, "uk"));
                if (cur != null) showPlace.accept(cur);
            }
            fillClubList.run();
        });
        search.addActionListener(evt -> {
            if (!clubModel.isEmpty()) {
                clubList.setSelectedIndex(0);
                clubList.ensureIndexIsVisible(0);
                openClub.accept(clubModel.getElementAt(0).club);
            }
        });
        myClubBtn.addActionListener(evt -> jumpToClub.accept(own));

        // ------------------------------------------------------------------ native change listeners

        buy.addPropertyChangeListener(evt -> {
            if ("enabled".equals(evt.getPropertyName()) || "text".equals(evt.getPropertyName())) syncActions.run();
        });
        loan.addPropertyChangeListener("enabled", evt -> syncActions.run());
        nativeInfo.addPropertyChangeListener("text", evt -> syncPlayer.run());
        cash.addPropertyChangeListener("text", evt -> syncClub.run());
        roster.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) SwingUtilities.invokeLater(syncPlayer);
        });
        roster.getModel().addTableModelListener(evt -> {
            if (reindexing[0]) return;
            SwingUtilities.invokeLater(() -> {
                reindexing[0] = true;
                try {
                    if (roster.getModel() instanceof AbstractTableModel) {
                        ((AbstractTableModel) roster.getModel()).fireTableDataChanged();
                    }
                    int sel = roster.getSelectedRow();
                    if (sel < 0 && roster.getRowCount() > 0) {
                        roster.setRowSelectionInterval(0, 0);
                        sel = 0;
                    }
                    if (sel >= 0 && sel < roster.getRowCount()) {
                        Object val = roster.getModel().getValueAt(roster.convertRowIndexToModel(sel), 0);
                        best.F curPlayer = Ui.field(s, "yK");
                        if (val instanceof best.F && val != curPlayer) Ui.call(s, "s", val);
                    }
                } finally {
                    reindexing[0] = false;
                }
                syncClub.run();
                syncPlayer.run();
            });
        });

        // ------------------------------------------------------------------ page assembly

        JPanel left = Ui.sheet(
            Ui.col(10, Ui.row(8, Ui.heading("Clubes"), Ui.fill(), clubsCount), search, pickers),
            Ui.col(0, Ui.line(), Ui.grow(clubDeck)));
        JPanel right = Ui.col(12, Ui.grow(Ui.scrollColumn(Ui.col(14, clubCard, playerCard))), Ui.grid(2, 8, 0, loan, buy));

        boolean[] wideFlag = { true };
        JPanel body = new JPanel(new Flex(false, 16)) {
            @Override public void doLayout() {
                boolean wide = getWidth() >= 1500;
                if (wide != wideFlag[0] || left.getClientProperty(Flex.WIDTH) == null) {
                    wideFlag[0] = wide;
                    Ui.width(left, wide ? 290 : 248);
                    Ui.width(right, wide ? 376 : 352);
                }
                super.doLayout();
            }
        };
        body.setOpaque(false);
        body.add(Ui.align(left, "fill"));
        body.add(Ui.grow(Ui.align(center, "fill")));
        body.add(Ui.align(right, "fill"));

        v.page("Times").close(close).actions(cashBox, myClubBtn).focus(search).body(body);

        // Initial selection sync for the club passed to iA's constructor.
        best.ah initial = Ui.field(s, "uk");
        ClubRow startRow = byClub.get(initial);
        if (startRow != null) { showPlace.accept(startRow); fillClubList.run(); } else fillDivisions.run();
        syncClub.run();
        syncPlayer.run();
    }

    // ------------------------------------------------------------------ table configuration

    private static void configureRoster(JTable roster, boolean skills) {
        // Use indices 0, 1, 2 because native b.U swaps the column headers of 0 and 1 in individual-skills mode.
        if (!skills) {
            Tables.layout(roster)
                .fixed(0, "Pos.", 46, "Posição")
                .fixed(1, "", 38, "Contusão e cartões")
                .fixed(2, "País", 80, "Nacionalidade").left().above(760)
                .grow("Nome", "Nome", 180, null)
                .fixed("L", "Lado", 48, "Lado preferido: direito ou esquerdo").above(660)
                .fixed("F", "Força", 58, "Força")
                .fixed("Salário", "Salário", 78, "Salário").above(700)
                .fixed("Valor", "Valor", 78, "Valor do passe")
                .fixed("Car.", "Estilo", 82, "Características do jogador").above(880)
                .fixed("GC", "Gols", 54, "Gols na carreira").above(820)
                .fixed("A", "Assist.", 58, "Assistências na temporada").above(940)
                .fixed("Idade", "Idade", 52, "Idade")
                .fixed("V", "Venda", 54, "À venda")
                .fixed("E", "Empr.", 54, "Disponível para empréstimo")
                .apply();
        } else {
            Tables.layout(roster)
                .fixed(0, "Pos.", 44, "Posição")
                .fixed(1, "", 36, "Contusão e cartões")
                .fixed(2, "País", 78, "Nacionalidade").left().above(1040)
                .grow("Nome", "Nome", 160, null)
                .fixed("L", "Lado", 44, "Lado preferido: direito ou esquerdo").above(920)
                .fixed("Gol", "Gol", 38, "Habilidade no gol")
                .fixed("Des", "Des", 38, "Desarme")
                .fixed("Arm", "Arm", 38, "Armação")
                .fixed("Fin", "Fin", 38, "Finalização")
                .fixed("Vel", "Vel", 38, "Velocidade")
                .fixed("Tec", "Tec", 38, "Técnica")
                .fixed("Pas", "Pas", 38, "Passe")
                .fixed("Salário", "Salário", 74, "Salário").above(860)
                .fixed("Valor", "Valor", 74, "Valor do passe")
                .fixed("Car.", "Estilo", 78, "Características do jogador").above(1120)
                .fixed("GC", "Gols", 50, "Gols na carreira").above(980)
                .fixed("A", "Assist.", 54, "Assistências na temporada").above(1160)
                .fixed("Idade", "Idade", 48, "Idade")
                .fixed("V", "Venda", 48, "À venda").above(680)
                .fixed("E", "Empr.", 48, "Disponível para empréstimo").above(740)
                .apply();
        }

        if (roster.getRowSorter() instanceof TableRowSorter) {
            TableRowSorter<?> sorter = (TableRowSorter<?>) roster.getRowSorter();
            int saleCol = skills ? 18 : 12;
            int loanCol = skills ? 19 : 13;
            int styleCol = skills ? 14 : 8;
            sorter.setSortable(1, false);
            sorter.setSortable(styleCol, false);
            sorter.setComparator(saleCol, (Comparator<best.F>) (leftPl, rightPl) -> Boolean.compare(
                leftPl == null || !Boolean.TRUE.equals(leftPl.ft()), rightPl == null || !Boolean.TRUE.equals(rightPl.ft())));
            sorter.setComparator(loanCol, (Comparator<best.F>) (leftPl, rightPl) -> Boolean.compare(
                leftPl == null || !Boolean.TRUE.equals(leftPl.fz()), rightPl == null || !Boolean.TRUE.equals(rightPl.fz())));
        }
    }

    private static void configureCareer(JTable career) {
        Tables.rows(career, Tables.COMPACT);
        Tables.layout(career)
            .fixed("Ano", "Ano", 42, "Temporada")
            .grow("Time", "Clube", 100, null)
            .fixed("J", "J", 29, "Jogos")
            .fixed("G", "G", 27, "Gols")
            .fixed("CA", "CA", 27, "Cartões amarelos").above(330)
            .fixed("CV", "CV", 27, "Cartões vermelhos").above(330)
            .fixed("Ct.", "Ct", 30, "Contusões").above(450)
            .fixed("A", "A", 27, "Assistências")
            .fixed("NM", "Nota", 40, "Nota média").above(290)
            .apply();
    }

    // ------------------------------------------------------------------ helpers

    private static JButton clubLink(JButton btn, String text, String icon, String tip) {
        Ui.compact(Ui.quiet(btn, text, icon));
        btn.setFont(Theme.font(Theme.CAPTION, true));
        btn.setIcon(Icons.of(icon, 15));
        btn.setIconTextGap(5);
        btn.setMargin(new Insets(5, 2, 5, 2));
        btn.setToolTipText(tip);
        return Ui.height(btn, 30);
    }

    private static best.F selectedPlayer(JTable roster) {
        int row = roster.getSelectedRow();
        if (row >= 0 && row < roster.getRowCount()) {
            Object val = roster.getModel().getValueAt(roster.convertRowIndexToModel(row), 0);
            if (val instanceof best.F) return (best.F) val;
        }
        return null;
    }

    private static String characteristic(int idx) {
        if (idx < 0 || idx >= best.aq.qM.length) return "-";
        String raw = best.aq.qM[idx];
        return "Defesa Penalty".equals(raw) ? "Defesa de pênalti" : raw;
    }

    private static void buildCatalog(JComponent s, List<CountryEntry> countries, List<ClubRow> allClubs, Map<best.ah, ClubRow> byClub) {
        Comparator<best.ah> byName = Comparator.comparing(club -> Ui.simple(club.getNome()));
        List<?> nativeCountries = c.a.SR.N();
        for (Object obj : nativeCountries) {
            best.Z country = (best.Z) obj;
            List<DivisionEntry> divs = new ArrayList<>();
            CountryEntry entry = new CountryEntry(country.jp(), country.jc(), divs);
            for (Object divObj : country.eb()) {
                f.B league = (f.B) divObj;
                List<?> rawClubs = league.yi().yK();
                if (rawClubs.isEmpty()) continue;
                List<best.ah> sorted = new ArrayList<>();
                for (Object clubObj : rawClubs) sorted.add((best.ah) clubObj);
                sorted.sort(byName);
                DivisionEntry divEntry = new DivisionEntry(league.getNome());
                for (best.ah club : sorted) {
                    ClubRow row = new ClubRow(club, Ui.simple(club.getNome()), country.jp() + " · " + league.getNome(), entry, divEntry);
                    divEntry.rows.add(row);
                    if (!byClub.containsKey(club)) {
                        byClub.put(club, row);
                        allClubs.add(row);
                    }
                }
                divs.add(divEntry);
            }
            if (!country.ek().isEmpty()) {
                List<best.ah> sorted = new ArrayList<>();
                for (Object clubObj : country.ek()) sorted.add((best.ah) clubObj);
                sorted.sort(byName);
                DivisionEntry regEntry = new DivisionEntry("Regionais");
                for (best.ah club : sorted) {
                    ClubRow row = new ClubRow(club, Ui.simple(club.getNome()), country.jp() + " · Regionais", entry, regEntry);
                    regEntry.rows.add(row);
                    if (!byClub.containsKey(club)) {
                        byClub.put(club, row);
                        allClubs.add(row);
                    }
                }
                divs.add(regEntry);
            }
            if (!divs.isEmpty()) countries.add(entry);
        }

        List<?> intlRaw = Ui.field(s, "um");
        if (intlRaw != null && !intlRaw.isEmpty()) {
            List<best.ah> sorted = new ArrayList<>();
            for (Object clubObj : intlRaw) sorted.add((best.ah) clubObj);
            sorted.sort(byName);
            List<DivisionEntry> divs = new ArrayList<>();
            CountryEntry intlCountry = new CountryEntry("Internacionais", -1, divs);
            DivisionEntry intlDiv = new DivisionEntry("Internacionais");
            for (best.ah club : sorted) {
                ClubRow row = new ClubRow(club, Ui.simple(club.getNome()), "Internacionais", intlCountry, intlDiv);
                intlDiv.rows.add(row);
                if (!byClub.containsKey(club)) {
                    byClub.put(club, row);
                    allClubs.add(row);
                }
            }
            divs.add(intlDiv);
            countries.add(intlCountry);
        }
        allClubs.sort(Comparator.comparing(row -> row.key));
    }

    // ------------------------------------------------------------------ catalog models & renderers

    private static final class CountryEntry {
        final String name;
        final int countryId;
        final List<DivisionEntry> divisions;

        CountryEntry(String name, int countryId, List<DivisionEntry> divisions) {
            this.name = name;
            this.countryId = countryId;
            this.divisions = divisions;
        }

        @Override public String toString() { return name; }
    }

    private static final class DivisionEntry {
        final String name;
        final List<ClubRow> rows = new ArrayList<>();

        DivisionEntry(String name) { this.name = name; }

        @Override public String toString() { return name; }
    }

    private static final class ClubRow {
        final best.ah club;
        final String key;
        final String place;
        final CountryEntry country;
        final DivisionEntry division;

        ClubRow(best.ah club, String key, String place, CountryEntry country, DivisionEntry division) {
            this.club = club;
            this.key = key;
            this.place = place;
            this.country = country;
            this.division = division;
        }
    }

    private static final class CountryRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
            super.getListCellRendererComponent(list, value, index, selected, focused);
            if (value instanceof CountryEntry) {
                CountryEntry entry = (CountryEntry) value;
                setText(entry.name);
                setIcon(entry.countryId >= 0 ? Game.flag(entry.countryId, 18) : Icons.of("globe", 16, Theme.MUTED));
                setIconTextGap(8);
            }
            return this;
        }
    }

    private static final class ClubCell extends JPanel implements ListCellRenderer<ClubRow> {
        private final best.ah own;
        private final int[] hovered;
        private final boolean[] searchMode;
        private final JLabel crest = new JLabel();
        private final JLabel name = Ui.text("");
        private final JLabel place = Ui.size(Ui.muted(""), Theme.CAPTION, false);
        private final JLabel mine = Ui.size(Ui.color(Ui.strong("Seu"), Theme.ACCENT), Theme.CAPTION, true);
        private boolean isSelected;

        ClubCell(best.ah own, int[] hovered, boolean[] searchMode) {
            super(new Flex(false, 10));
            this.own = own;
            this.hovered = hovered;
            this.searchMode = searchMode;
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 12));
            add(crest);
            add(Ui.grow(Ui.col(1, name, place)));
            add(mine);
        }

        @Override public Component getListCellRendererComponent(JList<? extends ClubRow> list, ClubRow row, int index, boolean selected, boolean focused) {
            this.isSelected = selected;
            setBackground(selected ? Theme.SELECTED : hovered[0] == index ? Theme.RAISED : Theme.SURFACE);
            crest.setIcon(Game.crest(row.club, 26));
            name.setText(row.club.getNome());
            name.setFont(Theme.font(Theme.CONTROL, selected || row.club == own));
            name.setForeground(Theme.TEXT);
            place.setText(row.place);
            place.setVisible(searchMode[0]);
            mine.setVisible(row.club == own);
            return this;
        }

        @Override protected void paintComponent(Graphics gfx) {
            super.paintComponent(gfx);
            if (!isSelected) return;
            Graphics2D g2 = Icons.smooth(gfx);
            g2.setColor(Theme.ACCENT);
            g2.fill(new RoundRectangle2D.Double(2, 6, 3, getHeight() - 12, 3, 3));
            g2.dispose();
        }
    }
}
