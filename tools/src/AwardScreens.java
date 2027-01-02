package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Champions, top scorers, assist leaders, rankings, trophy cabinets and Golden Ball. */
final class AwardScreens {
    private AwardScreens() {}

    static void register() {
        Screens.add("a.R", AwardScreens::champions);
        Screens.add("a.o", AwardScreens::topScorers);
        Screens.add("a.y", AwardScreens::assistLeaders);
        Screens.add("a.hc", AwardScreens::clubRanking);
        Screens.add("a.jv", AwardScreens::nationalRanking);
        Screens.add("a.gX", AwardScreens::coachRanking);
        Screens.add("a.di", AwardScreens::clubTrophies);
        Screens.add("a.dg", AwardScreens::coachTrophies);
        Screens.add("a.H", AwardScreens::goldenBall);
    }

    // ------------------------------------------------------------------ a.R — Campeões

    private static void champions(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JButton nat = Ui.field(s, "uY"), intl = Ui.field(s, "uX"), state = Ui.field(s, "uW"), sel = Ui.field(s, "uZ"), reg = Ui.field(s, "vi");
        JComboBox<?> comp = cleanCombo(Ui.<JComboBox<?>>field(s, "va"));
        JComboBox<?> supercup = cleanCombo(Ui.<JComboBox<?>>field(s, "ue"));
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "vQ");
        List<?> rows = Ui.field(s, "vP");

        Tables.layout(table)
            .fixed(0, "Ano", 68, null).with(cell((tbl, val, row, col, lbl) -> {
                components.ap item = (components.ap) val;
                if (item == null) return;
                if (item.tt() && item.vl() != null) { lbl.setIcon(Game.flag(item.vl().jc(), 18)); lbl.setText(""); return; }
                int modelRow = tbl.convertRowIndexToModel(row);
                lbl.setText(Integer.toString(Game.year(item.H())));
                lbl.setForeground(modelRow == 0 ? Theme.WARNING : Theme.MUTED);
                lbl.setFont(Theme.font(Theme.BODY, modelRow == 0));
            }))
            .grow(1, "Campeão", 195, null).with(cell((tbl, val, row, col, lbl) -> {
                components.ap item = (components.ap) val;
                if (item == null) return;
                if (item.tt()) { lbl.setText(item.vl() == null ? "" : item.vl().jf()); lbl.setFont(Theme.font(Theme.BODY, true)); return; }
                best.ah champ = item.ce();
                if (champ != null) {
                    lbl.setIcon(Game.crest(champ, 20));
                    lbl.setText(champ.getNome());
                    lbl.setFont(Theme.font(Theme.BODY, true));
                    if (isHumanClub(champ)) lbl.setForeground(Theme.ACCENT);
                }
            }))
            .grow(2, "Vice", 175, null).with(cell((tbl, val, row, col, lbl) -> {
                components.ap item = (components.ap) val;
                if (item == null || item.tt()) return;
                best.ah runner = item.cf();
                if (runner != null) {
                    lbl.setIcon(Game.crest(runner, 20));
                    lbl.setText(runner.getNome());
                    if (isHumanClub(runner)) { lbl.setForeground(Theme.ACCENT); lbl.setFont(Theme.font(Theme.BODY, true)); }
                }
            }))
            .grow(3, "Artilheiro", 235, "Artilheiro da edição").above(660).with(cell((tbl, val, row, col, lbl) -> {
                components.ap item = (components.ap) val;
                if (item == null || item.tt() || item.cg() == null || item.cg().isEmpty()) return;
                best.ah scorerClub = item.ch();
                if (scorerClub != null) lbl.setIcon(Game.crest(scorerClub, 18));
                lbl.setText(item.cg() + " · " + item.y() + (item.y() == 1 ? " gol" : " gols"));
                if (scorerClub != null) lbl.setToolTipText(item.cg() + ", " + scorerClub.getNome());
                if (isHumanClub(scorerClub)) lbl.setForeground(Theme.ACCENT);
            }))
            .grow(4, "Técnico", 150, "Técnico campeão").above(820).with(cell((tbl, val, row, col, lbl) -> {
                components.ap item = (components.ap) val;
                if (item == null || item.tt() || item.ci() == null) return;
                lbl.setText(item.ci().dS());
                if (isHumanCoach(item.ci())) { lbl.setForeground(Theme.ACCENT); lbl.setFont(Theme.font(Theme.BODY, true)); }
            }))
            .apply();

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar clube ou técnico");
        JLabel listTitle = Ui.heading("Linha do tempo"), countLbl = Ui.muted("");
        JPanel currentHolder = Ui.col(0);
        JPanel tallyList = Ui.col(10);
        JLabel tallyCount = Ui.muted("");
        JPanel side = Ui.width(Ui.col(14, currentHolder, Ui.grow(Ui.sheet(
            Ui.row(8, Ui.heading("Maiores campeões"), tallyCount, Ui.fill()),
            Ui.scrollColumn(Ui.pad(tallyList, 4, 18, 16, 18))))), 360);

        JPanel emptyNoData = Ui.panel(new BorderLayout());
        JPanel emptySearch = Ui.empty("search", "Nenhuma edição encontrada", "Limpe a busca para ver toda a linha do tempo.");
        CardLayout tableCards = new CardLayout();
        JPanel tableHolder = Ui.panel(tableCards);
        tableHolder.add(Ui.table(scroll, table), "full");
        tableHolder.add(emptyNoData, "empty");
        tableHolder.add(emptySearch, "search");

        Ui.Card timelineSheet = Ui.sheet(Ui.row(10, listTitle, countLbl, Ui.fill()), tableHolder);
        JPanel workspace = Ui.row(16, Ui.grow(Ui.align(timelineSheet, "fill")), Ui.align(side, "fill"));

        int[] validTotal = { 0 };
        Runnable updateCount = () -> {
            int total = validTotal[0], shown = table.getRowCount();
            boolean filtering = !search.getText().trim().isEmpty();
            countLbl.setText(total == 0 ? "" : filtering ? shown + " de " + total : (total == 1 ? "1 edição" : total + " edições"));
            tableCards.show(tableHolder, total == 0 ? "empty" : shown == 0 ? "search" : "full");
        };

        Runnable applySearch = installSearch(table, search, val -> {
            if (!(val instanceof components.ap)) return "";
            components.ap item = (components.ap) val;
            if (item.tt()) return item.vl() == null ? "" : item.vl().jf();
            StringBuilder buf = new StringBuilder();
            buf.append(Game.year(item.H())).append(' ');
            if (item.ce() != null) buf.append(item.ce().getNome()).append(' ');
            if (item.cf() != null) buf.append(item.cf().getNome()).append(' ');
            if (item.cg() != null) buf.append(item.cg()).append(' ');
            if (item.ch() != null) buf.append(item.ch().getNome()).append(' ');
            if (item.ci() != null) buf.append(item.ci().dS());
            return buf.toString();
        }, updateCount);

        Runnable refresh = coalesce(() -> {
            fireChanged(table);
            String title = selectedCompName(comp, supercup);
            listTitle.setText(title.isEmpty() ? "Linha do tempo" : title);
            List<components.ap> valid = new ArrayList<>();
            for (Object obj : rows) if (obj instanceof components.ap && !((components.ap) obj).tt() && ((components.ap) obj).ce() != null) valid.add((components.ap) obj);
            validTotal[0] = valid.size();

            if (valid.isEmpty()) {
                side.setVisible(false);
                emptyNoData.removeAll();
                String hint = title.isEmpty()
                    ? "Os campeões aparecem aqui assim que a primeira edição terminar."
                    : title + ": os campeões aparecem aqui assim que a primeira edição terminar.";
                emptyNoData.add(Ui.empty("trophy", "Nenhum campeão registrado ainda", hint));
                emptyNoData.revalidate(); emptyNoData.repaint();
                applySearch.run();
                updateCount.run();
                return;
            }
            side.setVisible(true);

            // Title count per club
            Map<best.ah, int[]> counts = new LinkedHashMap<>();
            for (components.ap item : valid) {
                if (item.ce() != null) counts.computeIfAbsent(item.ce(), k -> new int[2])[0]++;
                if (item.cf() != null) counts.computeIfAbsent(item.cf(), k -> new int[2])[1]++;
            }

            // Latest champion hero card
            components.ap latest = valid.get(0);
            best.ah champ = latest.ce(), runner = latest.cf();
            int yr = Game.year(latest.H());
            int holderTitles = counts.containsKey(champ) ? counts.get(champ)[0] : 1;
            currentHolder.removeAll();
            List<Object> parts = new ArrayList<>();
            parts.add(Ui.row(8, Ui.heading("Atual campeão"), Ui.fill(), Ui.chip(Integer.toString(yr), Theme.WARNING)));
            JLabel champName = Ui.size(Ui.strong(champ.getNome()), Theme.SECTION, true);
            if (isHumanClub(champ)) Ui.color(champName, Theme.ACCENT);
            String sub = latest.ci() != null ? "Técnico: " + latest.ci().dS() : (holderTitles == 1 ? "1 título nesta competição" : holderTitles + " títulos nesta competição");
            parts.add(Ui.row(12, new JLabel(Game.crest(champ, 46)), Ui.grow(Ui.col(2, champName, Ui.muted(sub)))));
            if (runner != null || (latest.cg() != null && !latest.cg().isEmpty())) parts.add(Ui.line());
            if (runner != null) {
                JLabel runnerLbl = Ui.strong(runner.getNome());
                runnerLbl.setIcon(Game.crest(runner, 16));
                if (isHumanClub(runner)) Ui.color(runnerLbl, Theme.ACCENT);
                parts.add(Ui.pair("Vice-campeão", runnerLbl));
            }
            if (latest.cg() != null && !latest.cg().isEmpty()) {
                JLabel scLbl = Ui.strong(latest.cg() + " · " + latest.y() + (latest.y() == 1 ? " gol" : " gols"));
                if (latest.ch() != null) scLbl.setIcon(Game.crest(latest.ch(), 16));
                parts.add(Ui.pair("Artilheiro", scLbl));
            }
            Ui.Card holderCard = Ui.card(10, parts.toArray());
            holderCard.edge(isHumanClub(champ) ? Theme.ACCENT : Theme.LINE);
            currentHolder.add(holderCard);
            currentHolder.revalidate(); currentHolder.repaint();

            List<Map.Entry<best.ah, int[]>> ranked = new ArrayList<>();
            for (Map.Entry<best.ah, int[]> entry : counts.entrySet()) if (entry.getValue()[0] > 0) ranked.add(entry);
            ranked.sort((x1, x2) -> {
                int diff = Integer.compare(x2.getValue()[0], x1.getValue()[0]);
                if (diff != 0) return diff;
                diff = Integer.compare(x2.getValue()[1], x1.getValue()[1]);
                return diff != 0 ? diff : x1.getKey().getNome().compareToIgnoreCase(x2.getKey().getNome());
            });
            tallyCount.setText(ranked.size() == 1 ? "1 clube" : ranked.size() + " clubes");
            int maxTitles = ranked.isEmpty() ? 1 : ranked.get(0).getValue()[0];
            tallyList.removeAll();
            for (int i = 0; i < ranked.size(); i++) {
                best.ah club = ranked.get(i).getKey();
                int titles = ranked.get(i).getValue()[0];
                int runners = ranked.get(i).getValue()[1];
                boolean mine = isHumanClub(club);
                JLabel pos = Ui.width(Ui.center(Ui.size(Ui.strong(Integer.toString(i + 1)), Theme.BODY, i < 3 || mine)), 22);
                Ui.color(pos, mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.MUTED);
                JLabel clubLbl = Ui.size(Ui.strong(club.getNome()), Theme.BODY, mine || i == 0);
                clubLbl.setIcon(Game.crest(club, 20));
                if (mine) Ui.color(clubLbl, Theme.ACCENT);
                String numTxt = Integer.toString(titles) + (runners > 0 ? " (" + runners + "v)" : "");
                JLabel num = Ui.color(Ui.size(Ui.strong(numTxt), Theme.BODY, true), mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.TEXT);
                num.setToolTipText(titles + (titles == 1 ? " título" : " títulos") + (runners > 0 ? " · " + runners + (runners == 1 ? " vice" : " vices") : ""));
                int filled = 100 * titles / Math.max(1, maxTitles); Color tone = mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.INFO;
                JComponent bar = Ui.bar(() -> filled, () -> tone);
                tallyList.add(Ui.col(5, Ui.row(8, pos, Ui.grow(clubLbl), num), Ui.pad(bar, 0, 30, 0, 0)));
            }
            tallyList.revalidate(); tallyList.repaint();
            applySearch.run();
            updateCount.run();
        });

        Ui.Tabs scopes = scopeTabs(new JButton[] { nat, intl, state, reg, sel },
            new String[] { "Nacional", "Internacional", "Estadual", "Regional", "Seleções" }, null, null, refresh);
        ActionListener onFilter = ev -> refresh.run();
        comp.addActionListener(onFilter);
        supercup.addActionListener(onFilter);

        JPanel bar = Ui.row(10, scopes, Ui.fill(), Ui.width(comp, 240), Ui.width(supercup, 190), Ui.width(search, 190));
        v.page("Campeões").close(close).body(Ui.col(14, bar, Ui.grow(workspace)));
        refresh.run();
    }

    // ------------------------------------------------------------------ a.o — Artilheiros / a.y — Assistências

    private static void topScorers(JComponent s, View v) {
        JButton close = Ui.field(s, "vb");
        JButton nat = Ui.field(s, "uY"), intl = Ui.field(s, "uX"), state = Ui.field(s, "uW"), sel = Ui.field(s, "uZ"), reg = Ui.field(s, "vi");
        JButton allTimeBtn = Ui.field(s, "vc");
        JComboBox<?> comp = cleanCombo(Ui.<JComboBox<?>>field(s, "va"));
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "vh");
        List<?> rows = Ui.field(s, "uK");

        boolean[] allTime = { false };
        JPanel compSlot = Ui.row(0, Ui.width(comp, 230));
        Runnable[] hook = new Runnable[1];
        Ui.Tabs scopes = scopeTabs(new JButton[] { nat, intl, state, reg, sel },
            new String[] { "Nacional", "Internacional", "Estadual", "Regional", "Seleções" },
            "Todos os tempos", () -> {
                allTime[0] = true;
                compSlot.setVisible(false);
                Ui.click(allTimeBtn);
                if (hook[0] != null) hook[0].run();
            }, () -> {
                allTime[0] = false;
                compSlot.setVisible(true);
                if (hook[0] != null) hook[0].run();
            });

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Filtrar jogador ou clube");
        JButton findMine = Ui.button("Meu time", "target", () -> {});
        JPanel topBar = Ui.row(10, scopes, Ui.fill(), compSlot, Ui.width(search, 190), findMine);
        Runnable refresh = playerLeaders(v, "Artilheiros", close, scroll, table, rows, topBar, search, findMine,
            "Gols", "gol", "gols", "boot", "Clubes artilheiros",
            () -> allTime[0] ? "Maiores artilheiros da história" : selectedCompName(comp, null),
            () -> allTime[0] ? "Nenhum gol registrado ainda" : "Nenhum artilheiro registrado ainda",
            () -> allTime[0] ? "Os maiores artilheiros da carreira aparecem aqui conforme os jogos forem disputados."
                : "A artilharia aparece aqui assim que os primeiros jogos da competição forem disputados.");
        hook[0] = refresh;
        comp.addActionListener(ev -> { allTime[0] = false; compSlot.setVisible(true); refresh.run(); });
        refresh.run();
    }

    private static void assistLeaders(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JComboBox<?> country = cleanCombo(Ui.<JComboBox<?>>field(s, "ue"));
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "vn");
        List<?> rows = Ui.field(s, "uK");

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Filtrar jogador ou clube");
        JButton findMine = Ui.button("Meu time", "target", () -> {});
        JPanel topBar = Ui.row(10, Ui.muted("País"), Ui.width(country, 220), Ui.fill(), Ui.width(search, 210), findMine);
        Runnable refresh = playerLeaders(v, "Assistências", close, scroll, table, rows, topBar, search, findMine,
            "Assist.", "assistência", "assistências", "users", "Clubes com mais assistências",
            () -> {
                Object item = country.getSelectedItem();
                return item == null || "Internacional".equals(item) ? "Líderes de assistências · Internacional" : "Líderes de assistências · " + comboLabel(country);
            },
            () -> "Nenhuma assistência registrada ainda",
            () -> "Os líderes de assistências aparecem conforme as partidas da temporada acontecem.");
        country.addActionListener(ev -> refresh.run());
        refresh.run();
    }

    /** Shared layout for Top Scorers and Assist Leaders: filter bar, top-3 podium, comparative bars, player spotlight and club breakdown. */
    private static Runnable playerLeaders(View v, String pageTitle, JButton close, JScrollPane scroll, JTable table, List<?> rows,
            JPanel topBar, JTextField search, JButton findMine, String metricCol, String unitOne, String unitMany, String emptyIcon,
            String clubsTitle, Supplier<String> headingText, Supplier<String> emptyTitle, Supplier<String> emptyHint) {
        int[] maxVal = { 1 };
        int[] bestMineIndex = { -1 };
        Map<best.d, best.F> playerCache = new IdentityHashMap<>();

        Tables.layout(table)
            .fixed(0, "#", 50, "Posição").with(cell((tbl, val, row, col, lbl) -> {
                int rank = tbl.convertRowIndexToModel(row) + 1;
                best.d entry = val instanceof best.d ? (best.d) val : null;
                boolean mine = entry != null && isHumanClub(entry.B());
                lbl.setText(Integer.toString(rank));
                lbl.setFont(Theme.font(Theme.BODY, rank <= 3 || mine));
                lbl.setForeground(mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank <= 3 ? Theme.TEXT : Theme.MUTED);
            }))
            .grow("Jogador", "Jogador", 210, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.d)) return;
                best.d entry = (best.d) val;
                boolean mine = isHumanClub(entry.B());
                best.F player = findPlayer(entry, playerCache);
                lbl.setIcon(player != null ? Game.flag(player.getPais(), 18) : Game.blank(18));
                lbl.setText(entry.getNome() == null ? "-" : entry.getNome());
                lbl.setFont(Theme.font(Theme.BODY, mine || tbl.convertRowIndexToModel(row) == 0));
                if (mine) lbl.setForeground(Theme.ACCENT);
            }))
            .grow("Time", "Clube", 185, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.d)) return;
                best.d entry = (best.d) val;
                best.ah club = entry.B();
                if (club == null) {
                    lbl.setIcon(Game.blank(20));
                    lbl.setText("Aposentado");
                    lbl.setForeground(Theme.MUTED);
                } else {
                    lbl.setIcon(Game.crest(club, 20));
                    lbl.setText(club.getNome());
                    if (isHumanClub(club)) { lbl.setForeground(Theme.ACCENT); lbl.setFont(Theme.font(Theme.BODY, true)); }
                }
            }))
            .fixed(3, metricCol, 185, null).right().with(new BarCell(() -> 40, (tbl, val, row) -> {
                if (!(val instanceof best.d)) return BarSpec.empty();
                best.d entry = (best.d) val;
                int rank = tbl.convertRowIndexToModel(row) + 1;
                boolean mine = isHumanClub(entry.B());
                Color tone = mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : Theme.INFO;
                return new BarSpec(Integer.toString(entry.v()), entry.v(), Math.max(1, maxVal[0]), tone, mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : Theme.TEXT, true);
            }))
            .fixed(4, "Jogos", 74, "Partidas disputadas").with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.d)) return;
                best.d entry = (best.d) val;
                lbl.setText(Integer.toString(entry.w()));
                lbl.setForeground(Theme.MUTED);
            }))
            .apply();

        JPanel podium = Ui.grid(3, 12, 0);
        JLabel listHeading = Ui.heading(pageTitle), countLbl = Ui.muted("");
        JPanel mineSlot = Ui.row(0);
        JPanel emptyNoData = Ui.panel(new BorderLayout());
        JPanel emptySearch = Ui.empty("search", "Nenhum jogador com esse nome", "Limpe a busca para ver a lista completa.");
        CardLayout listCards = new CardLayout();
        JPanel listHolder = Ui.panel(listCards);
        listHolder.add(Ui.table(scroll, table), "full");
        listHolder.add(emptyNoData, "empty");
        listHolder.add(emptySearch, "search");

        // Right inspector sidebar (shown when list has entries)
        JPanel spotlightCard = Ui.col(0);
        JPanel clubSummaryList = Ui.col(9);
        JLabel clubSummaryCount = Ui.muted("");
        Ui.Card clubSummarySheet = Ui.sheet(Ui.row(8, Ui.heading(clubsTitle), clubSummaryCount, Ui.fill()),
            Ui.scrollColumn(Ui.pad(clubSummaryList, 4, 18, 16, 18)));
        JPanel rightCol = Ui.width(Ui.col(14, spotlightCard, Ui.grow(clubSummarySheet)), 340);

        Runnable updateSpotlight = coalesce(() -> {
            spotlightCard.removeAll();
            int viewRow = table.getSelectedRow();
            int modelRow = viewRow >= 0 && viewRow < table.getRowCount() ? table.convertRowIndexToModel(viewRow) : (rows.isEmpty() ? -1 : 0);
            if (modelRow < 0 || modelRow >= rows.size() || !(rows.get(modelRow) instanceof best.d)) {
                spotlightCard.revalidate(); spotlightCard.repaint();
                return;
            }
            best.d entry = (best.d) rows.get(modelRow);
            best.ah club = entry.B();
            best.F player = findPlayer(entry, playerCache);
            boolean mine = isHumanClub(club);
            int rank = modelRow + 1;
            Color rankTone = mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : Theme.INFO;

            List<Object> items = new ArrayList<>();
            if (player != null) {
                items.add(Game.player(player));
                if (club != null) {
                    JLabel clubLbl = Ui.strong(club.getNome());
                    clubLbl.setIcon(Game.crest(club, 18));
                    if (mine) Ui.color(clubLbl, Theme.ACCENT);
                    items.add(Ui.row(8, clubLbl, Ui.fill(), Ui.chip(rank + "º", rankTone)));
                } else {
                    items.add(Ui.row(8, Ui.muted("Sem clube"), Ui.fill(), Ui.chip(rank + "º", rankTone)));
                }
            } else {
                JLabel nameLbl = Ui.size(Ui.heading(entry.getNome() == null ? "-" : entry.getNome()), Theme.HEADING, true);
                if (mine) Ui.color(nameLbl, Theme.ACCENT);
                Icon emblem = club != null ? Game.crest(club, 38) : Icons.of("user", 32, Theme.MUTED);
                String clubLine = club == null ? "Aposentado" : club.getNome();
                items.add(Ui.row(12, new JLabel(emblem), Ui.grow(Ui.col(2, nameLbl, Ui.muted(clubLine))), Ui.chip(rank + "º", rankTone)));
            }
            items.add(Ui.line());
            String rate = entry.w() > 0 ? String.format(Locale.forLanguageTag("pt-BR"), "%.2f", entry.v() / (double) entry.w()) : "-";
            items.add(Ui.grid(3, 8, 0,
                Ui.stat(metricCol, Ui.color(Ui.size(Ui.strong(Integer.toString(entry.v())), Theme.SECTION, true), rankTone)),
                Ui.stat("Jogos", Ui.size(Ui.strong(Integer.toString(entry.w())), Theme.HEADING, true)),
                Ui.stat("Média/J", Ui.size(Ui.strong(rate), Theme.HEADING, true))));

            if (player != null) {
                int sGoals = player.gt(), sAssists = player.gs(), sGames = player.gu();
                String sAvg = player.gn();
                if (sGames > 0 || player.gy() > 0) {
                    items.add(Ui.line());
                    if (sGames > 0) {
                        String seasonSummary = sGoals + " g · " + sAssists + " a" + (sAvg != null && !sAvg.equals("--") ? " · nota " + sAvg : "");
                        items.add(Ui.pair("Temporada (" + sGames + " J)", Ui.strong(seasonSummary)));
                    }
                    if (player.gy() > 0) {
                        items.add(Ui.pair("Gols na carreira", Ui.strong(player.gy() + " em " + player.gz() + " J")));
                    }
                }
            }
            Ui.Card card = Ui.card(10, items.toArray());
            card.edge(mine ? Theme.ACCENT : Theme.LINE);
            spotlightCard.add(card);
            spotlightCard.revalidate(); spotlightCard.repaint();
        });

        Runnable updateCount = () -> {
            int shown = table.getRowCount(), total = rows.size();
            boolean filtering = !search.getText().trim().isEmpty();
            countLbl.setText(total == 0 ? "" : filtering ? shown + " de " + total : (total == 1 ? "1 jogador" : total + " jogadores"));
            listCards.show(listHolder, total == 0 ? "empty" : shown == 0 ? "search" : "full");
            if (shown > 0 && table.getSelectedRow() < 0) table.setRowSelectionInterval(0, 0);
            updateSpotlight.run();
        };

        Runnable applySearch = installSearch(table, search, val -> {
            if (!(val instanceof best.d)) return "";
            best.d entry = (best.d) val;
            return (entry.getNome() == null ? "" : entry.getNome()) + " " + (entry.B() == null ? "" : entry.B().getNome());
        }, updateCount);

        Runnable jumpToMine = () -> {
            if (bestMineIndex[0] < 0) return;
            search.setText("");
            selectAndScroll(table, bestMineIndex[0]);
            updateSpotlight.run();
        };
        findMine.addActionListener(ev -> jumpToMine.run());
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) updateSpotlight.run(); });

        Runnable refresh = coalesce(() -> {
            playerCache.clear();
            int peak = 1;
            best.d bestMine = null;
            int bestMineRank = -1;
            Map<best.ah, int[]> byClub = new LinkedHashMap<>();
            for (int i = 0; i < rows.size(); i++) {
                Object obj = rows.get(i);
                if (!(obj instanceof best.d)) continue;
                best.d entry = (best.d) obj;
                if (entry.v() > peak) peak = entry.v();
                if (bestMine == null && isHumanClub(entry.B())) { bestMine = entry; bestMineRank = i + 1; }
                if (entry.B() != null) {
                    int[] agg = byClub.computeIfAbsent(entry.B(), k -> new int[2]);
                    agg[0] += entry.v();
                    agg[1]++;
                }
            }
            maxVal[0] = peak;
            bestMineIndex[0] = bestMineRank > 0 ? bestMineRank - 1 : -1;
            fireChanged(table);

            String head = headingText.get();
            listHeading.setText(head == null || head.isEmpty() ? pageTitle : head);
            findMine.setVisible(bestMine != null);
            mineSlot.removeAll();
            if (bestMine != null) {
                String unit = bestMine.v() == 1 ? unitOne : unitMany;
                mineSlot.add(clickableChip("Seu time: " + bestMine.getNome() + " (" + bestMineRank + "º · " + bestMine.v() + " " + unit + ")",
                    Theme.ACCENT, "Ir para o melhor jogador do seu time", jumpToMine));
            }
            mineSlot.revalidate(); mineSlot.repaint();

            // Rebuild empty state with context
            emptyNoData.removeAll();
            emptyNoData.add(Ui.empty(emptyIcon, emptyTitle.get(), emptyHint.get()));
            emptyNoData.revalidate();

            // Top-3 podium & right sidebar visibility
            podium.removeAll();
            int show = Math.min(3, rows.size());
            podium.setVisible(show > 0);
            rightCol.setVisible(!rows.isEmpty());
            for (int i = 0; i < show; i++) {
                int idx = i;
                best.d entry = (best.d) rows.get(i);
                best.ah club = entry.B();
                best.F player = findPlayer(entry, playerCache);
                String avg = entry.w() > 0 ? String.format(Locale.forLanguageTag("pt-BR"), " · %.2f/J", entry.v() / (double) entry.w()) : "";
                String sub = (club == null ? "Aposentado" : club.getNome()) + " · " + entry.w() + " J" + avg;
                Icon emblem = club == null ? Icons.of("user", 28, Theme.MUTED) : Game.crest(club, 36);
                podium.add(podiumCard(i + 1, emblem, player != null ? Game.flag(player.getPais(), 16) : null,
                    Ui.person(entry.getNome()), sub, Integer.toString(entry.v()), entry.v() == 1 ? unitOne : unitMany, isHumanClub(club),
                    () -> { search.setText(""); selectAndScroll(table, idx); }));
            }
            podium.revalidate(); podium.repaint();

            // Club totals breakdown in sidebar
            List<Map.Entry<best.ah, int[]>> topClubs = new ArrayList<>(byClub.entrySet());
            topClubs.sort((x1, x2) -> {
                int diff = Integer.compare(x2.getValue()[0], x1.getValue()[0]);
                return diff != 0 ? diff : x1.getKey().getNome().compareToIgnoreCase(x2.getKey().getNome());
            });
            clubSummaryCount.setText(topClubs.size() == 1 ? "1 clube" : topClubs.size() + " clubes");
            int maxClubTotal = topClubs.isEmpty() ? 1 : Math.max(1, topClubs.get(0).getValue()[0]);
            clubSummaryList.removeAll();
            int limit = Math.min(12, topClubs.size());
            for (int i = 0; i < limit; i++) {
                best.ah club = topClubs.get(i).getKey();
                int sum = topClubs.get(i).getValue()[0];
                int players = topClubs.get(i).getValue()[1];
                boolean mine = isHumanClub(club);
                JLabel pos = Ui.width(Ui.center(Ui.size(Ui.strong(Integer.toString(i + 1)), Theme.BODY, i < 3 || mine)), 22);
                Ui.color(pos, mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.MUTED);
                JLabel cLbl = Ui.size(Ui.strong(club.getNome()), Theme.BODY, mine || i == 0);
                cLbl.setIcon(Game.crest(club, 18));
                if (mine) Ui.color(cLbl, Theme.ACCENT);
                JLabel num = Ui.color(Ui.size(Ui.strong(Integer.toString(sum)), Theme.BODY, true), mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.TEXT);
                num.setToolTipText(sum + " " + (sum == 1 ? unitOne : unitMany) + " por " + players + (players == 1 ? " jogador" : " jogadores"));
                int filled = 100 * sum / Math.max(1, maxClubTotal); Color tone = mine ? Theme.ACCENT : i == 0 ? Theme.WARNING : Theme.INFO;
                JComponent bar = Ui.bar(() -> filled, () -> tone);
                clubSummaryList.add(Ui.col(4, Ui.row(8, pos, Ui.grow(cLbl), num), Ui.pad(bar, 0, 30, 0, 0)));
            }
            clubSummaryList.revalidate(); clubSummaryList.repaint();

            applySearch.run();
            updateCount.run();
        });

        Ui.Card sheet = Ui.sheet(Ui.row(10, listHeading, countLbl, Ui.fill(), mineSlot), listHolder);
        JPanel leftCol = Ui.col(12, podium, Ui.grow(sheet));
        v.page(pageTitle).close(close).body(Ui.col(14, topBar, Ui.grow(Ui.row(16, Ui.grow(Ui.align(leftCol, "fill")), Ui.align(rightCol, "fill")))));
        return refresh;
    }

    // ------------------------------------------------------------------ a.hc — Ranking de clubes

    private static void clubRanking(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JButton trophies = Ui.primary(Ui.<JButton>field(s, "Ie"), "Galeria de troféus", "trophy");
        JComboBox<?> country = cleanCombo(Ui.<JComboBox<?>>field(s, "ue"));
        JComboBox<?> mode = Ui.field(s, "KK");
        JScrollPane mainScroll = Ui.field(s, "ut"), detailScroll = Ui.field(s, "wi");
        JTable table = Ui.field(s, "vn"), detailTable = Ui.field(s, "Fl");
        List<?> rows = Ui.field(s, "KH"), detailRows = Ui.field(s, "Fj");
        best.ah mine = Ui.<best.ah>field(s, "KF") != null ? Ui.<best.ah>field(s, "KF") : myClub();

        int[] maxMetric = { 1 };
        Tables.layout(table)
            .fixed(0, "#", 52, "Posição no ranking").with(cell((tbl, val, row, col, lbl) -> {
                int rank = tbl.convertRowIndexToModel(row) + 1;
                components.ae entry = val instanceof components.ae ? (components.ae) val : null;
                boolean isMine = entry != null && (entry.fg() == mine || isHumanClub(entry.fg()));
                lbl.setText(Integer.toString(rank));
                lbl.setFont(Theme.font(Theme.BODY, rank <= 3 || isMine));
                lbl.setForeground(isMine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank <= 3 ? Theme.TEXT : Theme.MUTED);
            }))
            .grow(1, "Clube", 220, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.ae)) return;
                best.ah club = ((components.ae) val).fg();
                if (club == null) return;
                boolean isMine = club == mine || isHumanClub(club);
                lbl.setIcon(Game.crest(club, 20));
                lbl.setText(club.getNome());
                lbl.setFont(Theme.font(Theme.BODY, isMine || tbl.convertRowIndexToModel(row) == 0));
                if (isMine) lbl.setForeground(Theme.ACCENT);
            }))
            .fixed(2, "Pontuação", 220, null).right().with(new BarCell(() -> {
                int kind = mode.getSelectedIndex();
                return kind == 0 ? 102 : (kind == 1 || kind == 3) ? 116 : 42;
            }, (tbl, val, row) -> {
                if (!(val instanceof components.ae)) return BarSpec.empty();
                components.ae entry = (components.ae) val;
                int rank = tbl.convertRowIndexToModel(row) + 1;
                boolean isMine = entry.fg() == mine || isHumanClub(entry.fg());
                int kind = entry.b();
                Color barTone = isMine ? Theme.ACCENT : rank == 1 && entry.uy() > 0 ? Theme.WARNING : Theme.INFO;
                Color textTone = isMine ? Theme.ACCENT : rank == 1 && entry.uy() > 0 ? Theme.WARNING : Theme.TEXT;
                if (kind == 0) {
                    return new BarSpec(reputationName(entry.uy()), entry.uy() + 1, best.aq.pZ.length, barTone, textTone, true);
                }
                if (kind == 1 || kind == 3) {
                    String txt = entry.uy() + " pts (" + entry.uz() + "/" + entry.uA() + ")";
                    return new BarSpec(txt, entry.uy(), Math.max(1, maxMetric[0]), barTone, textTone, true);
                }
                return new BarSpec(Integer.toString(entry.uy()), entry.uy(), Math.max(1, maxMetric[0]), barTone, textTone, true);
            }))
            .fixed(3, "País", 172, null).left().above(760).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.ae)) return;
                best.ah club = ((components.ae) val).fg();
                if (club == null) return;
                lbl.setIcon(Game.flag(club.getPais(), 18));
                lbl.setText(countryName(club.getPais()));
                lbl.setForeground(Theme.MUTED);
            }))
            .apply();

        Tables.layout(detailTable)
            .grow(0, "Competição", 180, null)
            .fixed(1, "Pontos", 108, null).right()
            .apply();

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar clube");
        JButton findMine = Ui.button("Meu time", "target", () -> {});
        JPanel podium = Ui.grid(3, 12, 0);
        JLabel listTitle = Ui.heading("Classificação"), countLbl = Ui.muted("");
        JPanel mineChipSlot = Ui.row(0);

        JPanel detailHead = Ui.col(12);
        JPanel detailEmpty = Ui.panel(new BorderLayout());
        CardLayout detailCards = new CardLayout();
        JPanel detailCenter = Ui.panel(detailCards);
        detailCenter.add(Ui.table(detailScroll, detailTable), "full");
        detailCenter.add(detailEmpty, "empty");

        CardLayout listCards = new CardLayout();
        JPanel listHolder = Ui.panel(listCards);
        listHolder.add(Ui.table(mainScroll, table), "full");
        listHolder.add(Ui.empty("search", "Nenhum clube encontrado", "Limpe a busca para ver todos os clubes do ranking."), "search");

        Runnable updateDetail = coalesce(() -> {
            fireChanged(detailTable);
            best.ah selected = Ui.field(s, "uk");
            int kind = mode.getSelectedIndex();
            setHeader(detailTable, 1, kind == 1 ? "PG / GP / GC" : "Pontos");
            int rankPos = -1;
            components.ae rowObj = null;
            for (int i = 0; i < rows.size(); i++) {
                components.ae item = (components.ae) rows.get(i);
                if (item.fg() == selected) { rankPos = i + 1; rowObj = item; break; }
            }
            detailHead.removeAll();
            if (selected != null) {
                boolean isMine = selected == mine || isHumanClub(selected);
                JLabel nameLbl = Ui.size(Ui.heading(selected.getNome()), Theme.HEADING, true);
                if (isMine) Ui.color(nameLbl, Theme.ACCENT);
                JLabel natLbl = Ui.muted(countryName(selected.getPais()));
                natLbl.setIcon(Game.flag(selected.getPais(), 16));
                JPanel info = Ui.col(3, nameLbl, natLbl);
                Color chipTone = isMine ? Theme.ACCENT : rankPos == 1 ? Theme.WARNING : Theme.INFO;
                JLabel posChip = rankPos > 0 ? Ui.chip(rankPos + "º", chipTone) : null;
                detailHead.add(Ui.row(12, new JLabel(Game.crest(selected, 46)), Ui.grow(info), posChip));

                int titles = selected.cT() == null ? 0 : selected.cT().size();
                if (kind == 1 || kind == 3) {
                    int pg = rowObj == null ? 0 : rowObj.uy(), gp = rowObj == null ? 0 : rowObj.uz(), gc = rowObj == null ? 0 : rowObj.uA();
                    int sg = gp - gc;
                    detailHead.add(Ui.grid(4, 8, 0,
                        Ui.stat("Pontos", Ui.size(Ui.strong(Integer.toString(pg)), Theme.SECTION, true)),
                        Ui.stat("Gols pró", Ui.size(Ui.strong(Integer.toString(gp)), Theme.HEADING, true)),
                        Ui.stat("Contra", Ui.size(Ui.strong(Integer.toString(gc)), Theme.HEADING, true)),
                        Ui.stat("Saldo", Ui.color(Ui.size(Ui.strong(sg > 0 ? "+" + sg : Integer.toString(sg)), Theme.HEADING, true),
                            sg > 0 ? Theme.ACCENT : sg < 0 ? Theme.DANGER : Theme.MUTED))));
                } else if (kind == 2) {
                    int pts = rowObj == null ? selected.lb() : rowObj.uy();
                    detailHead.add(Ui.grid(3, 8, 0,
                        Ui.stat("Pontos", Ui.color(Ui.size(Ui.strong(Integer.toString(pts)), Theme.SECTION, true), rankPos == 1 && pts > 0 ? Theme.WARNING : Theme.TEXT)),
                        Ui.stat("Reputação", Ui.size(Ui.strong(reputationName(selected.getReputacao())), Theme.HEADING, true)),
                        Ui.stat("Títulos", Ui.color(Ui.size(Ui.strong(Integer.toString(titles)), Theme.HEADING, true), titles > 0 ? Theme.WARNING : Theme.MUTED))));
                } else {
                    detailHead.add(Ui.grid(2, 8, 0,
                        Ui.stat("Reputação", Ui.size(Ui.strong(reputationName(selected.getReputacao())), Theme.SECTION, true)),
                        Ui.stat("Títulos", Ui.color(Ui.size(Ui.strong(Integer.toString(titles)), Theme.SECTION, true), titles > 0 ? Theme.WARNING : Theme.MUTED))));
                }
            }
            detailHead.revalidate(); detailHead.repaint();
            trophies.setEnabled(selected != null);

            if (detailRows.isEmpty()) {
                detailEmpty.removeAll();
                String emptyMsg;
                if (kind == 0) emptyMsg = "Este ranking ordena os clubes pelo nível de reputação atual.";
                else if (kind == 3) {
                    int yr = Game.year(c.a.SR.H());
                    int start = components.SuperWorldRankingRules.getCycleStart(yr), end = components.SuperWorldRankingRules.getCycleEnd(yr);
                    emptyMsg = "Pontuação acumulada nas competições continentais principais do ciclo " + start + " a " + end + ".";
                } else emptyMsg = "Nenhuma pontuação registrada por competição até o momento.";
                detailEmpty.add(narrowEmpty("list-ordered", "Sem detalhamento por torneio", emptyMsg, 280));
                detailEmpty.revalidate();
                detailCards.show(detailCenter, "empty");
            } else {
                detailCards.show(detailCenter, "full");
            }
        });

        Runnable updateCount = () -> {
            int shown = table.getRowCount(), total = rows.size();
            boolean filtering = !search.getText().trim().isEmpty();
            countLbl.setText(filtering ? shown + " de " + total : (total == 1 ? "1 clube" : total + " clubes"));
            listCards.show(listHolder, shown == 0 ? "search" : "full");
            if (shown > 0 && table.getSelectedRow() < 0) table.setRowSelectionInterval(0, 0);
        };

        Runnable applySearch = installSearch(table, search, val -> {
            if (!(val instanceof components.ae) || ((components.ae) val).fg() == null) return "";
            best.ah club = ((components.ae) val).fg();
            return club.getNome() + " " + countryName(club.getPais());
        }, updateCount);

        boolean[] pendingJump = { false };
        Runnable jumpToMine = () -> {
            if (mine == null) return;
            search.setText("");
            int idx = findClubIndex(rows, mine);
            if (idx >= 0) {
                selectAndScroll(table, idx);
            } else if (country.getSelectedIndex() != 0) {
                pendingJump[0] = true;
                table.setRowSorter(null);
                country.setSelectedIndex(0);
            }
        };

        Runnable refresh = coalesce(() -> {
            int kind = mode.getSelectedIndex();
            int peak = 1;
            int myRank = -1;
            for (int i = 0; i < rows.size(); i++) {
                components.ae entry = (components.ae) rows.get(i);
                if (entry.uy() > peak) peak = entry.uy();
                if (mine != null && entry.fg() == mine) myRank = i + 1;
            }
            maxMetric[0] = peak;

            String scopeName = country.getSelectedIndex() <= 0 ? "Internacional" : comboLabel(country);
            listTitle.setText("Classificação · " + scopeName);
            String colTitle = kind == 0 ? "Reputação" : kind == 1 ? "Pontos (GP/GC)" : kind == 3 ? "Super Mundial" : "Pontos";
            setHeader(table, 2, colTitle);
            mineChipSlot.removeAll();
            if (mine != null && myRank > 0) {
                mineChipSlot.add(clickableChip(mine.getNome() + " · " + myRank + "º", Theme.ACCENT, "Ir para o seu clube no ranking", jumpToMine));
            }
            findMine.setVisible(mine != null);
            mineChipSlot.revalidate(); mineChipSlot.repaint();

            // Top-3 podium when there is meaningful scoring (or Reputation)
            podium.removeAll();
            boolean showPodium = !rows.isEmpty() && (kind == 0 || ((components.ae) rows.get(0)).uy() > 0);
            podium.setVisible(showPodium);
            if (showPodium) {
                int show = Math.min(3, rows.size());
                for (int i = 0; i < show; i++) {
                    int idx = i;
                    components.ae entry = (components.ae) rows.get(i);
                    best.ah club = entry.fg();
                    if (club == null) continue;
                    String val = kind == 0 ? reputationName(entry.uy()) : Integer.toString(entry.uy());
                    String unit = kind == 0 ? "" : (kind == 2 ? (entry.uy() == 1 ? "ponto" : "pontos") : "pts");
                    String sub = countryName(club.getPais()) + (kind == 1 || kind == 3 ? " · " + entry.uz() + " GP / " + entry.uA() + " GC" : "");
                    podium.add(podiumCard(i + 1, Game.crest(club, 36), Game.flag(club.getPais(), 16),
                        Ui.strong(club.getNome()), sub, val, unit, club == mine || isHumanClub(club),
                        () -> { search.setText(""); selectAndScroll(table, idx); }));
                }
            }
            podium.revalidate(); podium.repaint();

            applySearch.run();
            if (pendingJump[0] && mine != null) {
                pendingJump[0] = false;
                if (myRank > 0) selectAndScroll(table, myRank - 1);
            }
            updateCount.run();
            updateDetail.run();
        });

        findMine.addActionListener(ev -> jumpToMine.run());
        Ui.Tabs modeTabs = comboChoices(mode, table, new String[] { "Reputação", "Pontos corridos", "Colocação", "Super Mundial" }, refresh);
        country.addActionListener(ev -> refresh.run());
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) updateDetail.run(); });

        Ui.Card detailSheet = new Ui.Card(new BorderLayout());
        detailSheet.add(Ui.col(0, Ui.pad(detailHead, 16, 18, 14, 18), Ui.line()), BorderLayout.NORTH);
        detailSheet.add(detailCenter, BorderLayout.CENTER);
        detailSheet.add(Ui.pad(Ui.col(0, Ui.height(trophies, 36)), 12, 18, 16, 18), BorderLayout.SOUTH);

        JPanel topBar = Ui.row(10, modeTabs, Ui.fill(), Ui.width(country, 175), Ui.width(search, 175), findMine);
        JPanel leftCol = Ui.col(12, podium, Ui.grow(Ui.sheet(Ui.row(10, listTitle, countLbl, Ui.fill(), mineChipSlot), listHolder)));
        v.page("Ranking de clubes").close(close).body(Ui.col(14, topBar, Ui.grow(Ui.row(16, Ui.grow(Ui.align(leftCol, "fill")), Ui.width(Ui.align(detailSheet, "fill"), 360)))));
        refresh.run();
    }

    // ------------------------------------------------------------------ a.jv — Ranking de seleções

    private static void nationalRanking(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JButton calendarBtn = Ui.primary(Ui.<JButton>field(s, "HR"), "Calendário de jogos", "calendar-days");
        JButton trophiesBtn = Ui.secondary(Ui.<JButton>field(s, "Ie"), "Troféus", "trophy");
        JButton historyBtn = Ui.secondary(Ui.<JButton>field(s, "HY"), "Retrospecto", "chart-column");
        JComboBox<?> continent = Ui.field(s, "ue");
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "vn");
        List<?> rows = Ui.field(s, "KH");
        best.ah clubOrSel = Ui.<best.ah>field(s, "KF") != null ? Ui.<best.ah>field(s, "KF") : myClub();
        best.al coach = myCoach();
        best.ah humanSel = coach != null && coach.jo() != null ? coach.jo() : (clubOrSel != null && clubOrSel.lp() ? clubOrSel : null);
        int targetCountry = humanSel != null ? humanSel.getPais() : (clubOrSel != null ? clubOrSel.getPais() : -1);

        int[] maxPts = { 1 };
        Tables.layout(table)
            .fixed(0, "#", 52, "Posição no continente").with(cell((tbl, val, row, col, lbl) -> {
                int rank = tbl.convertRowIndexToModel(row) + 1;
                components.ae entry = val instanceof components.ae ? (components.ae) val : null;
                boolean mine = entry != null && entry.fg() != null && (entry.fg() == humanSel || isHumanClub(entry.fg()));
                lbl.setText(Integer.toString(rank));
                lbl.setFont(Theme.font(Theme.BODY, rank <= 3 || mine));
                lbl.setForeground(mine ? Theme.ACCENT : rank == 1 && entry != null && entry.uy() > 0 ? Theme.WARNING : rank <= 3 ? Theme.TEXT : Theme.MUTED);
            }))
            .grow(1, "Seleção", 240, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.ae)) return;
                best.ah team = ((components.ae) val).fg();
                if (team == null) return;
                boolean mine = team == humanSel || isHumanClub(team);
                lbl.setIcon(Game.crest(team, 22));
                lbl.setText(team.getNome());
                lbl.setFont(Theme.font(Theme.BODY, mine || tbl.convertRowIndexToModel(row) == 0));
                if (mine) lbl.setForeground(Theme.ACCENT);
            }))
            .fixed(2, "Pontos", 190, "Pontos ganhos").right().with(new BarCell(() -> 42, (tbl, val, row) -> {
                if (!(val instanceof components.ae)) return BarSpec.empty();
                components.ae entry = (components.ae) val;
                int rank = tbl.convertRowIndexToModel(row) + 1;
                boolean mine = entry.fg() == humanSel || isHumanClub(entry.fg());
                Color tone = mine ? Theme.ACCENT : rank == 1 && entry.uy() > 0 ? Theme.WARNING : Theme.INFO;
                return new BarSpec(Integer.toString(entry.uy()), entry.uy(), Math.max(1, maxPts[0]), tone, mine ? Theme.ACCENT : rank == 1 && entry.uy() > 0 ? Theme.WARNING : Theme.TEXT, true);
            }))
            .fixed(3, "Gols", 136, "Gols pró / Gols contra (saldo)").above(700).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.ae)) return;
                components.ae entry = (components.ae) val;
                int sg = entry.uz() - entry.uA();
                lbl.setText(entry.uz() + " / " + entry.uA() + " (" + (sg > 0 ? "+" + sg : Integer.toString(sg)) + ")");
                lbl.setForeground(Theme.MUTED);
            }))
            .apply();

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar seleção");
        JButton findMine = Ui.button(humanSel != null ? "Minha seleção" : "Meu país", "target", () -> {});
        findMine.setVisible(targetCountry >= 0);

        JPanel podium = Ui.grid(3, 12, 0);
        JLabel listTitle = Ui.heading("Seleções"), countLbl = Ui.muted("");
        JPanel mineChipSlot = Ui.row(0);
        JPanel detailHead = Ui.col(0);
        JPanel detailBody = Ui.col(12);

        CardLayout listCards = new CardLayout();
        JPanel listHolder = Ui.panel(listCards);
        listHolder.add(Ui.table(scroll, table), "full");
        listHolder.add(Ui.empty("search", "Nenhuma seleção encontrada", "Limpe a busca para ver todas as seleções do continente."), "search");

        Runnable updateDetail = coalesce(() -> {
            best.ah selected = Ui.field(s, "uk");
            int rankPos = -1;
            components.ae rowObj = null;
            for (int i = 0; i < rows.size(); i++) {
                components.ae item = (components.ae) rows.get(i);
                if (item.fg() == selected) { rankPos = i + 1; rowObj = item; break; }
            }
            detailHead.removeAll();
            detailBody.removeAll();
            if (selected != null) {
                boolean mine = selected == humanSel || isHumanClub(selected);
                JLabel nameLbl = Ui.size(Ui.heading(selected.getNome()), Theme.SECTION, true);
                if (mine) Ui.color(nameLbl, Theme.ACCENT);
                String contName = continent.getSelectedItem() == null ? "" : String.valueOf(continent.getSelectedItem());
                String sub = rankPos > 0 ? rankPos + "º " + continentPreposition(contName) : contName;
                Color chipTone = mine ? Theme.ACCENT : rankPos == 1 && rowObj != null && rowObj.uy() > 0 ? Theme.WARNING : Theme.INFO;
                detailHead.add(Ui.row(12, new JLabel(Game.crest(selected, 48)),
                    Ui.grow(Ui.col(2, nameLbl, Ui.muted(sub))),
                    rankPos > 0 ? Ui.chip(rankPos + "º", chipTone) : null));

                int pg = rowObj == null ? 0 : rowObj.uy(), gp = rowObj == null ? 0 : rowObj.uz(), gc = rowObj == null ? 0 : rowObj.uA();
                int sg = gp - gc;
                detailBody.add(Ui.grid(4, 8, 0,
                    Ui.stat("Pontos", Ui.color(Ui.size(Ui.strong(Integer.toString(pg)), Theme.SECTION, true), rankPos == 1 && pg > 0 ? Theme.WARNING : Theme.TEXT)),
                    Ui.stat("Gols pró", Ui.size(Ui.strong(Integer.toString(gp)), Theme.HEADING, true)),
                    Ui.stat("Contra", Ui.size(Ui.strong(Integer.toString(gc)), Theme.HEADING, true)),
                    Ui.stat("Saldo", Ui.color(Ui.size(Ui.strong(sg > 0 ? "+" + sg : Integer.toString(sg)), Theme.HEADING, true),
                        sg > 0 ? Theme.ACCENT : sg < 0 ? Theme.DANGER : Theme.MUTED))));

                if (gp + gc > 0) {
                    detailBody.add(Ui.col(5, Ui.size(Ui.muted("Proporção de gols (pró vs contra)"), Theme.CAPTION, false),
                        Ui.share(new int[] { gp, gc }, Theme.ACCENT, Theme.DANGER)));
                }
                detailBody.add(Ui.line());
                if (selected.ka() != null) {
                    JLabel coachLbl = Ui.strong(selected.ka().dS());
                    if (isHumanCoach(selected.ka())) Ui.color(coachLbl, Theme.ACCENT);
                    detailBody.add(Ui.pair("Técnico", coachLbl));
                }
                int titles = selected.cT() == null ? 0 : selected.cT().size();
                detailBody.add(Ui.pair("Títulos conquistados", Ui.color(Ui.strong(Integer.toString(titles)), titles > 0 ? Theme.WARNING : Theme.MUTED)));
            }
            boolean has = selected != null;
            calendarBtn.setEnabled(has); trophiesBtn.setEnabled(has); historyBtn.setEnabled(has);
            detailHead.revalidate(); detailHead.repaint();
            detailBody.revalidate(); detailBody.repaint();
        });

        Runnable updateCount = () -> {
            int shown = table.getRowCount(), total = rows.size();
            boolean filtering = !search.getText().trim().isEmpty();
            countLbl.setText(filtering ? shown + " de " + total : (total == 1 ? "1 seleção" : total + " seleções"));
            listCards.show(listHolder, shown == 0 ? "search" : "full");
            if (shown > 0 && table.getSelectedRow() < 0) table.setRowSelectionInterval(0, 0);
        };

        Runnable applySearch = installSearch(table, search, val ->
            val instanceof components.ae && ((components.ae) val).fg() != null ? ((components.ae) val).fg().getNome() : "", updateCount);

        boolean[] pendingJump = { false };
        Ui.Tabs[] contTabsHolder = new Ui.Tabs[1];
        Runnable jumpToMine = () -> {
            if (targetCountry < 0) return;
            search.setText("");
            int idx = findCountryIndex(rows, targetCountry);
            if (idx >= 0) {
                selectAndScroll(table, idx);
                return;
            }
            int contIdx = continentOf(targetCountry);
            if (contIdx >= 0 && contIdx < continent.getItemCount()) {
                pendingJump[0] = true;
                table.setRowSorter(null);
                continent.setSelectedIndex(contIdx);
                if (contTabsHolder[0] != null) contTabsHolder[0].select(contIdx);
            }
        };

        Runnable refresh = coalesce(() -> {
            int peak = 1;
            int myIdx = -1;
            best.ah myInView = null;
            for (int i = 0; i < rows.size(); i++) {
                components.ae entry = (components.ae) rows.get(i);
                if (entry.uy() > peak) peak = entry.uy();
                if (entry.fg() != null && (entry.fg() == humanSel || entry.fg().getPais() == targetCountry)) {
                    myIdx = i;
                    myInView = entry.fg();
                }
            }
            maxPts[0] = peak;
            String contName = continent.getSelectedItem() == null ? "Seleções" : String.valueOf(continent.getSelectedItem());
            listTitle.setText(contName);

            mineChipSlot.removeAll();
            if (myInView != null && myIdx >= 0) {
                mineChipSlot.add(clickableChip(myInView.getNome() + " · " + (myIdx + 1) + "º", Theme.ACCENT,
                    "Ir para " + myInView.getNome(), jumpToMine));
            }
            mineChipSlot.revalidate(); mineChipSlot.repaint();

            podium.removeAll();
            boolean showPodium = !rows.isEmpty() && ((components.ae) rows.get(0)).uy() > 0;
            podium.setVisible(showPodium);
            if (showPodium) {
                int show = Math.min(3, rows.size());
                for (int i = 0; i < show; i++) {
                    int idx = i;
                    components.ae entry = (components.ae) rows.get(i);
                    best.ah team = entry.fg();
                    if (team == null) continue;
                    int sg = entry.uz() - entry.uA();
                    String sub = entry.uz() + " GP · " + entry.uA() + " GC (saldo " + (sg > 0 ? "+" + sg : sg) + ")";
                    podium.add(podiumCard(i + 1, Game.crest(team, 36), null, Ui.strong(team.getNome()), sub,
                        Integer.toString(entry.uy()), entry.uy() == 1 ? "ponto" : "pontos", team == humanSel || isHumanClub(team),
                        () -> { search.setText(""); selectAndScroll(table, idx); }));
                }
            }
            podium.revalidate(); podium.repaint();

            applySearch.run();
            if (pendingJump[0]) {
                pendingJump[0] = false;
                if (myIdx >= 0) selectAndScroll(table, myIdx);
            }
            updateCount.run();
            updateDetail.run();
        });

        Ui.Tabs contTabs = comboChoices(continent, table, null, refresh);
        contTabsHolder[0] = contTabs;
        findMine.addActionListener(ev -> jumpToMine.run());
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) updateDetail.run(); });

        Ui.Card detailSheet = new Ui.Card(new BorderLayout());
        detailSheet.add(Ui.col(0, Ui.pad(detailHead, 16, 18, 14, 18), Ui.line()), BorderLayout.NORTH);
        detailSheet.add(Ui.scrollColumn(Ui.pad(detailBody, 14, 18, 14, 18)), BorderLayout.CENTER);
        JPanel actionsBox = Ui.col(8, Ui.height(calendarBtn, 36), Ui.grid(2, 8, 0, Ui.height(trophiesBtn, 36), Ui.height(historyBtn, 36)));
        detailSheet.add(Ui.col(0, Ui.line(), Ui.pad(actionsBox, 12, 18, 16, 18)), BorderLayout.SOUTH);

        JPanel topBar = Ui.row(10, contTabs, Ui.fill(), Ui.width(search, 185), findMine);
        JPanel leftCol = Ui.col(12, podium, Ui.grow(Ui.sheet(Ui.row(10, listTitle, countLbl, Ui.fill(), mineChipSlot), listHolder)));
        v.page("Ranking de seleções").close(close).body(Ui.col(14, topBar, Ui.grow(Ui.row(16, Ui.grow(Ui.align(leftCol, "fill")), Ui.width(Ui.align(detailSheet, "fill"), 350)))));
        refresh.run();
    }

    // ------------------------------------------------------------------ a.gX — Ranking de técnicos

    private static void coachRanking(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JButton trophiesBtn = Ui.primary(Ui.<JButton>field(s, "Ie"), "Troféus", "trophy");
        JComboBox<?> country = cleanCombo(Ui.<JComboBox<?>>field(s, "ue"));
        JComboBox<?> mode = Ui.field(s, "KK");
        JScrollPane mainScroll = Ui.field(s, "ut"), histScroll = Ui.field(s, "wi");
        JTable table = Ui.field(s, "KD"), histTable = Ui.field(s, "Fl");
        List<?> rows = Ui.field(s, "KC");
        best.al mine = Ui.<best.al>field(s, "KA") != null ? Ui.<best.al>field(s, "KA") : myCoach();

        int[] maxPts = { 1 };
        Tables.layout(table)
            .fixed(0, "#", 50, "Posição").with(cell((tbl, val, row, col, lbl) -> {
                int rank = tbl.convertRowIndexToModel(row) + 1;
                best.al coach = val instanceof best.al ? (best.al) val : null;
                boolean isMine = coach != null && (coach == mine || isHumanCoach(coach));
                lbl.setText(Integer.toString(rank));
                lbl.setFont(Theme.font(Theme.BODY, rank <= 3 || isMine));
                lbl.setForeground(isMine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank <= 3 ? Theme.TEXT : Theme.MUTED);
            }))
            .grow(1, "Técnico", 160, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.al)) return;
                best.al coach = (best.al) val;
                boolean isMine = coach == mine || isHumanCoach(coach);
                lbl.setText(coach.dS());
                lbl.setFont(Theme.font(Theme.BODY, isMine || tbl.convertRowIndexToModel(row) == 0));
                if (isMine) lbl.setForeground(Theme.ACCENT);
            }))
            .grow(2, "Clube atual", 200, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.al)) return;
                best.al coach = (best.al) val;
                best.ah club = coach.fg();
                if (club == null) {
                    lbl.setIcon(Game.blank(20));
                    lbl.setText("Sem clube");
                    lbl.setForeground(Theme.MUTED);
                } else {
                    lbl.setIcon(Game.crest(club, 20));
                    lbl.setText(club.getNome());
                    if (isHumanClub(club)) lbl.setForeground(Theme.ACCENT);
                }
            }))
            .fixed(3, "Pontuação", 185, null).right().with(new BarCell(() -> mode.getSelectedIndex() == 1 ? 102 : 44, (tbl, val, row) -> {
                if (!(val instanceof best.al)) return BarSpec.empty();
                best.al coach = (best.al) val;
                int rank = tbl.convertRowIndexToModel(row) + 1;
                boolean isMine = coach == mine || isHumanCoach(coach);
                boolean byRep = mode.getSelectedIndex() == 1;
                Color tone = isMine ? Theme.ACCENT : rank == 1 && (byRep || coach.lI() > 0) ? Theme.WARNING : Theme.INFO;
                Color txtTone = isMine ? Theme.ACCENT : rank == 1 && (byRep || coach.lI() > 0) ? Theme.WARNING : Theme.TEXT;
                if (byRep) return new BarSpec(reputationName(coach.getReputacao()), coach.getReputacao() + 1, best.aq.pZ.length, tone, txtTone, true);
                return new BarSpec(Integer.toString(coach.lI()), coach.lI(), Math.max(1, maxPts[0]), tone, txtTone, true);
            }))
            .fixed(4, "Títulos", 64, "Títulos conquistados").with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.al)) return;
                int titles = ((best.al) val).cr();
                lbl.setText(Integer.toString(titles));
                lbl.setFont(Theme.font(Theme.BODY, titles > 0));
                lbl.setForeground(titles > 0 ? Theme.WARNING : Theme.MUTED);
            }))
            .apply();

        Tables.layout(histTable)
            .fixed(0, "Ano", 54, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.j)) return;
                lbl.setText(Integer.toString(Game.year(((best.j) val).H())));
                lbl.setForeground(Theme.MUTED);
            }))
            .grow(1, "Clube", 130, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.j)) return;
                best.j season = (best.j) val;
                best.ah club = c.a.SR == null ? null : c.a.SR.x(season.ct());
                lbl.setIcon(club == null ? Game.blank(18) : Game.crest(club, 18));
                lbl.setText(season.ck() == null ? "-" : season.ck());
            }))
            .fixed(2, "J", 38, "Jogos")
            .fixed(3, "V", 38, "Vitórias")
            .fixed(4, "D", 38, "Derrotas")
            .fixed(5, "%V", 50, "Percentual de vitórias").with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.j)) return;
                best.j season = (best.j) val;
                if (season.w() <= 0) { lbl.setText("-"); lbl.setForeground(Theme.MUTED); return; }
                int pct = Math.round(100f * season.cm() / season.w());
                lbl.setText(pct + "%");
                lbl.setForeground(Ui.level(pct));
            }))
            .fixed(6, "Pts", 46, "Pontos no ranking")
            .fixed(7, "Tít.", 42, "Títulos na temporada").with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.j)) return;
                int titles = ((best.j) val).cr();
                lbl.setText(Integer.toString(titles));
                lbl.setForeground(titles > 0 ? Theme.WARNING : Theme.MUTED);
                lbl.setFont(Theme.font(Theme.BODY, titles > 0));
            }))
            .apply();

        JTextField search = Ui.placeholder(Ui.input(new JTextField()), "Buscar técnico ou clube");
        JButton findMine = Ui.button("Meu técnico", "target", () -> {});
        JPanel podium = Ui.grid(3, 12, 0);
        JLabel listTitle = Ui.heading("Classificação"), countLbl = Ui.muted("");
        JPanel mineChipSlot = Ui.row(0);
        JPanel detailHead = Ui.col(12);

        CardLayout listCards = new CardLayout();
        JPanel listHolder = Ui.panel(listCards);
        listHolder.add(Ui.table(mainScroll, table), "full");
        listHolder.add(Ui.empty("search", "Nenhum técnico encontrado", "Limpe a busca para ver todos os técnicos do ranking."), "search");

        JComponent histArea = Ui.orEmpty(histTable, Ui.table(histScroll, histTable),
            narrowEmpty("history", "Sem temporadas registradas", "O retrospecto por temporada aparece assim que o técnico disputar partidas.", 340));

        Runnable updateDetail = coalesce(() -> {
            fireChanged(histTable);
            best.al selected = Ui.field(s, "Es");
            detailHead.removeAll();
            if (selected != null) {
                best.ah club = selected.fg();
                boolean isMine = selected == mine || isHumanCoach(selected);
                JLabel nameLbl = Ui.size(Ui.heading(selected.dS()), Theme.HEADING, true);
                if (isMine) Ui.color(nameLbl, Theme.ACCENT);
                String clubText = club == null ? "Sem clube" : club.getNome();
                if (selected.jo() != null) clubText += " · Seleção: " + selected.jo().getNome();
                int rep = selected.getReputacao();
                JLabel repChip = Ui.chip(reputationName(rep), rep >= 4 ? Theme.WARNING : Theme.INFO);
                Icon emblem = club != null ? Game.crest(club, 42) : Icons.of("user-cog", 32, Theme.MUTED);
                detailHead.add(Ui.row(12, new JLabel(emblem), Ui.grow(Ui.col(2, Ui.row(8, nameLbl, repChip), Ui.muted(clubText))), trophiesBtn));

                int games = 0, wins = 0, losses = 0, titles = 0;
                if (selected.lO() != null) {
                    for (Object obj : selected.lO()) {
                        best.j st = (best.j) obj;
                        games += st.w(); wins += st.cm(); losses += st.co(); titles += st.cr();
                    }
                }
                int draws = Math.max(0, games - wins - losses);
                detailHead.add(Ui.grid(5, 8, 0,
                    Ui.stat("Jogos", Ui.size(Ui.strong(Integer.toString(games)), Theme.HEADING, true)),
                    Ui.stat("Vitórias", Ui.color(Ui.size(Ui.strong(Integer.toString(wins)), Theme.HEADING, true), Theme.ACCENT)),
                    Ui.stat("Derrotas", Ui.color(Ui.size(Ui.strong(Integer.toString(losses)), Theme.HEADING, true), Theme.DANGER)),
                    Ui.stat("Pontos", Ui.size(Ui.strong(Integer.toString(selected.lI())), Theme.HEADING, true)),
                    Ui.stat("Títulos", Ui.color(Ui.size(Ui.strong(Integer.toString(titles)), Theme.HEADING, true), titles > 0 ? Theme.WARNING : Theme.MUTED))));
                if (games > 0) {
                    int pct = Math.round(100f * wins / games);
                    detailHead.add(Ui.col(4,
                        Ui.row(8, Ui.size(Ui.muted(wins + " V, " + draws + " E, " + losses + " D"), Theme.CAPTION, false), Ui.fill(),
                            Ui.color(Ui.size(Ui.strong(pct + "% vitórias"), Theme.CAPTION, true), Ui.level(pct))),
                        Ui.share(new int[] { wins, draws, losses }, Theme.ACCENT, Theme.EDGE, Theme.DANGER)));
                }
            }
            trophiesBtn.setEnabled(selected != null);
            detailHead.revalidate(); detailHead.repaint();
        });

        Runnable updateCount = () -> {
            int shown = table.getRowCount(), total = rows.size();
            boolean filtering = !search.getText().trim().isEmpty();
            countLbl.setText(filtering ? shown + " de " + total : (total == 1 ? "1 técnico" : total + " técnicos"));
            listCards.show(listHolder, shown == 0 ? "search" : "full");
            if (shown > 0 && table.getSelectedRow() < 0) table.setRowSelectionInterval(0, 0);
        };

        Runnable applySearch = installSearch(table, search, val -> {
            if (!(val instanceof best.al)) return "";
            best.al coach = (best.al) val;
            return coach.dS() + " " + (coach.fg() == null ? "" : coach.fg().getNome());
        }, updateCount);

        boolean[] pendingJump = { false };
        Runnable jumpToMine = () -> {
            if (mine == null) return;
            search.setText("");
            int idx = rows.indexOf(mine);
            if (idx >= 0) {
                selectAndScroll(table, idx);
            } else if (country.getSelectedIndex() != 0) {
                pendingJump[0] = true;
                table.setRowSorter(null);
                country.setSelectedIndex(0);
            }
        };

        Runnable refresh = coalesce(() -> {
            boolean byRep = mode.getSelectedIndex() == 1;
            int peak = 1;
            int myRank = -1;
            for (int i = 0; i < rows.size(); i++) {
                best.al coach = (best.al) rows.get(i);
                if (coach.lI() > peak) peak = coach.lI();
                if (mine != null && coach == mine) myRank = i + 1;
            }
            maxPts[0] = peak;

            String scopeName = country.getSelectedIndex() <= 0 ? "Internacional" : comboLabel(country);
            listTitle.setText("Classificação · " + scopeName);
            setHeader(table, 3, byRep ? "Reputação" : "Pontos");
            mineChipSlot.removeAll();
            if (mine != null && myRank > 0) {
                mineChipSlot.add(clickableChip(mine.dS() + " · " + myRank + "º", Theme.ACCENT, "Ir para o seu técnico no ranking", jumpToMine));
            }
            findMine.setVisible(mine != null);
            mineChipSlot.revalidate(); mineChipSlot.repaint();

            podium.removeAll();
            boolean showPodium = !rows.isEmpty() && (byRep || ((best.al) rows.get(0)).lI() > 0);
            podium.setVisible(showPodium);
            if (showPodium) {
                int show = Math.min(3, rows.size());
                for (int i = 0; i < show; i++) {
                    int idx = i;
                    best.al coach = (best.al) rows.get(i);
                    best.ah club = coach.fg();
                    Icon emblem = club == null ? Icons.of("user-cog", 28, Theme.MUTED) : Game.crest(club, 36);
                    String val = byRep ? reputationName(coach.getReputacao()) : Integer.toString(coach.lI());
                    String unit = byRep ? "" : "pts";
                    String sub = (club == null ? "Sem clube" : club.getNome()) + (coach.cr() > 0 ? " · " + coach.cr() + (coach.cr() == 1 ? " título" : " títulos") : "");
                    podium.add(podiumCard(i + 1, emblem, null, Ui.person(coach.dS()), sub, val, unit, coach == mine || isHumanCoach(coach),
                        () -> { search.setText(""); selectAndScroll(table, idx); }));
                }
            }
            podium.revalidate(); podium.repaint();

            applySearch.run();
            if (pendingJump[0] && mine != null) {
                pendingJump[0] = false;
                if (myRank > 0) selectAndScroll(table, myRank - 1);
            }
            updateCount.run();
            updateDetail.run();
        });

        findMine.addActionListener(ev -> jumpToMine.run());
        Ui.Tabs modeTabs = comboChoices(mode, table, new String[] { "Por pontos", "Por reputação" }, refresh);
        country.addActionListener(ev -> refresh.run());
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) updateDetail.run(); });

        Ui.Card detailSheet = new Ui.Card(new BorderLayout());
        detailSheet.add(Ui.col(0, Ui.pad(detailHead, 16, 18, 14, 18), Ui.line()), BorderLayout.NORTH);
        detailSheet.add(histArea, BorderLayout.CENTER);

        JPanel topBar = Ui.row(10, modeTabs, Ui.fill(), Ui.width(country, 180), Ui.width(search, 190), findMine);
        JPanel leftCol = Ui.col(12, podium, Ui.grow(Ui.sheet(Ui.row(10, listTitle, countLbl, Ui.fill(), mineChipSlot), listHolder)));
        v.page("Ranking de técnicos").close(close).body(Ui.col(14, topBar, Ui.grow(Ui.row(16,
            Ui.grow(Ui.align(leftCol, "fill"), 1.22), Ui.grow(Ui.align(detailSheet, "fill"), 0.78)))));
        refresh.run();
        if (table.getSelectedRow() > 0) {
            int initialRow = table.convertRowIndexToModel(table.getSelectedRow());
            SwingUtilities.invokeLater(() -> selectAndScroll(table, initialRow));
        }
    }

    // ------------------------------------------------------------------ a.di — Galeria de troféus do clube

    private static void clubTrophies(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        best.ah club = Ui.field(s, "zY");
        components.k[] slots = Ui.field(s, "ER");

        // Collect native slots in official order plus any extra k_0 appended by mods (e.g. FIFA Club World Cup).
        List<components.k> filled = new ArrayList<>();
        Set<Component> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        if (slots != null) {
            for (components.k slot : slots) {
                if (slot != null && seen.add(slot) && Ui.<JLabel>field(slot, "Ov").isVisible()) filled.add(slot);
            }
        }
        for (Component child : s.getComponents()) {
            if (child instanceof components.k && seen.add(child) && Ui.<JLabel>field(child, "Ov").isVisible()) filled.add((components.k) child);
        }

        boolean compact = Shell.page() != null;
        int totalTitles = 0, latestYear = 0;
        List<JComponent> shelfItems = new ArrayList<>();
        for (components.k slot : filled) {
            JLabel nameLbl = Ui.field(slot, "Ov"), picLbl = Ui.field(slot, "Ow"), qtyLbl = Ui.field(slot, "Ou"), yearsLbl = Ui.field(slot, "Ot");
            String name = Ui.plain(nameLbl.getText()).trim();
            String years = Ui.plain(yearsLbl.getText()).trim();
            int qty = parseInt(qtyLbl.getText(), 1);
            totalTitles += qty;
            latestYear = Math.max(latestYear, maxYearIn(years));
            Icon raw = picLbl.getIcon();
            int picSize = compact ? 68 : 76;
            Icon pic = raw instanceof ImageIcon ? Ui.fit(raw, picSize) : Icons.of("trophy", 46, Theme.WARNING);
            shelfItems.add(trophyCard(pic, name, qty, years, compact));
        }

        String clubName = club == null ? "Clube" : club.getNome();
        String note = club == null ? "" : (club.lp() ? "Seleção nacional" : countryName(club.getPais()) + " · Reputação " + reputationName(club.getReputacao()).toLowerCase(Locale.ROOT));
        JPanel banner = Ui.card(0, Ui.row(16,
            new JLabel(Game.crest(club, 52)),
            Ui.grow(Ui.col(3, Ui.size(Ui.heading(clubName), Theme.SECTION, true), note.isEmpty() ? null : Ui.muted(note))),
            Ui.stat("Títulos", Ui.color(Ui.size(Ui.strong(Integer.toString(totalTitles)), Theme.SECTION, true), totalTitles > 0 ? Theme.WARNING : Theme.MUTED)),
            Ui.space(14, 0),
            Ui.stat("Competições", Ui.size(Ui.strong(Integer.toString(filled.size())), Theme.SECTION, true)),
            Ui.space(14, 0),
            Ui.stat("Última conquista", Ui.size(Ui.strong(latestYear > 0 ? Integer.toString(latestYear) : "-"), Theme.SECTION, true))));

        JComponent shelf;
        if (shelfItems.isEmpty()) {
            String title = isHumanClub(club) ? "A sala de troféus espera a primeira conquista" : "A sala de troféus ainda está vazia";
            String hint = isHumanClub(club)
                ? "Conquiste campeonatos com " + clubName + " para preencher esta prateleira com as taças e os anos de cada conquista."
                : clubName + " ainda não conquistou títulos nesta carreira.";
            String[] tiers = club != null && club.lp()
                ? new String[] { "Continentais", "Copa do Mundo" }
                : new String[] { "Estaduais", "Nacionais", "Continentais", "Mundial" };
            shelf = trophyEmptyShowcase(title, hint, tiers);
        } else {
            int cols = !compact && shelfItems.size() >= 4 ? 4 : 3;
            JPanel grid = Ui.grid(cols, 14, 14, shelfItems.toArray(new Component[0]));
            shelf = Ui.scrollColumn(Ui.pad(grid, 2, 0, 8, 4));
        }

        JPanel content = Ui.col(16, banner, Ui.grow(shelf));
        if (compact) {
            int h = shelfItems.isEmpty() ? 360 : Math.max(320, Math.min(500, 124 + ((shelfItems.size() + 2) / 3) * 150));
            v.card("Galeria de troféus", 920).close(close).body(Ui.height(content, h));
        } else {
            v.page("Galeria de troféus").close(close).body(content);
        }
    }

    // ------------------------------------------------------------------ a.dg — Troféus do técnico

    private static void coachTrophies(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        best.al coach = Ui.field(s, "Es");
        List<?> intl = Ui.field(s, "Eu"), nat = Ui.field(s, "Ev"), state = Ui.field(s, "Ew");
        components.l intlPane = Ui.field(s, "EA"), natPane = Ui.field(s, "EB"), statePane = Ui.field(s, "Ez");

        boolean hasRegionals = c.a.SR != null && c.a.SR.isJogaRegionais();
        String stateTitle = hasRegionals ? "Estaduais e regionais" : "Estaduais";
        int total = intl.size() + nat.size() + state.size();
        String coachName = coach == null ? "Técnico" : coach.dS();
        best.ah club = coach == null ? null : coach.fg();
        String subtitle = (club == null ? "Sem clube no momento" : club.getNome())
            + (coach != null && coach.jo() != null ? " · Seleção: " + coach.jo().getNome() : "")
            + (coach != null ? " · Reputação " + reputationName(coach.getReputacao()).toLowerCase(Locale.ROOT) : "");

        Icon emblem = club != null ? Game.crest(club, 48) : Icons.of("user-cog", 38, Theme.MUTED);
        JPanel banner = Ui.card(0, Ui.row(16,
            new JLabel(emblem),
            Ui.grow(Ui.col(3, Ui.size(Ui.heading(coachName), Theme.SECTION, true), Ui.muted(subtitle))),
            Ui.stat("Total", Ui.color(Ui.size(Ui.strong(Integer.toString(total)), Theme.SECTION, true), total > 0 ? Theme.WARNING : Theme.MUTED)),
            Ui.space(12, 0),
            Ui.stat("Internacionais", Ui.size(Ui.strong(Integer.toString(intl.size())), Theme.HEADING, true)),
            Ui.space(12, 0),
            Ui.stat("Nacionais", Ui.size(Ui.strong(Integer.toString(nat.size())), Theme.HEADING, true)),
            Ui.space(12, 0),
            Ui.stat(stateTitle, Ui.size(Ui.strong(Integer.toString(state.size())), Theme.HEADING, true))));

        JComponent body;
        if (total == 0) {
            String title = isHumanCoach(coach) ? "Sua galeria espera a primeira taça" : "Nenhum título conquistado ainda";
            String hint = isHumanCoach(coach)
                ? "Conquiste títulos estaduais, nacionais ou internacionais para montar sua prateleira pessoal de troféus."
                : coachName + " ainda não levantou troféus nesta carreira.";
            body = Ui.col(16, banner, Ui.grow(trophyEmptyShowcase(title, hint, new String[] { "Internacionais", "Nacionais", stateTitle })));
        } else {
            // Build trophy shelf with real high-res images from best.aq.x(file) grouped by competition name
            Map<String, String> trophyFiles = coachTrophyFiles(coach);
            Map<String, Integer> counts = new LinkedHashMap<>();
            Map<String, Icon> fallbackIcons = new HashMap<>();
            for (List<?> group : Arrays.asList(intl, nat, state)) {
                for (Object obj : group) {
                    if (!(obj instanceof components.aC)) continue;
                    components.aC item = (components.aC) obj;
                    String name = item.vB() == null ? "Troféu" : item.vB();
                    counts.put(name, counts.getOrDefault(name, 0) + 1);
                    if (item.vC() != null) fallbackIcons.putIfAbsent(name, item.vC());
                }
            }
            JPanel shelfRow = Ui.row(12);
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                String name = entry.getKey();
                int qty = entry.getValue();
                Icon pic = resolveTrophyImage(trophyFiles.get(name), fallbackIcons.get(name), 52);
                shelfRow.add(compactTrophyPedestal(pic, name, qty));
            }
            JScrollPane shelfScroll = Ui.scroll(Ui.pad(shelfRow, 2, 2, 6, 2));
            shelfScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
            Ui.height(shelfScroll, 120);

            JPanel columns = Ui.grid(3, 14, 0,
                coachCategorySheet(intlPane, "Internacionais", intl.size()),
                coachCategorySheet(natPane, "Nacionais", nat.size()),
                coachCategorySheet(statePane, stateTitle, state.size()));
            body = Ui.col(14, banner, shelfScroll, Ui.grow(columns));
        }

        if (Shell.page() != null) {
            v.card("Troféus do técnico", 960).close(close).body(Ui.height(body, total == 0 ? 360 : 500));
        } else {
            v.page("Troféus do técnico").close(close).body(body);
        }
    }

    private static JComponent coachCategorySheet(components.l pane, String title, int count) {
        JScrollPane scroll = Ui.field(pane, "ut");
        JTable table = Ui.field(pane, "Ox");
        Tables.layout(table)
            .grow(0, "Competição", 150, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.aC)) return;
                components.aC item = (components.aC) val;
                lbl.setIcon(item.vC() == null ? Icons.of("trophy", 16, Theme.WARNING) : Ui.fit(item.vC(), 18));
                lbl.setText(item.vB() == null ? "" : item.vB());
                lbl.setFont(Theme.font(Theme.BODY, true));
            }))
            .grow(1, "Clube", 115, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.aC)) return;
                best.ah club = ((components.aC) val).cu();
                if (club == null) return;
                lbl.setIcon(Game.crest(club, 18));
                lbl.setText(club.getNome());
            }))
            .fixed(2, "Ano", 54, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof components.aC)) return;
                lbl.setText(Integer.toString(Game.year(((components.aC) val).H())));
                lbl.setForeground(Theme.MUTED);
            }))
            .apply();
        JComponent area = Ui.orEmpty(table, Ui.table(scroll, table), narrowEmpty("trophy", "Nenhum título", "Sem conquistas nesta categoria.", 220));
        return Ui.sheet(Ui.row(8, Ui.heading(title), Ui.fill(), Ui.chip(Integer.toString(count), count > 0 ? Theme.WARNING : Theme.MUTED)), area);
    }

    // ------------------------------------------------------------------ a.H — Bola de Ouro

    private static void goldenBall(JComponent s, View v) {
        JButton close = Ui.field(s, "vm");
        JComboBox<?> country = cleanCombo(Ui.<JComboBox<?>>field(s, "ue"));
        JComboBox<?> division = cleanCombo(Ui.<JComboBox<?>>field(s, "vv"));
        components.at overallPane = Ui.field(s, "vH");
        components.at[] posPanes = {
            Ui.field(s, "vB"), Ui.field(s, "vC"), Ui.field(s, "vG"),
            Ui.field(s, "vD"), Ui.field(s, "vF"), Ui.field(s, "vE"), Ui.field(s, "vI")
        };
        String[] posNames = { "Goleiro", "Lateral Direito", "Lateral Esquerdo", "Zagueiro", "Volante", "Meia Ofensivo", "Atacante" };
        String[] posShort = { "Gol", "LD", "LE", "Zag", "Vol", "Meia", "Ata" };

        JTable overallTable = Ui.field(overallPane, "Sf");
        List<?> overallRows = Ui.field(overallPane, "vp");
        styleRatingTable(overallTable);

        JTable[] posTables = new JTable[posPanes.length];
        List<?>[] posRows = new List<?>[posPanes.length];
        for (int i = 0; i < posPanes.length; i++) {
            posTables[i] = Ui.field(posPanes[i], "Sf");
            posRows[i] = Ui.field(posPanes[i], "vp");
            styleRatingTable(posTables[i]);
        }

        // The leader of the Golden Ball, with the trophy beside the words and never under them.
        JPanel heroInner = Ui.col(10);
        JPanel trophy = Ui.detail("campeao", .7);
        JPanel stage = new JPanel(new Flex(false, 0)) {
            @Override public void doLayout() { Ui.width(trophy, getWidth() >= 700 ? 230 : 140); super.doLayout(); }
        };
        stage.setOpaque(false);
        stage.add(Ui.grow(Ui.align(Ui.pad(heroInner, 16, 18, 16, 18), "fill")));
        stage.add(Ui.align(trophy, "fill"));
        Ui.Card heroCard = new Ui.Card(new BorderLayout());
        heroCard.edge(Theme.LINE);
        heroCard.add(stage);

        JLabel overallCount = Ui.muted("");
        JPanel overallMineSlot = Ui.row(0);
        JComponent overallArea = Ui.orEmpty(overallTable, Ui.table(overallPane, overallTable),
            narrowEmpty("award", "Sem notas registradas ainda", "As notas médias da classificação geral aparecem após as primeiras rodadas.", 340));
        JPanel leftCol = Ui.col(14, heroCard,
            Ui.grow(Ui.sheet(Ui.row(10, Ui.heading("Classificação geral"), overallCount, Ui.fill(), overallMineSlot), overallArea)));

        // Right column: Summary of all 7 position winners + tabs for each position's full table
        CardLayout posCards = new CardLayout();
        JPanel posCardHolder = Ui.panel(posCards);
        JPanel summaryList = Ui.col(6);
        posCardHolder.add(Ui.scrollColumn(Ui.pad(summaryList, 4, 16, 16, 16)), "eleven");

        JPanel[] posHeaders = new JPanel[posPanes.length];
        for (int i = 0; i < posPanes.length; i++) {
            posHeaders[i] = Ui.col(0);
            JComponent area = Ui.orEmpty(posTables[i], Ui.table(posPanes[i], posTables[i]),
                narrowEmpty("award", "Sem avaliações em " + posNames[i], "Os melhores jogadores da posição aparecem conforme o campeonato avança.", 360));
            posCardHolder.add(Ui.col(0, posHeaders[i], Ui.grow(area)), "pos" + i);
        }

        Ui.Tabs posTabs = Ui.choices();
        posTabs.add("Seleção", null, true, () -> posCards.show(posCardHolder, "eleven"));
        for (int i = 0; i < posPanes.length; i++) {
            int idx = i;
            JToggleButton btn = posTabs.add(posShort[i], null, false, () -> posCards.show(posCardHolder, "pos" + idx));
            btn.setToolTipText(posNames[i]);
        }
        Ui.Card rightSheet = Ui.sheet(Ui.col(8, Ui.row(8, Ui.heading("Melhores por posição"), Ui.fill()), posTabs), posCardHolder);
        JPanel fullBody = Ui.row(16, Ui.grow(Ui.align(leftCol, "fill"), 0.94), Ui.grow(Ui.align(rightSheet, "fill"), 1.06));

        Runnable refresh = coalesce(() -> {
            fireChanged(overallTable);
            for (JTable pt : posTables) fireChanged(pt);

            String scope = comboLabel(country) + (division.getSelectedItem() == null ? "" : " · " + division.getSelectedItem());
            overallCount.setText(overallRows.isEmpty() ? "" : (overallRows.size() == 1 ? "1 jogador" : overallRows.size() + " jogadores"));

            // Find best player of the human club in overall rankings
            overallMineSlot.removeAll();
            for (int i = 0; i < overallRows.size(); i++) {
                if (!(overallRows.get(i) instanceof best.e)) continue;
                best.e cand = (best.e) overallRows.get(i);
                if (cand.x() != null && isHumanClub(cand.x().fg())) {
                    overallMineSlot.add(Ui.chip("Seu time: " + cand.x().getNome() + " (" + (i + 1) + "º · " + formatRating(cand.F()) + ")", Theme.ACCENT));
                    break;
                }
            }
            overallMineSlot.revalidate(); overallMineSlot.repaint();

            // Hero card: winner + 2nd/3rd strip when populated, or inviting season-start preview when empty
            heroInner.removeAll();
            if (!overallRows.isEmpty() && overallRows.get(0) instanceof best.e) {
                best.e first = (best.e) overallRows.get(0);
                best.F leader = first.x();
                best.ah club = leader == null ? null : leader.fg();
                boolean mine = isHumanClub(club);
                JLabel badge = Ui.chip("Bola de Ouro", Theme.WARNING);
                JLabel nameLbl = Ui.size(Ui.heading(leader == null ? "-" : leader.getNome()), Theme.SECTION, true);
                if (leader != null) nameLbl.setIcon(Game.flag(leader.getPais(), 20));
                if (mine) Ui.color(nameLbl, Theme.ACCENT);
                String clubLine = (club == null ? "" : club.getNome()) + (leader == null ? "" : " · " + Game.about(leader));
                JLabel clubLbl = Ui.muted(clubLine);
                if (club != null) clubLbl.setIcon(Game.crest(club, 18));
                JLabel avgLbl = Ui.color(Ui.number(new JLabel(formatRating(first.F()))), Theme.WARNING);
                JLabel gamesLbl = Ui.right(Ui.size(Ui.muted(((int) first.D()) + " jogos"), Theme.CAPTION, false));
                heroInner.add(Ui.row(8, new JLabel(Icons.of("award", 20, Theme.WARNING)), badge, Ui.fill(), Ui.size(Ui.muted(scope), Theme.CAPTION, false)));
                heroInner.add(Ui.row(14, Ui.grow(Ui.col(4, nameLbl, clubLbl)), Ui.col(0, Ui.right(avgLbl), gamesLbl)));

                if (overallRows.size() > 1) {
                    JPanel runners = Ui.grid(Math.min(2, overallRows.size() - 1), 12, 0);
                    for (int r = 1; r <= Math.min(2, overallRows.size() - 1); r++) {
                        best.e runner = (best.e) overallRows.get(r);
                        best.F pf = runner.x();
                        best.ah pClub = pf == null ? null : pf.fg();
                        JLabel posTag = Ui.color(Ui.size(Ui.strong((r + 1) + "º"), Theme.CAPTION, true), r == 1 ? Theme.TEXT : Theme.INFO);
                        JLabel pName = Ui.size(Ui.person(pf == null ? null : pf.getNome()), Theme.BODY, true);
                        if (isHumanClub(pClub)) Ui.color(pName, Theme.ACCENT);
                        JLabel pScore = Ui.size(Ui.strong(formatRating(runner.F())), Theme.BODY, true);
                        runners.add(Ui.row(8, posTag, new JLabel(Game.crest(pClub, 20)), Ui.grow(pName), pScore));
                    }
                    heroInner.add(Ui.line());
                    heroInner.add(runners);
                }
            } else {
                heroInner.add(Ui.row(8, new JLabel(Icons.of("award", 20, Theme.WARNING)), Ui.chip("Bola de Ouro", Theme.WARNING), Ui.fill()));
                heroInner.add(Ui.size(Ui.heading(scope), Theme.SECTION, true));
                heroInner.add(Ui.color(Ui.paragraph("A disputa pela Bola de Ouro começa nas primeiras rodadas.").hint(280), Theme.TEXT));
            }
            heroInner.revalidate(); heroInner.repaint();

            // Update 7-position summary and each position's leader header
            summaryList.removeAll();
            for (int i = 0; i < posPanes.length; i++) {
                int idx = i;
                List<?> list = posRows[i];
                best.e top = !list.isEmpty() && list.get(0) instanceof best.e ? (best.e) list.get(0) : null;
                best.F pf = top == null ? null : top.x();
                best.ah pClub = pf == null ? null : pf.fg();
                boolean mine = isHumanClub(pClub);

                JPanel rowPnl = new JPanel(new BorderLayout()) {
                    private boolean over;
                    {
                        setOpaque(false);
                        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        addMouseListener(new MouseAdapter() {
                            @Override public void mouseEntered(MouseEvent ev) { over = true; repaint(); }
                            @Override public void mouseExited(MouseEvent ev) { over = false; repaint(); }
                            @Override public void mouseClicked(MouseEvent ev) { posTabs.select(idx + 1); posCards.show(posCardHolder, "pos" + idx); }
                        });
                    }
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = Icons.smooth(g);
                        g2.setColor(over ? Theme.RAISED_HOVER : Theme.RAISED);
                        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                        g2.dispose();
                    }
                };
                JLabel posBadge = Ui.width(Ui.size(Ui.strong(posNames[i]), Theme.CAPTION, true), 120);
                Ui.color(posBadge, Theme.MUTED);
                JComponent playerPart;
                if (pf == null) {
                    playerPart = Ui.row(8, Ui.grow(Ui.size(Ui.muted("Aguardando rodadas"), Theme.BODY, false)),
                        Ui.size(Ui.muted("-"), Theme.BODY, false));
                } else {
                    JLabel nLbl = Ui.size(Ui.strong(pf.getNome()), Theme.BODY, true);
                    nLbl.setIcon(Game.flag(pf.getPais(), 16));
                    if (mine) Ui.color(nLbl, Theme.ACCENT);
                    JLabel cLbl = Ui.size(Ui.muted(pClub == null ? "-" : pClub.getNome()), Theme.CAPTION, false);
                    if (pClub != null) cLbl.setIcon(Game.crest(pClub, 16));
                    playerPart = Ui.row(10, Ui.grow(nLbl), Ui.width(cLbl, 128),
                        Ui.width(Ui.right(Ui.color(Ui.size(Ui.strong(formatRating(top.F())), Theme.HEADING, true), mine ? Theme.ACCENT : Theme.WARNING)), 52),
                        Ui.width(Ui.right(Ui.size(Ui.muted(((int) top.D()) + " J"), Theme.CAPTION, false)), 36));
                }
                rowPnl.add(Ui.pad(Ui.row(10, posBadge, Ui.grow(playerPart)), 9, 14, 9, 14));
                rowPnl.setToolTipText("Ver ranking completo de " + posNames[i]);
                summaryList.add(rowPnl);

                // Leader strip inside individual position tab
                posHeaders[i].removeAll();
                if (pf != null) {
                    JLabel nLbl = Ui.size(Ui.strong(pf.getNome()), Theme.CONTROL, true);
                    nLbl.setIcon(Game.flag(pf.getPais(), 18));
                    if (mine) Ui.color(nLbl, Theme.ACCENT);
                    String meta = (pClub == null ? "" : pClub.getNome() + " · ") + ((int) top.D()) + " jogos";
                    posHeaders[i].add(Ui.pad(Ui.row(12,
                        new JLabel(Game.crest(pClub, 34)),
                        Ui.grow(Ui.col(2, Ui.row(8, Ui.chip("1º " + posNames[i], Theme.WARNING), nLbl), Ui.muted(meta))),
                        Ui.color(Ui.size(Ui.heading(formatRating(top.F())), Theme.SECTION, true), Theme.WARNING)), 8, 16, 10, 16));
                    posHeaders[i].add(Ui.line());
                }
                posHeaders[i].revalidate(); posHeaders[i].repaint();
            }
            summaryList.revalidate(); summaryList.repaint();
        });

        country.addActionListener(ev -> refresh.run());
        division.addActionListener(ev -> refresh.run());

        JPanel topBar = Ui.row(10, Ui.muted("País"), Ui.width(country, 210), 4, Ui.muted("Divisão"), Ui.width(division, 150), Ui.fill());
        v.page("Bola de Ouro").close(close).body(Ui.col(14, topBar, Ui.grow(fullBody)));
        refresh.run();
    }

    private static void styleRatingTable(JTable table) {
        Tables.layout(table)
            .fixed(0, "#", 44, "Posição").with(cell((tbl, val, row, col, lbl) -> {
                int rank = row + 1;
                best.e item = val instanceof best.e ? (best.e) val : null;
                boolean mine = item != null && item.x() != null && isHumanClub(item.x().fg());
                lbl.setText(Integer.toString(rank));
                lbl.setFont(Theme.font(Theme.BODY, rank <= 3 || mine));
                lbl.setForeground(mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank <= 3 ? Theme.TEXT : Theme.MUTED);
            }))
            .grow(1, "Jogador", 165, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.e) || ((best.e) val).x() == null) return;
                best.F player = ((best.e) val).x();
                boolean mine = isHumanClub(player.fg());
                lbl.setIcon(Game.flag(player.getPais(), 18));
                lbl.setText(player.getNome());
                lbl.setFont(Theme.font(Theme.BODY, mine || row == 0));
                if (mine) lbl.setForeground(Theme.ACCENT);
            }))
            .grow(2, "Clube", 135, null).with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.e) || ((best.e) val).x() == null) return;
                best.ah club = ((best.e) val).x().fg();
                if (club == null) return;
                lbl.setIcon(Game.crest(club, 18));
                lbl.setText(club.getNome());
                if (isHumanClub(club)) lbl.setForeground(Theme.ACCENT);
            }))
            .fixed(3, "Média", 140, "Nota média").right().with(new BarCell(() -> 44, (tbl, val, row) -> {
                if (!(val instanceof best.e)) return BarSpec.empty();
                best.e item = (best.e) val;
                boolean mine = item.x() != null && isHumanClub(item.x().fg());
                Color tone = mine ? Theme.ACCENT : row == 0 ? Theme.WARNING : Theme.INFO;
                return new BarSpec(formatRating(item.F()), Math.max(0, Math.min(100, (int) Math.round(item.F() * 10))), 100, tone, mine ? Theme.ACCENT : row == 0 ? Theme.WARNING : Theme.TEXT, true);
            }))
            .fixed(4, "J", 46, "Jogos").with(cell((tbl, val, row, col, lbl) -> {
                if (!(val instanceof best.e)) return;
                lbl.setText(Integer.toString((int) ((best.e) val).D()));
                lbl.setForeground(Theme.MUTED);
            }))
            .apply();
    }

    // ------------------------------------------------------------------ shared visual components

    private static Ui.Card podiumCard(int rank, Icon emblem, Icon flag, JLabel nameLbl, String detail, String value, String unit, boolean mine, Runnable onClick) {
        Color tone = mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank == 2 ? Theme.MUTED : Theme.INFO;
        Color valTone = mine ? Theme.ACCENT : rank == 1 ? Theme.WARNING : rank == 2 ? Theme.TEXT : Theme.INFO;
        JLabel rankChip = Ui.chip(rank + "º", valTone);
        nameLbl.setToolTipText(nameLbl.getText());
        if (flag != null) { nameLbl.setIcon(flag); nameLbl.setIconTextGap(6); }
        if (mine) Ui.color(nameLbl, Theme.ACCENT);
        JLabel detailLbl = Ui.size(Ui.muted(detail == null ? "" : detail), Theme.CAPTION, false);
        detailLbl.setToolTipText(detail);
        JLabel valLbl = Ui.color(Ui.right(Ui.size(Ui.heading(value), value.length() > 5 ? Theme.HEADING : Theme.SECTION, true)), valTone);
        JComponent right = unit == null || unit.isEmpty() ? valLbl : Ui.col(0, valLbl, Ui.right(Ui.size(Ui.muted(unit), Theme.CAPTION, false)));

        Ui.Card card = new PodiumCard(tone, mine);
        card.add(Ui.pad(Ui.row(12,
            new JLabel(emblem),
            Ui.grow(Ui.col(2, Ui.row(6, rankChip, Ui.grow(nameLbl)), detailLbl)),
            right), 11, 14, 11, 14));
        if (onClick != null) {
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            card.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent ev) { card.color(Theme.RAISED); }
                @Override public void mouseExited(MouseEvent ev) { card.color(Theme.SURFACE); }
                @Override public void mouseClicked(MouseEvent ev) { onClick.run(); }
            });
        }
        return card;
    }

    /** Podium card with a crisp left accent stripe distinguishing 1st, 2nd, 3rd and user-owned entries. */
    private static final class PodiumCard extends Ui.Card {
        private final Color stripe;
        PodiumCard(Color stripe, boolean mine) {
            super(new BorderLayout());
            this.stripe = stripe;
            edge(mine ? Theme.ACCENT : Theme.LINE);
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = Icons.smooth(g);
            g2.setColor(stripe);
            g2.fill(new RoundRectangle2D.Double(1, 10, 3, Math.max(8, getHeight() - 20), 3, 3));
            g2.dispose();
        }
    }

    /** Atmospheric empty showcase for Trophy Rooms so first-season screens feel inviting instead of barren. */
    private static JComponent trophyEmptyShowcase(String title, String hint, String[] categories) {
        JPanel stage = Ui.stage("campeao", "all", new GridBagLayout());
        JLabel iconLbl = Ui.center(new JLabel(Icons.of("trophy", 44, Theme.WARNING)));
        JLabel titleLbl = Ui.center(Ui.size(Ui.heading(title), Theme.SECTION, true));
        Ui.Paragraph hintPara = Ui.paragraph(hint).hint(440).centered();
        JPanel hintWrap = Ui.panel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        hintWrap.add(hintPara);

        JPanel chips = Ui.panel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        for (String cat : categories) chips.add(Ui.chip(cat + " · 0", Theme.MUTED));

        JPanel inner = Ui.col(10, iconLbl, 2, titleLbl, hintWrap, 4, chips);
        stage.add(Ui.pad(inner, 24, 24, 24, 24));
        Ui.Card card = new Ui.Card(new BorderLayout());
        card.edge(Theme.LINE);
        card.add(stage);
        return card;
    }

    /** Empty state safe for narrow sidebars and modal columns (never overflows its container width). */
    private static JPanel narrowEmpty(String icon, String title, String hint, int maxWidth) {
        JLabel ico = Ui.center(new JLabel(Icons.of(icon, 32, Theme.FAINT)));
        JLabel head = Ui.center(Ui.size(Ui.heading(title), Theme.CONTROL, true));
        Ui.Paragraph body = Ui.paragraph(hint).hint(maxWidth).centered();
        body.setFont(Theme.font(Theme.BODY, false));
        JPanel inner = Ui.pad(Ui.col(8, ico, 2, head, Ui.width(body, maxWidth)), 16, 16, 16, 16);
        JPanel out = Ui.panel(new GridBagLayout());
        out.add(inner);
        return out;
    }

    private static JLabel clickableChip(String text, Color color, String tip, Runnable onClick) {
        JLabel chip = Ui.chip(text, color);
        chip.setToolTipText(tip);
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent ev) { onClick.run(); }
        });
        return chip;
    }

    private static JComponent trophyCard(Icon pic, String name, int qty, String years, boolean compact) {
        Ui.Card card = new ShelfCard();
        JLabel qtyChip = Ui.chip(qty + "x", Theme.WARNING);
        qtyChip.setToolTipText(qty + (qty == 1 ? " título" : " títulos"));
        JLabel titleLbl = Ui.size(Ui.strong(name), Theme.CONTROL, true);
        titleLbl.setToolTipText(name);
        Ui.Paragraph yearsPara = Ui.paragraph(years.isEmpty() ? "-" : years).hint(compact ? 148 : 168);
        yearsPara.setFont(Theme.font(Theme.CAPTION, false));
        JPanel niche = new TrophyNiche(pic, compact ? 76 : 86);
        card.add(Ui.row(12,
            Ui.align(niche, "center"),
            Ui.grow(Ui.align(Ui.col(6, Ui.row(8, Ui.grow(titleLbl), qtyChip), yearsPara), "start"))));
        return Ui.pad(card, 14, 14, 16, 14);
    }

    private static JComponent compactTrophyPedestal(Icon pic, String name, int qty) {
        Ui.Card card = new ShelfCard();
        JLabel badge = Ui.chip(qty + "x", Theme.WARNING);
        JLabel nameLbl = Ui.center(Ui.size(Ui.strong(name), Theme.CAPTION, true));
        nameLbl.setToolTipText(name + " (" + qty + (qty == 1 ? " título)" : " títulos)"));
        card.add(Ui.col(6, Ui.row(6, Ui.fill(), new JLabel(pic), Ui.align(badge, "start"), Ui.fill()), nameLbl));
        return Ui.width(Ui.pad(card, 10, 12, 12, 12), 148);
    }

    /** Recessed showcase niche behind a club trophy image. */
    private static final class TrophyNiche extends JPanel {
        TrophyNiche(Icon pic, int size) {
            super(new GridBagLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(size, size));
            add(new JLabel(pic));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Icons.smooth(g);
            g2.setColor(Theme.RAISED);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            g2.dispose();
        }
    }

    /** A card with a subtle shelf pedestal line along the bottom, so trophies feel displayed on a real cabinet. */
    private static final class ShelfCard extends Ui.Card {
        ShelfCard() {
            super(new BorderLayout());
            edge(Theme.LINE);
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = Icons.smooth(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(Theme.RAISED);
            g2.fill(new RoundRectangle2D.Double(1, h - 7, w - 2, 6, 4, 4));
            g2.setColor(Theme.WARNING);
            g2.fill(new RoundRectangle2D.Double(16, h - 7, Math.min(54, w - 32), 2, 2, 2));
            g2.dispose();
        }
    }

    private static final class BarSpec {
        final String text;
        final int value, max;
        final Color barColor, textColor;
        final boolean strong;
        BarSpec(String text, int value, int max, Color barColor, Color textColor, boolean strong) {
            this.text = text; this.value = value; this.max = max; this.barColor = barColor; this.textColor = textColor; this.strong = strong;
        }
        static BarSpec empty() { return new BarSpec("", 0, 1, Theme.LINE, Theme.TEXT, false); }
    }

    @FunctionalInterface private interface BarProvider { BarSpec of(JTable table, Object value, int row); }

    /** Renders a slim horizontal comparison bar alongside a right-aligned value inside a JTable cell. */
    private static final class BarCell extends JComponent implements TableCellRenderer, Tables.Custom {
        private final IntSupplier minTextWidth;
        private final BarProvider provider;
        private Color rowBg = Theme.SURFACE;
        private BarSpec spec = BarSpec.empty();
        private Font font = Theme.font(Theme.BODY, true);

        BarCell(IntSupplier minTextWidth, BarProvider provider) {
            this.minTextWidth = minTextWidth;
            this.provider = provider;
            setOpaque(true);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            rowBg = Tables.rowColor(table, row, selected);
            spec = provider.of(table, value, row);
            font = Theme.font(table.getFont().getSize(), spec.strong);
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            g.setColor(rowBg);
            g.fillRect(0, 0, w, h);
            Graphics2D g2 = Icons.smooth(g);
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            int pad = 10;
            int textW = fm.stringWidth(spec.text);
            int reserve = Math.max(textW, minTextWidth.getAsInt());
            int trackW = w - pad * 2 - reserve - 10;
            if (trackW > 22) {
                int ty = (h - 6) / 2;
                g2.setColor(Theme.LINE);
                g2.fill(new RoundRectangle2D.Double(pad, ty, trackW, 6, 6, 6));
                if (spec.value > 0 && spec.max > 0) {
                    double ratio = Math.min(1.0, spec.value / (double) spec.max);
                    double fillW = Math.max(6.0, trackW * ratio);
                    g2.setColor(spec.barColor);
                    g2.fill(new RoundRectangle2D.Double(pad, ty, fillW, 6, 6, 6));
                }
            }
            g2.dispose();
            g.setFont(font);
            g.setColor(spec.textColor);
            Ui.write(this, g, spec.text, w - pad - textW, (h - fm.getHeight()) / 2 + fm.getAscent());
        }
    }

    @FunctionalInterface private interface CellPainter { void paint(JTable table, Object value, int row, int col, JLabel label); }

    private static TableCellRenderer cell(CellPainter painter) {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                setIcon(null);
                setText("");
                setForeground(Theme.TEXT);
                setFont(Theme.font(table.getFont().getSize(), false));
                painter.paint(table, value, row, column, this);
                return this;
            }
        };
    }

    // ------------------------------------------------------------------ shared controls & helpers

    private static Ui.Tabs scopeTabs(JButton[] nativeButtons, String[] labels, String extraLabel, Runnable extraAction, Runnable afterNativeClick) {
        Ui.Tabs tabs = Ui.choices();
        boolean firstSelected = false;
        for (int i = 0; i < nativeButtons.length; i++) {
            JButton btn = nativeButtons[i];
            if (btn == null || !btn.isVisible()) continue;
            boolean sel = !firstSelected;
            firstSelected = true;
            tabs.add(labels[i], null, sel, () -> { Ui.click(btn); afterNativeClick.run(); });
        }
        if (extraLabel != null && extraAction != null) {
            tabs.add(extraLabel, null, false, extraAction);
        }
        return tabs;
    }

    private static Ui.Tabs comboChoices(JComboBox<?> combo, JTable resetSorterOf, String[] shortLabels, Runnable afterChange) {
        Ui.Tabs tabs = Ui.choices();
        int current = combo.getSelectedIndex();
        for (int i = 0; i < combo.getItemCount(); i++) {
            int idx = i;
            String label = shortLabels != null && i < shortLabels.length ? shortLabels[i] : String.valueOf(combo.getItemAt(i));
            tabs.add(label, null, i == current, () -> {
                if (resetSorterOf != null) resetSorterOf.setRowSorter(null);
                combo.setSelectedIndex(idx);
                afterChange.run();
            });
        }
        combo.addActionListener(ev -> {
            int idx = combo.getSelectedIndex();
            if (idx >= 0 && tabs.selected() != idx) tabs.select(idx);
            afterChange.run();
        });
        return tabs;
    }

    private static final JList<Object> PROBE_LIST = new JList<Object>();

    /** Styles a native JComboBox and wraps its renderer for crisp icons and dark-theme selection padding. */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static JComboBox<?> cleanCombo(JComboBox combo) {
        Ui.input(combo);
        ListCellRenderer orig = combo.getRenderer();
        combo.setRenderer(new ListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focused) {
                Component comp = orig.getListCellRendererComponent(list, value, index, selected, focused);
                if (comp instanceof JLabel) {
                    JLabel lbl = (JLabel) comp;
                    lbl.setOpaque(index >= 0);
                    lbl.setFont(Theme.font(Theme.CONTROL, false));
                    lbl.setBackground(selected ? Theme.SELECTED : Theme.SURFACE);
                    lbl.setForeground(Theme.TEXT);
                    lbl.setBorder(index >= 0 ? BorderFactory.createEmptyBorder(5, 10, 5, 10) : BorderFactory.createEmptyBorder(0, 2, 0, 2));
                    lbl.setIconTextGap(8);
                    if (lbl.getIcon() != null) lbl.setIcon(Ui.fit(lbl.getIcon(), 18));
                }
                return comp;
            }
        });
        return combo;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static String comboLabel(JComboBox<?> combo) {
        Object item = combo.getSelectedItem();
        if (item == null) return "";
        ListCellRenderer renderer = combo.getRenderer();
        Component comp = renderer.getListCellRendererComponent(PROBE_LIST, item, -1, false, false);
        if (comp instanceof JLabel && ((JLabel) comp).getText() != null && !((JLabel) comp).getText().isEmpty()) return ((JLabel) comp).getText();
        return String.valueOf(item);
    }

    private static void setHeader(JTable table, int modelCol, String title) {
        int viewCol = table.convertColumnIndexToView(modelCol);
        if (viewCol >= 0 && viewCol < table.getColumnModel().getColumnCount()) {
            table.getColumnModel().getColumn(viewCol).setHeaderValue(title);
            if (table.getTableHeader() != null) table.getTableHeader().repaint();
        }
    }

    private static String selectedCompName(JComboBox<?> comp, JComboBox<?> supercup) {
        if (supercup != null && supercup.isVisible() && supercup.getSelectedItem() != null) return comboLabel(supercup);
        return comp.getSelectedItem() == null ? "" : comboLabel(comp);
    }

    /**
     * Installs live text filtering on a JTable without breaking native setModel() + setRowSelectionInterval(0, 0).
     * Clearing the sorter synchronously on "model" property changes prevents out-of-range selection exceptions.
     */
    private static Runnable installSearch(JTable table, JTextField field, Function<Object, String> textOf, Runnable afterFilter) {
        table.addPropertyChangeListener("model", ev -> table.setRowSorter(null));
        Runnable apply = () -> {
            String query = Ui.simple(field.getText());
            if (query.isEmpty()) {
                if (table.getRowSorter() != null) table.setRowSorter(null);
            } else {
                TableRowSorter<TableModel> sorter;
                if (table.getRowSorter() instanceof TableRowSorter) {
                    @SuppressWarnings("unchecked") TableRowSorter<TableModel> existing = (TableRowSorter<TableModel>) table.getRowSorter();
                    sorter = existing;
                } else {
                    sorter = new TableRowSorter<>(table.getModel());
                    for (int col = 0; col < table.getModel().getColumnCount(); col++) sorter.setSortable(col, false);
                    table.setRowSorter(sorter);
                }
                sorter.setRowFilter(new RowFilter<TableModel, Integer>() {
                    @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) {
                        return Ui.simple(textOf.apply(row.getValue(0))).contains(query);
                    }
                });
            }
            afterFilter.run();
        };
        Ui.typed(field, apply);
        return apply;
    }

    /** Selects the row and snaps the viewport to a full-row boundary so no top row is sliced in half. */
    private static void selectAndScroll(JTable table, int modelRow) {
        if (modelRow < 0 || modelRow >= table.getModel().getRowCount()) return;
        int viewRow = table.convertRowIndexToView(modelRow);
        if (viewRow < 0 || viewRow >= table.getRowCount()) return;
        table.setRowSelectionInterval(viewRow, viewRow);
        Rectangle rect = table.getCellRect(viewRow, 0, true);
        if (table.getParent() instanceof JViewport) {
            JViewport vp = (JViewport) table.getParent();
            int viewH = vp.getHeight(), rowH = Math.max(1, table.getRowHeight());
            int targetY = Math.max(0, rect.y - viewH / 3);
            int snappedY = (targetY / rowH) * rowH;
            int maxY = Math.max(0, table.getHeight() - viewH);
            vp.setViewPosition(new Point(0, Math.min(snappedY, maxY)));
            return;
        }
        table.scrollRectToVisible(rect);
    }

    private static void fireChanged(JTable table) {
        if (table.getModel() instanceof AbstractTableModel) ((AbstractTableModel) table.getModel()).fireTableDataChanged();
    }

    private static Runnable coalesce(Runnable task) {
        boolean[] pending = { false };
        return () -> {
            if (pending[0]) return;
            pending[0] = true;
            SwingUtilities.invokeLater(() -> { pending[0] = false; task.run(); });
        };
    }

    // ------------------------------------------------------------------ domain lookups

    private static best.ah myClub() {
        best.ah cur = best.f.B();
        if (cur != null) return cur;
        if (c.a.SR != null && c.a.SR.aN() != null && !c.a.SR.aN().isEmpty()) return (best.ah) c.a.SR.aN().get(0);
        return null;
    }

    private static best.al myCoach() {
        best.ah club = myClub();
        if (club != null && club.ka() != null) return club.ka();
        if (c.a.SR != null && c.a.SR.M() != null && !c.a.SR.M().isEmpty()) return (best.al) c.a.SR.M().get(0);
        return null;
    }

    private static boolean isHumanClub(best.ah club) { return club != null && Boolean.TRUE.equals(club.jZ()); }
    private static boolean isHumanCoach(best.al coach) { return coach != null && Boolean.TRUE.equals(coach.jZ()); }

    private static String countryName(int id) {
        try { return best.ac.bl(id); } catch (Exception missing) { return ""; }
    }

    private static String continentPreposition(String name) {
        return name == null || name.isEmpty() ? "" : "na " + name;
    }

    private static int continentOf(int countryId) {
        if (c.a.SR != null && c.a.SR.aG() != null) {
            for (Object obj : c.a.SR.aG()) {
                best.Z nat = (best.Z) obj;
                if (nat.jc() == countryId) return nat.gg();
            }
        }
        try { return best.aq.ct(countryId); } catch (Exception missing) { return -1; }
    }

    private static String reputationName(int rep) {
        return rep >= 0 && rep < best.aq.pZ.length ? best.aq.pZ[rep] : "-";
    }

    private static best.F findPlayer(best.d entry, Map<best.d, best.F> cache) {
        if (cache.containsKey(entry)) return cache.get(entry);
        best.F found = null;
        best.ah club = entry.B();
        String name = entry.getNome();
        if (club != null && name != null && club.kc() != null) {
            for (Object obj : club.kc()) {
                best.F player = (best.F) obj;
                if (name.equals(player.getNome())) { found = player; break; }
            }
        }
        cache.put(entry, found);
        return found;
    }

    private static int findClubIndex(List<?> rows, best.ah club) {
        for (int i = 0; i < rows.size(); i++) if (((components.ae) rows.get(i)).fg() == club) return i;
        return -1;
    }

    private static int findCountryIndex(List<?> rows, int countryId) {
        for (int i = 0; i < rows.size(); i++) {
            best.ah team = ((components.ae) rows.get(i)).fg();
            if (team != null && team.getPais() == countryId) return i;
        }
        return -1;
    }

    /** Maps competition display names to trophy image file keys for a coach's titles. */
    private static Map<String, String> coachTrophyFiles(best.al coach) {
        Map<String, String> files = new HashMap<>();
        if (coach != null && coach.cT() != null) {
            for (Object obj : coach.cT()) {
                best.ao rec = (best.ao) obj;
                if (rec.gS() != null) addCompTrophyFile(files, rec.gS());
            }
        }
        if (c.a.SR != null) {
            best.at[] selComps = { c.a.SR.aY(), c.a.SR.sq(), c.a.SR.ym(), c.a.SR.ba(), c.a.SR.aZ(), c.a.SR.be(), c.a.SR.bf(), c.a.SR.bg(), c.a.SR.bX(), c.a.SR.yl() };
            for (best.at comp : selComps) if (comp != null) addCompTrophyFile(files, comp);
        }
        return files;
    }

    private static void addCompTrophyFile(Map<String, String> files, best.at comp) {
        String[] info = comp.mA();
        if (info != null && info.length >= 2 && info[0] != null && !info[0].isEmpty() && info[1] != null) {
            files.putIfAbsent(info[1], info[0]);
        }
    }

    private static Icon resolveTrophyImage(String fileKey, Icon fallback, int size) {
        if (fileKey != null && !fileKey.isEmpty() && best.aq.w(fileKey)) {
            ImageIcon img = best.aq.x(fileKey);
            if (img != null) return Ui.fit(img, size);
        }
        if (fallback instanceof ImageIcon) return Ui.fit(fallback, size);
        return Icons.of("trophy", Math.max(28, size - 12), Theme.WARNING);
    }

    private static String formatRating(double avg) {
        return String.format(Locale.forLanguageTag("pt-BR"), "%.2f", avg);
    }

    private static int parseInt(String text, int fallback) {
        try { return Integer.parseInt(Ui.plain(text).trim()); } catch (Exception bad) { return fallback; }
    }

    private static int maxYearIn(String text) {
        int latest = 0;
        if (text == null) return 0;
        for (String part : text.split("[^0-9]+")) {
            if (part.length() == 4) {
                int yr = parseInt(part, 0);
                if (yr > latest) latest = yr;
            }
        }
        return latest;
    }
}
