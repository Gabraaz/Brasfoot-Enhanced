package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;

/** Squad management screens: jersey numbers, loans, club history, club colors, contracts, retirement, sales and player stats. */
final class SquadScreens {
    private static final String[] POSITIONS = { "Goleiro", "Lateral", "Zagueiro", "Meia", "Atacante" };
    private static final String[] POS_PLURAL = { "Goleiros", "Laterais", "Zagueiros", "Meias", "Atacantes" };
    private static final String[] POS_SHORT = { "G", "L", "Z", "M", "A" };
    private static final int MODAL_W = 540;

    private SquadScreens() {}

    static void register() {
        Screens.add("a.ce", SquadScreens::numbers);
        Screens.add("a.bs", SquadScreens::loans);
        Screens.add("a.hw", SquadScreens::history);
        Screens.add("a.bb", SquadScreens::colors);
        Screens.add("a.fy", SquadScreens::contract);
        Screens.add("a.ji", SquadScreens::retire);
        Screens.add("a.jc", SquadScreens::sell);
        Screens.add("a.dk", SquadScreens::stats);
    }

    // ------------------------------------------------------------------ a.ce: Numeração do elenco

    private static void numbers(JComponent screen, View view) {
        best.ah club = Ui.field(screen, "ul");
        JTree tree = Ui.field(screen, "BV");
        JSpinner spinner = Ui.field(screen, "BU");
        JButton choose = Ui.field(screen, "BT"), auto = Ui.field(screen, "yW"), clearAll = Ui.field(screen, "BR");
        JButton clearOne = Ui.field(screen, "BS"), close = Ui.field(screen, "ud");
        JLabel nativeMsg = Ui.field(screen, "zh");
        boolean individual = c.a.SR != null && c.a.SR.isHabilidadeIndividual();

        List<best.F> allSquad = new ArrayList<>(), shownSquad = new ArrayList<>();
        best.F[] active = { null };
        int[] filterMode = { 0 }; // 0 = todos, 1 = sem número, 2 = numerados
        boolean[] syncing = { false };

        AbstractTableModel model = new AbstractTableModel() {
            @Override public int getRowCount() { return shownSquad.size(); }
            @Override public int getColumnCount() { return individual ? 3 : 4; }
            @Override public String getColumnName(int col) { return col == 0 ? "Nº" : col == 1 ? "Pos." : col == 2 ? "Jogador" : "Força"; }
            @Override public Object getValueAt(int row, int col) { return shownSquad.get(row); }
        };
        JTable roster = new JTable(model);
        roster.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roster.getTableHeader().setReorderingAllowed(false);
        Tables.rows(roster, 34);
        Color clubBg = club == null ? Theme.RAISED : club.kB();
        Color clubFg = club == null ? Theme.TEXT : Theme.over(clubBg, club.kC());
        Tables.Layout cols = Tables.layout(roster)
            .fixed(0, "Nº", 52, "Número da camisa").with(jerseyCell(clubBg, clubFg))
            .fixed(1, "Pos.", 46, "Posição").with(posCell())
            .grow(2, "Jogador", 180, null).with(playerNameCell());
        if (!individual) cols.fixed(3, "Força", 56, "Força").with(forceCell());
        cols.apply();

        JLabel summary = Ui.muted(""), countLabel = Ui.muted("");
        JLabel pickedName = Ui.size(Ui.heading("Selecione um jogador"), Theme.HEADING, true);
        JLabel pickedInfo = Ui.muted("Escolha um jogador à esquerda e clique em um número livre.");
        JLabel pickedBadge = jerseyPreview(clubBg, clubFg);
        JLabel feedback = Ui.color(Ui.size(Ui.muted(""), Theme.CAPTION, true), Theme.WARNING);
        Ui.quiet(clearOne, "Limpar número", "undo-2");
        Ui.quiet(clearAll, "Limpar todos", "trash-2");
        Ui.secondary(auto, "Automática", "list-checks");

        Map<Integer, best.F> owners = new HashMap<>();
        JButton[] tiles = new JButton[99];
        JPanel grid = Ui.grid(11, 6, 6);
        for (int num = 1; num <= 99; num++) {
            final int jersey = num;
            JButton tile = new JButton(String.valueOf(jersey)) {
                @Override protected void paintComponent(Graphics g) {
                    int w = getWidth(), h = getHeight();
                    Graphics2D g2 = Icons.smooth(g);
                    best.F owner = owners.get(jersey);
                    boolean mine = active[0] != null && owner == active[0];
                    boolean taken = owner != null && !mine;
                    boolean over = isEnabled() && getModel().isRollover();
                    Color fill = mine ? Theme.ACCENT : taken ? Theme.FIELD : over ? Theme.RAISED_HOVER : Theme.RAISED;
                    Color stroke = mine ? Theme.ACCENT : isFocusOwner() || over ? Theme.ACCENT : taken ? Theme.LINE : Theme.EDGE;
                    Color ink = mine ? Theme.ON_ACCENT : taken ? Theme.FAINT : Theme.TEXT;
                    g2.setColor(fill);
                    g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 8, 8));
                    g2.setColor(stroke);
                    g2.draw(new RoundRectangle2D.Double(.5, .5, w - 1, h - 1, 8, 8));
                    boolean tall = h >= 50 && owner != null;
                    if (taken && !tall) {
                        g2.setColor(Theme.EDGE);
                        g2.fillOval(w - 8, 5, 3, 3);
                    }
                    g2.dispose();
                    Font numFont = Theme.font(h >= 54 ? Theme.HEADING : Theme.CONTROL, mine || !taken);
                    g.setFont(numFont); g.setColor(ink);
                    FontMetrics fm = g.getFontMetrics();
                    String txt = getText();
                    if (tall) {
                        int numY = Math.max(fm.getAscent() + 4, h / 2 - 2);
                        Ui.write(this, g, txt, (w - fm.stringWidth(txt)) / 2, numY);
                        g.setFont(Theme.font(Theme.CAPTION, mine));
                        g.setColor(mine ? Theme.ON_ACCENT : Theme.FAINT);
                        FontMetrics fmSub = g.getFontMetrics();
                        String sub = Ui.shorten(fmSub, shortName(owner.getNome()), w - 10);
                        Ui.write(this, g, sub, (w - fmSub.stringWidth(sub)) / 2, numY + fmSub.getAscent() + 3);
                    } else {
                        Ui.write(this, g, txt, (w - fm.stringWidth(txt)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
                    }
                }
            };
            tile.setOpaque(false); tile.setContentAreaFilled(false); tile.setBorder(null); tile.setRolloverEnabled(true);
            tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tile.setPreferredSize(new Dimension(46, 34));
            tile.setMinimumSize(new Dimension(32, 26));
            tile.addActionListener(ev -> {
                if (active[0] == null) return;
                if (active[0].fn() == jersey) { Ui.click(clearOne); return; }
                spinner.setValue(jersey);
                Ui.click(choose);
            });
            tiles[num - 1] = tile;
            grid.add(Ui.grow(tile));
        }

        // Right-hand summary shown on wide screens (matches MainDashboard's 3-column rhythm).
        int[] progressVals = { 0, 1 };
        JLabel sideTotal = Ui.size(Ui.strong("0 / 0"), Theme.SECTION, true);
        JLabel sidePct = Ui.size(Ui.muted("0%"), Theme.BODY, true);
        JComponent sideBar = Ui.share(progressVals, Theme.ACCENT, Theme.LINE);
        JLabel[] posCounts = new JLabel[POS_PLURAL.length];
        JPanel posSummary = Ui.col(6);
        for (int idx = 0; idx < POS_PLURAL.length; idx++) {
            posCounts[idx] = Ui.size(Ui.muted("0 / 0"), Theme.BODY, true);
            posSummary.add(Ui.pair(POS_PLURAL[idx], posCounts[idx]));
        }
        JLabel[] starterOwners = new JLabel[11];
        JButton[] starterRows = new JButton[11];
        JPanel startersList = Ui.col(4);
        for (int idx = 0; idx < 11; idx++) {
            final int jersey = idx + 1;
            JLabel numPill = Ui.width(Ui.center(Ui.size(Ui.strong(String.valueOf(jersey)), Theme.CAPTION, true)), 26);
            starterOwners[idx] = Ui.size(Ui.muted("Livre"), Theme.BODY, false);
            JButton rowBtn = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Icons.smooth(g);
                    best.F owner = owners.get(jersey);
                    boolean mine = active[0] != null && owner == active[0];
                    boolean over = isEnabled() && getModel().isRollover();
                    Color bg = mine ? Theme.SELECTED : over ? Theme.RAISED_HOVER : Theme.FIELD;
                    g2.setColor(bg);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                    if (mine || over) {
                        g2.setColor(mine ? Theme.ACCENT : Theme.EDGE);
                        g2.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 8, 8));
                    }
                    g2.dispose();
                }
            };
            rowBtn.setLayout(new Flex(false, 8));
            rowBtn.setOpaque(false); rowBtn.setContentAreaFilled(false); rowBtn.setBorderPainted(false); rowBtn.setFocusPainted(false);
            rowBtn.setRolloverEnabled(true); rowBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Ui.pad(rowBtn, 4, 8, 4, 10);
            rowBtn.add(numPill);
            rowBtn.add(Ui.grow(starterOwners[idx]));
            rowBtn.addActionListener(ev -> {
                if (active[0] == null) return;
                best.F owner = owners.get(jersey);
                if (owner == active[0]) { Ui.click(clearOne); return; }
                if (owner == null) { spinner.setValue(jersey); Ui.click(choose); }
            });
            starterRows[idx] = rowBtn;
            startersList.add(Ui.height(rowBtn, 28));
        }
        JPanel sideCard = Ui.card(10,
            Ui.heading("Resumo da numeração"),
            Ui.row(8, sideTotal, Ui.fill(), sidePct),
            sideBar,
            Ui.line(),
            Ui.size(Ui.strong("Por posição"), Theme.BODY, true),
            posSummary,
            Ui.line(),
            Ui.size(Ui.strong("Camisas 1 a 11"), Theme.BODY, true),
            startersList);
        JScrollPane sideSummary = Ui.width(Ui.align(Ui.scrollColumn(sideCard), "fill"), 312);

        Runnable selectInTree = () -> {
            if (active[0] == null || !(tree.getModel().getRoot() instanceof DefaultMutableTreeNode)) return;
            DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
            if (root.getChildCount() == 0) return;
            DefaultMutableTreeNode group = (DefaultMutableTreeNode) root.getChildAt(0);
            for (int idx = 0; idx < group.getChildCount(); idx++) {
                DefaultMutableTreeNode leaf = (DefaultMutableTreeNode) group.getChildAt(idx);
                if (leaf.getUserObject() == active[0]) {
                    tree.setSelectionPath(new TreePath(leaf.getPath()));
                    return;
                }
            }
        };

        Runnable refreshBoard = () -> {
            owners.clear();
            int numbered = 0;
            int[] posTotal = new int[POS_PLURAL.length], posDone = new int[POS_PLURAL.length];
            for (best.F pl : allSquad) {
                int pos = pl.getPosicao();
                if (pos >= 0 && pos < posTotal.length) posTotal[pos]++;
                if (pl.fn() > 0) {
                    owners.put(pl.fn(), pl);
                    numbered++;
                    if (pos >= 0 && pos < posDone.length) posDone[pos]++;
                }
            }
            summary.setText(numbered + " de " + allSquad.size() + " numerados");
            countLabel.setText(shownSquad.size() == allSquad.size()
                ? (allSquad.size() == 1 ? "1 jogador" : allSquad.size() + " jogadores")
                : shownSquad.size() + " de " + allSquad.size());

            progressVals[0] = numbered;
            progressVals[1] = Math.max(0, allSquad.size() - numbered);
            sideTotal.setText(numbered + " / " + allSquad.size());
            sidePct.setText((allSquad.isEmpty() ? 0 : Math.round(numbered * 100f / allSquad.size())) + "%");
            sideBar.repaint();
            for (int idx = 0; idx < POS_PLURAL.length; idx++) {
                posCounts[idx].setText(posDone[idx] + " / " + posTotal[idx]);
                posCounts[idx].setForeground(posTotal[idx] > 0 && posDone[idx] == posTotal[idx] ? Theme.ACCENT : Theme.MUTED);
            }

            best.F sel = active[0];
            if (sel == null) {
                pickedName.setText("Selecione um jogador"); pickedName.setIcon(null);
                pickedInfo.setText("Escolha um jogador na lista à esquerda.");
                pickedBadge.setText("-");
                clearOne.setEnabled(false); clearOne.setToolTipText("Selecione um jogador");
            } else {
                pickedName.setText(sel.getNome()); pickedName.setIcon(Game.flag(sel.getPais(), 20));
                pickedInfo.setText(Game.about(sel));
                pickedBadge.setText(sel.fn() > 0 ? String.valueOf(sel.fn()) : "-");
                boolean hasNum = sel.fn() > 0;
                clearOne.setEnabled(hasNum);
                clearOne.setToolTipText(hasNum ? "Remover o número " + sel.fn() : "Jogador sem número");
            }
            for (int num = 1; num <= 99; num++) {
                JButton tile = tiles[num - 1];
                best.F owner = owners.get(num);
                boolean mine = sel != null && owner == sel;
                boolean taken = owner != null && !mine;
                tile.setEnabled(sel != null && !taken);
                tile.setToolTipText(mine ? "Número atual de " + sel.getNome() + " (clique para remover)"
                    : taken ? "Em uso por " + owner.getNome()
                    : sel == null ? "Selecione um jogador primeiro" : "Atribuir número " + num);
            }
            for (int idx = 0; idx < 11; idx++) {
                best.F owner = owners.get(idx + 1);
                boolean mine = sel != null && owner == sel;
                starterOwners[idx].setText(owner == null ? "Livre" : owner.getNome());
                starterOwners[idx].setForeground(mine ? Theme.ACCENT : owner == null ? Theme.FAINT : Theme.TEXT);
                starterRows[idx].setEnabled(sel != null && (owner == null || mine));
                starterRows[idx].setToolTipText(mine ? "Número atual (clique para remover)"
                    : owner == null ? "Atribuir camisa " + (idx + 1) : "Em uso por " + owner.getNome());
                starterRows[idx].repaint();
            }
            clearAll.setEnabled(numbered > 0);
            clearAll.setToolTipText(numbered > 0 ? "Remover os números de todo o elenco" : "Nenhum jogador numerado");
            auto.setEnabled(!allSquad.isEmpty());
            feedback.setText(nativeMsg.getText() == null ? "" : nativeMsg.getText().trim());
            grid.repaint();
        };

        Runnable applyFilter = () -> {
            syncing[0] = true;
            try {
                shownSquad.clear();
                for (best.F pl : allSquad) {
                    if (filterMode[0] == 1 && pl.fn() > 0) continue;
                    if (filterMode[0] == 2 && pl.fn() <= 0) continue;
                    shownSquad.add(pl);
                }
                model.fireTableDataChanged();
                int idx = active[0] == null ? -1 : shownSquad.indexOf(active[0]);
                if (idx < 0 && !shownSquad.isEmpty()) idx = 0;
                if (idx >= 0) {
                    active[0] = shownSquad.get(idx);
                    roster.setRowSelectionInterval(idx, idx);
                    selectInTree.run();
                } else active[0] = null;
            } finally { syncing[0] = false; }
            refreshBoard.run();
        };

        Runnable reload = () -> {
            allSquad.clear();
            List<?> nativeList = Ui.field(screen, "BQ");
            for (Object obj : nativeList) if (obj instanceof best.F) allSquad.add((best.F) obj);
            applyFilter.run();
        };

        roster.getSelectionModel().addListSelectionListener(ev -> {
            if (ev.getValueIsAdjusting() || syncing[0]) return;
            int row = roster.getSelectedRow();
            active[0] = row >= 0 && row < shownSquad.size() ? shownSquad.get(row) : null;
            selectInTree.run();
            refreshBoard.run();
        });
        tree.addPropertyChangeListener("model", ev -> SwingUtilities.invokeLater(reload));
        nativeMsg.addPropertyChangeListener("text", ev -> feedback.setText(nativeMsg.getText() == null ? "" : nativeMsg.getText().trim()));
        reload.run();

        Ui.Tabs squadFilter = Ui.choices(0, idx -> { filterMode[0] = idx; applyFilter.run(); }, "Todos", "Sem nº", "Numerados");
        JComponent listBody = Ui.orEmpty(roster, Ui.table(roster),
            Ui.empty("users", "Nenhum jogador nesta lista", "Mude o filtro acima ou adicione jogadores ao elenco."));
        JPanel leftHead = Ui.col(8, Ui.row(10, Ui.heading("Elenco"), Ui.fill(), countLabel), squadFilter);
        JPanel left = Ui.width(Ui.align(Ui.sheet(leftHead, listBody), "fill"), 388);

        JPanel pickedHeader = Ui.row(12, pickedBadge, Ui.grow(Ui.col(2, pickedName, pickedInfo)), clearOne);
        JPanel boardHead = Ui.row(10, Ui.size(Ui.strong("Escolha um número entre 1 e 99"), Theme.BODY, true), Ui.fill(), feedback);
        JPanel legend = Ui.row(14,
            dot("Do jogador", Theme.ACCENT, Theme.ACCENT),
            dot("Livre", Theme.RAISED, Theme.EDGE),
            dot("Ocupado", Theme.FIELD, Theme.LINE),
            Ui.fill(),
            Ui.size(Ui.muted("Selecione um jogador à esquerda e clique no número"), Theme.CAPTION, false));
        JPanel center = Ui.grow(Ui.align(Ui.card(12, pickedHeader, Ui.line(), boardHead, Ui.grow(grid), legend), "fill"));

        JPanel body = new JPanel(new Flex(false, 16)) {
            @Override public void doLayout() {
                boolean wide = getWidth() >= 1480;
                if (sideSummary.isVisible() != wide) sideSummary.setVisible(wide);
                super.doLayout();
            }
        };
        body.setOpaque(false);
        body.add(left);
        body.add(center);
        body.add(sideSummary);

        view.page("Numeração do elenco").subtitle(summary).close(close).actions(clearAll, auto).body(body);
        if (club != null) view.titled(Ui.row(10, new JLabel(Game.crest(club, 32)), Ui.title("Numeração do elenco")));
    }

    private static String shortName(String full) {
        if (full == null || full.trim().isEmpty()) return "";
        String[] parts = full.trim().split("\\s+");
        return parts.length <= 1 ? parts[0] : parts[parts.length - 1];
    }

    private static JLabel jerseyPreview(Color bg, Color fg) {
        JLabel badge = new JLabel("-", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                boolean has = !"-".equals(getText());
                g2.setColor(has ? bg : Theme.FIELD);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(has ? Theme.EDGE : Theme.LINE);
                g2.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
                g.setFont(getFont()); g.setColor(has ? fg : Theme.FAINT);
                FontMetrics fm = g.getFontMetrics(); String txt = getText();
                Ui.write(this, g, txt, (getWidth() - fm.stringWidth(txt)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            }
        };
        badge.setFont(Theme.font(Theme.SECTION, true));
        return Ui.width(Ui.height(badge, 44), 48);
    }

    private static JPanel dot(String label, Color tone, Color edge) {
        JComponent swatch = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                g2.setColor(tone); g2.fill(new RoundRectangle2D.Double(0, 1, 12, 12, 4, 4));
                g2.setColor(edge); g2.draw(new RoundRectangle2D.Double(.5, 1.5, 11, 11, 4, 4));
                g2.dispose();
            }
        };
        return Ui.row(6, Ui.width(Ui.height(swatch, 14), 12), Ui.size(Ui.muted(label), Theme.CAPTION, false));
    }

    private static TableCellRenderer jerseyCell(Color bg, Color fg) {
        final class Cell extends JComponent implements TableCellRenderer, Tables.Custom {
            private Color rowBg = Theme.SURFACE; private int num;
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                rowBg = Tables.rowColor(tbl, row, sel);
                num = val instanceof best.F ? ((best.F) val).fn() : 0;
                return this;
            }
            @Override protected void paintComponent(Graphics g) {
                g.setColor(rowBg); g.fillRect(0, 0, getWidth(), getHeight());
                int bw = 34, bh = 22, bx = (getWidth() - bw) / 2, by = (getHeight() - bh) / 2;
                if (num > 0) {
                    Graphics2D g2 = Icons.smooth(g); g2.setColor(bg); g2.fillRoundRect(bx, by, bw, bh, 7, 7); g2.dispose();
                    g.setFont(Theme.font(Theme.BODY, true)); g.setColor(fg);
                    String txt = String.valueOf(num); FontMetrics fm = g.getFontMetrics();
                    Ui.write(this, g, txt, (getWidth() - fm.stringWidth(txt)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                } else {
                    g.setFont(Theme.font(Theme.BODY, false)); g.setColor(Theme.FAINT);
                    FontMetrics fm = g.getFontMetrics();
                    Ui.write(this, g, "-", (getWidth() - fm.stringWidth("-")) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
            }
        }
        return new Cell();
    }

    private static TableCellRenderer posCell() {
        final class Cell extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                int pos = val instanceof best.F ? ((best.F) val).getPosicao() : -1;
                setText(pos >= 0 && pos < POS_SHORT.length ? POS_SHORT[pos] : "-");
                setHorizontalAlignment(SwingConstants.CENTER);
                setForeground(Theme.MUTED);
                setFont(Theme.font(Theme.BODY, true));
                return this;
            }
        }
        return new Cell();
    }

    private static TableCellRenderer playerNameCell() {
        final class Cell extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                best.F pl = val instanceof best.F ? (best.F) val : null;
                setText(pl == null ? "" : pl.getNome());
                setIcon(pl == null ? null : Boolean.TRUE.equals(pl.gm()) ? Icons.star(14, Theme.DANGER) : Boolean.TRUE.equals(pl.ff()) ? Icons.star(14, Theme.WARNING) : null);
                setHorizontalAlignment(SwingConstants.LEADING);
                setForeground(Theme.TEXT);
                setFont(Theme.font(Theme.BODY, false));
                return this;
            }
        }
        return new Cell();
    }

    private static TableCellRenderer forceCell() {
        final class Cell extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                int force = val instanceof best.F ? ((best.F) val).fi() : 0;
                setText(force > 0 ? String.valueOf(force) : "-");
                setHorizontalAlignment(SwingConstants.CENTER);
                setForeground(force >= 65 ? Theme.ACCENT : Theme.MUTED);
                setFont(Theme.font(Theme.BODY, true));
                return this;
            }
        }
        return new Cell();
    }

    // ------------------------------------------------------------------ a.bs: Jogadores emprestados

    private static void loans(JComponent screen, View view) {
        best.ah club = Ui.field(screen, "Af");
        JButton close = Ui.field(screen, "Am");
        JLabel nativeInCount = Ui.field(screen, "An"), nativeOutCount = Ui.field(screen, "Ao");

        int[] inCap = { 0, 4 }, outCap = { 0, 10 }, availCap = { 0, 0, 10 };
        JLabel inBig = Ui.size(Ui.strong("0 / 4"), Theme.SECTION, true);
        JLabel outBig = Ui.size(Ui.strong("0 / 10"), Theme.SECTION, true);
        JLabel availBig = Ui.size(Ui.strong("0"), Theme.SECTION, true);
        JLabel inChip = Ui.chip("4 vagas livres", Theme.ACCENT);
        JLabel outChip = Ui.chip("10 restantes", Theme.INFO);
        JLabel availChip = Ui.chip("0 / 10 no limite", Theme.MUTED);
        JLabel inCount = Ui.muted("0 jogadores"), outCount = Ui.muted("0 jogadores");
        JComponent inBar = Ui.share(inCap, Theme.ACCENT, Theme.LINE);
        JComponent outBar = Ui.share(outCap, Theme.INFO, Theme.LINE);
        JComponent availBar = Ui.share(availCap, Theme.INFO, Theme.WARNING, Theme.LINE);

        JPanel inRows = Ui.col(0), outRows = Ui.col(0);
        CardLayout inCards = new CardLayout(), outCards = new CardLayout();
        JPanel inBody = Ui.panel(inCards), outBody = Ui.panel(outCards);
        inBody.add(Ui.scrollColumn(inRows), "list");
        inBody.add(Ui.empty("repeat", "Nenhum jogador emprestado no seu time",
            "Busque jogadores disponíveis por empréstimo na Procura ou na tela de outros times."), "empty");
        outBody.add(Ui.scrollColumn(outRows), "list");
        outBody.add(Ui.empty("repeat", "Nenhum jogador emprestado a outros times",
            "Para oferecer um jogador por empréstimo, use o menu Mais na tela do elenco."), "empty");

        Runnable rebuild = () -> {
            JPanel nativeIn = Ui.field(screen, "xb"), nativeOut = Ui.field(screen, "Ah");
            List<?> inList = Ui.field(screen, "Ai"), outList = Ui.field(screen, "Aj");
            int inUsed = inList == null ? 0 : inList.size();
            int outUsed = outList == null ? 0 : outList.size();
            int loanable = club == null ? 0 : club.kr();

            inCap[0] = Math.min(inUsed, 4); inCap[1] = Math.max(0, 4 - inUsed);
            outCap[0] = Math.min(outUsed, 10); outCap[1] = Math.max(0, 10 - outUsed);
            availCap[0] = Math.min(outUsed, 10);
            availCap[1] = Math.min(loanable, Math.max(0, 10 - availCap[0]));
            availCap[2] = Math.max(0, 10 - availCap[0] - availCap[1]);

            inBig.setText(inUsed + " / 4");
            inBig.setForeground(inUsed >= 4 ? Theme.WARNING : Theme.TEXT);
            int inFree = Math.max(0, 4 - inUsed);
            inChip.setText(inFree == 0 ? "Limite atingido" : inFree == 1 ? "1 vaga livre" : inFree + " vagas livres");
            inChip.setForeground(inFree == 0 ? Theme.WARNING : Theme.ACCENT);

            outBig.setText(outUsed + " / 10");
            outBig.setForeground(outUsed >= 10 ? Theme.WARNING : Theme.TEXT);
            int outFree = Math.max(0, 10 - outUsed);
            outChip.setText(outFree == 0 ? "Limite atingido" : outFree + " disponíveis");
            outChip.setForeground(outFree == 0 ? Theme.WARNING : Theme.INFO);

            availBig.setText(String.valueOf(loanable));
            int totalOut = outUsed + loanable;
            availChip.setText(totalOut + " / 10 no limite");
            availChip.setForeground(totalOut >= 10 ? Theme.WARNING : loanable > 0 ? Theme.INFO : Theme.MUTED);

            inCount.setText(inUsed == 1 ? "1 jogador" : inUsed + " jogadores");
            outCount.setText(outUsed == 1 ? "1 jogador" : outUsed + " jogadores");
            inBar.repaint(); outBar.repaint(); availBar.repaint();

            boolean hasIn = fillLoanList(inRows, nativeIn, true);
            boolean hasOut = fillLoanList(outRows, nativeOut, false);
            inCards.show(inBody, hasIn ? "list" : "empty");
            outCards.show(outBody, hasOut ? "list" : "empty");
        };

        nativeInCount.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(rebuild));
        nativeOutCount.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(rebuild));
        rebuild.run();

        JPanel inKpi = Ui.card(8,
            Ui.row(8, Ui.heading("No seu time"), Ui.fill(), inChip),
            Ui.row(8, inBig, Ui.fill(), Ui.size(Ui.muted("vagas disponíveis (máx. 4)"), Theme.CAPTION, false)),
            inBar);
        JPanel outKpi = Ui.card(8,
            Ui.row(8, Ui.heading("Em outros times"), Ui.fill(), outChip),
            Ui.row(8, outBig, Ui.fill(), Ui.size(Ui.muted("limite de empréstimos (máx. 10)"), Theme.CAPTION, false)),
            outBar);
        JPanel availKpi = Ui.card(8,
            Ui.row(8, Ui.heading("Disponíveis no elenco"), Ui.fill(), availChip),
            Ui.row(8, availBig, Ui.fill(), Ui.size(Ui.muted("ofertados pelo menu Mais"), Theme.CAPTION, false)),
            availBar);

        JPanel leftSheet = Ui.grow(Ui.align(Ui.sheet(
            Ui.row(10, Ui.heading("Jogadores emprestados no seu time"), Ui.fill(), inCount), inBody), "fill"));
        JPanel rightSheet = Ui.grow(Ui.align(Ui.sheet(
            Ui.row(10, Ui.heading("Seus jogadores emprestados em outros times"), Ui.fill(), outCount), outBody), "fill"));

        JPanel body = Ui.col(16, Ui.grid(3, 16, 0, inKpi, outKpi, availKpi), Ui.grow(Ui.row(16, leftSheet, rightSheet)));

        view.page("Jogadores emprestados").limit(1440);
        if (club != null) view.titled(Ui.row(10, new JLabel(Game.crest(club, 32)), Ui.title("Jogadores emprestados"))).subtitle(club.getNome());
        view.close(close).body(body);
    }

    private static boolean fillLoanList(JPanel target, JPanel nativeHolder, boolean incoming) {
        target.removeAll();
        List<components.H> items = new ArrayList<>();
        if (nativeHolder != null) {
            for (Component child : nativeHolder.getComponents()) {
                if (child instanceof components.H) {
                    components.t loan = Ui.field(child, "Qk");
                    if (loan != null && loan.x() != null) items.add((components.H) child);
                }
            }
        }
        for (int idx = 0; idx < items.size(); idx++) {
            if (idx > 0) target.add(Ui.line());
            target.add(loanRow(items.get(idx), incoming, idx % 2 == 1));
        }
        target.revalidate(); target.repaint();
        return !items.isEmpty();
    }

    private static JPanel loanRow(components.H nativeRow, boolean incoming, boolean striped) {
        components.t loan = Ui.field(nativeRow, "Qk");
        best.F pl = loan.x();
        best.ah otherClub = incoming ? loan.tP() : pl.fg();
        JButton nativeStats = Ui.field(nativeRow, "Ql"), nativeCancel = Ui.field(nativeRow, "Qm");

        int pos = pl.getPosicao();
        JLabel posChip = Ui.chip(pos >= 0 && pos < POS_SHORT.length ? POS_SHORT[pos] : "-", Theme.MUTED);
        JLabel name = Ui.strong(pl.getNome());
        name.setIcon(Game.flag(pl.getPais(), 16));
        String meta = pl.getIdade() + " anos"
            + (c.a.SR != null && c.a.SR.isHabilidadeIndividual() ? "" : " · Força " + pl.fi())
            + " · " + Game.money(pl.fj());

        JLabel clubLabel = Ui.muted(otherClub == null ? "-" : (incoming ? "Origem: " : "Jogando em ") + otherClub.getNome());
        if (otherClub != null) clubLabel.setIcon(Game.crest(otherClub, 16));
        JLabel until = Ui.size(Ui.muted("Até " + best.a.a(loan.tO())), Theme.CAPTION, false);
        Ui.icon(until, "calendar", 14);

        JButton statsBtn = Ui.iconButton(new JButton(), "chart-column", "Ver estatísticas do jogador");
        statsBtn.addActionListener(ev -> Ui.click(nativeStats));
        JButton cancelBtn = Ui.quiet(new JButton(), incoming ? "Devolver" : "Encerrar", "undo-2");
        cancelBtn.setToolTipText("Cancelar empréstimo");
        cancelBtn.addActionListener(ev -> Ui.click(nativeCancel));

        JPanel info = Ui.col(4,
            Ui.row(8, posChip, Ui.grow(name), Ui.size(Ui.muted(meta), Theme.CAPTION, false)),
            Ui.row(12, Ui.grow(clubLabel), until));
        JPanel row = Ui.pad(Ui.row(10, Ui.grow(info), statsBtn, cancelBtn), 12, 18, 12, 14);
        row.setOpaque(true);
        row.setBackground(striped ? Theme.STRIPE : Theme.SURFACE);
        return row;
    }

    // ------------------------------------------------------------------ a.hw: Retrospecto do time

    private static void history(JComponent screen, View view) {
        best.ah club = Ui.field(screen, "uk");
        List<?> raw = Ui.field(screen, "Lv");
        JButton close = Ui.field(screen, "vm");

        // Group competitions under their season total (already ordered newest first by a.hw.sg()).
        List<SeasonGroup> groups = new ArrayList<>();
        List<components.af> current = new ArrayList<>();
        int totalJ = 0, totalV = 0, totalE = 0, totalD = 0, totalGP = 0, totalGC = 0;
        int titles = 0, runnersUp = 0, promotions = 0, relegations = 0;
        if (raw != null) for (Object obj : raw) {
            if (!(obj instanceof components.af)) continue;
            components.af rec = (components.af) obj;
            if (rec.tt()) {
                groups.add(new SeasonGroup(rec, new ArrayList<>(current)));
                current.clear();
            } else {
                current.add(rec);
                totalJ += rec.w(); totalV += rec.cm(); totalE += rec.uF(); totalD += rec.co();
                totalGP += rec.ls(); totalGC += rec.lt();
                if (rec.lx()) titles++;
                else if (rec.ly()) runnersUp++;
                if (rec.lw() == 1) promotions++;
                else if (rec.lw() == 0) relegations++;
            }
        }
        if (!current.isEmpty()) groups.add(new SeasonGroup(null, current));

        int pct = totalJ > 0 ? Math.round((totalV * 3f + totalE) * 100f / (totalJ * 3f)) : 0;
        int sg = totalGP - totalGC;
        String avgGoals = totalJ > 0 ? String.format(Locale.forLanguageTag("pt-BR"), "%.2f", totalGP / (double) totalJ) : "-";

        JLabel pctNum = Ui.color(Ui.number(new JLabel(totalJ > 0 ? pct + "%" : "-")), totalJ == 0 ? Theme.MUTED : pct >= 60 ? Theme.ACCENT : pct >= 45 ? Theme.TEXT : Theme.DANGER);
        JLabel gamesNum = Ui.number(new JLabel(String.valueOf(totalJ)));
        JLabel titlesNum = Ui.color(Ui.number(new JLabel(String.valueOf(titles))), titles > 0 ? Theme.WARNING : Theme.MUTED);
        JPanel heroNumbers = Ui.grid(3, 10, 0, Ui.stat("Aproveitamento", pctNum), Ui.stat("Jogos", gamesNum), Ui.stat("Títulos", titlesNum));

        JComponent wdlBar = Ui.share(new int[] { totalV, totalE, totalD }, Theme.ACCENT, Theme.WARNING, Theme.DANGER);
        JPanel wdlRow = Ui.grid(3, 8, 0,
            metricPct("Vitórias", totalV, totalJ, Theme.ACCENT),
            metricPct("Empates", totalE, totalJ, Theme.WARNING),
            metricPct("Derrotas", totalD, totalJ, Theme.DANGER));

        JPanel goalsRow = Ui.col(5,
            Ui.pair("Gols marcados", Ui.strong(String.valueOf(totalGP))),
            Ui.pair("Gols sofridos", Ui.strong(String.valueOf(totalGC))),
            Ui.pair("Saldo de gols", Ui.color(Ui.strong(signed(sg)), sg > 0 ? Theme.ACCENT : sg < 0 ? Theme.DANGER : Theme.MUTED)),
            Ui.pair("Média de gols por jogo", Ui.strong(avgGoals)));

        JPanel honors = Ui.row(8);
        if (titles > 0) honors.add(Ui.chip(titles + (titles == 1 ? " título" : " títulos"), Theme.WARNING));
        if (runnersUp > 0) honors.add(Ui.chip(runnersUp + (runnersUp == 1 ? " vice" : " vices"), Theme.INFO));
        if (promotions > 0) honors.add(Ui.chip(promotions + (promotions == 1 ? " acesso" : " acessos"), Theme.ACCENT));
        if (relegations > 0) honors.add(Ui.chip(relegations + (relegations == 1 ? " queda" : " quedas"), Theme.DANGER));
        if (honors.getComponentCount() > 0) honors.add(Ui.fill());

        JPanel summaryCard = Ui.pad(Ui.card(9,
            Ui.heading("Resumo geral"),
            heroNumbers,
            wdlBar,
            wdlRow,
            Ui.line(),
            goalsRow,
            honors.getComponentCount() > 0 ? Ui.line() : null,
            honors.getComponentCount() > 0 ? honors : null), 14, 18, 14, 18);

        JPanel chartCard = null;
        if (!groups.isEmpty()) {
            boolean multiSeason = groups.size() > 1;
            int chartH = multiSeason ? 116 : Math.max(84, Math.min(groups.get(0).comps.size(), 6) * 26 + 4);
            chartCard = Ui.pad(Ui.card(10,
                Ui.row(8, Ui.heading("Aproveitamento"), Ui.fill(), Ui.size(Ui.muted(multiSeason ? "Por temporada" : "Por competição"), Theme.CAPTION, false)),
                Ui.height(multiSeason ? seasonBarsChart(groups) : competitionBarsChart(groups.get(0).comps), chartH)), 14, 18, 14, 18);
        }

        JScrollPane leftCol = Ui.width(Ui.align(Ui.scrollColumn(Ui.col(12, summaryCard, chartCard)), "fill"), 372);

        JPanel timeline = Ui.col(16);
        JComboBox<String> yearFilter = Ui.input(new JComboBox<>());
        yearFilter.addItem("Todas as temporadas");
        for (SeasonGroup grp : groups) yearFilter.addItem(grp.year());
        yearFilter.setVisible(groups.size() > 1);

        Runnable renderTimeline = () -> {
            timeline.removeAll();
            int selIdx = yearFilter.getSelectedIndex();
            List<SeasonGroup> visible = selIdx <= 0 ? groups : Collections.singletonList(groups.get(selIdx - 1));
            if (visible.isEmpty()) {
                timeline.add(Ui.height(Ui.empty("chart-column", "Sem partidas registradas", "O retrospecto por competição aparece aqui conforme o clube entra em campo."), 320));
            } else {
                for (SeasonGroup grp : visible) timeline.add(seasonBlock(grp));
            }
            timeline.revalidate(); timeline.repaint();
        };
        yearFilter.addActionListener(ev -> renderTimeline.run());
        renderTimeline.run();

        JLabel seasonCount = Ui.muted(groups.size() == 1 ? "1 temporada" : groups.size() + " temporadas");
        JPanel sheetHead = Ui.row(12, Ui.heading("Histórico por temporada"), seasonCount, Ui.fill(), yearFilter.isVisible() ? Ui.width(yearFilter, 190) : null);
        JPanel rightSheet = Ui.grow(Ui.align(Ui.sheet(sheetHead, Ui.scrollColumn(Ui.pad(timeline, 0, 0, 12, 0))), "fill"));

        JPanel body = Ui.row(16, leftCol, rightSheet);
        view.page("Retrospecto").limit(1440);
        if (club != null) view.titled(Ui.row(10, new JLabel(Game.crest(club, 32)), Ui.title("Retrospecto"))).subtitle(club.getNome());
        view.close(close).body(body);
    }

    private static final class SeasonGroup {
        final components.af total;
        final List<components.af> comps;
        SeasonGroup(components.af total, List<components.af> comps) { this.total = total; this.comps = comps; }
        String year() { return total != null ? total.uD() : comps.isEmpty() ? "-" : comps.get(0).uD(); }
        int games() { return total != null ? total.w() : sum(0); }
        int wins() { return total != null ? total.cm() : sum(1); }
        int draws() { return total != null ? total.uF() : sum(2); }
        int losses() { return total != null ? total.co() : sum(3); }
        int gf() { return total != null ? total.ls() : sum(4); }
        int ga() { return total != null ? total.lt() : sum(5); }
        int pct() { int g = games(); return g > 0 ? Math.round((wins() * 3f + draws()) * 100f / (g * 3f)) : 0; }
        private int sum(int kind) {
            int out = 0;
            for (components.af rec : comps) out += kind == 0 ? rec.w() : kind == 1 ? rec.cm() : kind == 2 ? rec.uF() : kind == 3 ? rec.co() : kind == 4 ? rec.ls() : rec.lt();
            return out;
        }
    }

    private static JPanel seasonBlock(SeasonGroup grp) {
        String coach = grp.total == null ? null : grp.total.uE();
        JLabel yearLbl = Ui.size(Ui.heading(grp.year()), Theme.HEADING, true);
        JLabel coachLbl = coach != null && !coach.trim().isEmpty() ? Ui.icon(Ui.muted("Técnico: " + coach.trim()), "circle-user", 15) : null;
        JLabel pctLbl = Ui.color(Ui.size(Ui.strong(grp.games() > 0 ? grp.pct() + "%" : "-"), Theme.BODY, true),
            grp.games() == 0 ? Theme.MUTED : grp.pct() >= 60 ? Theme.ACCENT : grp.pct() >= 45 ? Theme.TEXT : Theme.DANGER);
        JComponent miniShare = Ui.width(Ui.share(new int[] { grp.wins(), grp.draws(), grp.losses() }, Theme.ACCENT, Theme.WARNING, Theme.DANGER), 104);

        JPanel headBar = Ui.pad(Ui.row(12, yearLbl, coachLbl, Ui.fill(), miniShare, pctLbl), 10, 18, 10, 18);
        headBar.setOpaque(true); headBar.setBackground(Theme.RAISED);

        JPanel colsHead = Ui.pad(Ui.row(6,
            Ui.grow(Ui.size(Ui.muted("Competição"), Theme.CAPTION, true)),
            Ui.width(Ui.size(Ui.muted("Colocação"), Theme.CAPTION, true), 180),
            numHead("J", 38), numHead("V", 38), numHead("E", 38), numHead("D", 38), numHead("GP", 42), numHead("GC", 42), numHead("SG", 46), numHead("Aprov.", 52)), 7, 18, 7, 18);
        colsHead.setOpaque(true); colsHead.setBackground(Theme.FIELD);

        JPanel block = Ui.col(0, Ui.line(), headBar, colsHead);
        for (int idx = 0; idx < grp.comps.size(); idx++) {
            block.add(Ui.line());
            block.add(compRow(grp.comps.get(idx), idx % 2 == 1));
        }
        if (grp.comps.size() > 1 || grp.total != null) {
            block.add(Ui.line());
            int sg = grp.gf() - grp.ga();
            int pct = grp.pct();
            JPanel totRow = Ui.pad(Ui.row(6,
                Ui.grow(Ui.strong("Total em " + grp.year())),
                Ui.width(Ui.muted(""), 180),
                numCell(grp.games(), 38, Theme.TEXT, true),
                numCell(grp.wins(), 38, Theme.ACCENT, true),
                numCell(grp.draws(), 38, Theme.WARNING, true),
                numCell(grp.losses(), 38, Theme.DANGER, true),
                numCell(grp.gf(), 42, Theme.TEXT, true),
                numCell(grp.ga(), 42, Theme.MUTED, true),
                strCell(signed(sg), 46, sg > 0 ? Theme.ACCENT : sg < 0 ? Theme.DANGER : Theme.MUTED, true),
                strCell(grp.games() > 0 ? pct + "%" : "-", 52, grp.games() == 0 ? Theme.MUTED : pct >= 60 ? Theme.ACCENT : pct >= 45 ? Theme.TEXT : Theme.DANGER, true)), 9, 18, 9, 18);
            totRow.setOpaque(true); totRow.setBackground(Theme.FIELD);
            block.add(totRow);
        }
        block.add(Ui.line());
        return block;
    }

    private static JPanel compRow(components.af rec, boolean striped) {
        String place = rec.uG() == null ? "" : rec.uG().replace(" º", "º").trim();
        boolean hasEvent = rec.lw() == 1 || rec.lw() == 0 || rec.lx() || rec.ly() || rec.lz();
        String iconName = rec.lw() == 1 ? "arrow-up" : rec.lw() == 0 ? "arrow-down" : rec.lx() ? "trophy" : rec.ly() ? "award" : "x";
        Color tone = rec.lw() == 1 ? Theme.ACCENT : rec.lw() == 0 ? Theme.DANGER : rec.lx() ? Theme.WARNING : rec.ly() ? Theme.INFO : rec.lz() ? Theme.DANGER : Theme.TEXT;
        JLabel placeLbl = Ui.size(Ui.text(place.isEmpty() ? "Em andamento" : place), Theme.BODY, rec.lx() || rec.ly() || rec.lw() == 1 || rec.lw() == 0);
        placeLbl.setForeground(place.isEmpty() ? Theme.MUTED : tone);
        placeLbl.setIcon(hasEvent ? Icons.of(iconName, 15, tone) : Game.blank(15));

        int sg = rec.ls() - rec.lt();
        int g = rec.w();
        int pct = g > 0 ? Math.round((rec.cm() * 3f + rec.uF()) * 100f / (g * 3f)) : 0;
        String compName = rec.tZ() == null || rec.tZ().trim().isEmpty() ? "-" : rec.tZ();
        JPanel row = Ui.pad(Ui.row(6,
            Ui.grow(Ui.size(Ui.text(compName), Theme.BODY, true)),
            Ui.width(placeLbl, 180),
            numCell(g, 38, Theme.TEXT, false),
            numCell(rec.cm(), 38, rec.cm() > 0 ? Theme.ACCENT : Theme.MUTED, false),
            numCell(rec.uF(), 38, rec.uF() > 0 ? Theme.WARNING : Theme.MUTED, false),
            numCell(rec.co(), 38, rec.co() > 0 ? Theme.DANGER : Theme.MUTED, false),
            numCell(rec.ls(), 42, Theme.TEXT, false),
            numCell(rec.lt(), 42, Theme.MUTED, false),
            strCell(signed(sg), 46, sg > 0 ? Theme.ACCENT : sg < 0 ? Theme.DANGER : Theme.MUTED, false),
            strCell(g > 0 ? pct + "%" : "-", 52, g == 0 ? Theme.MUTED : pct >= 60 ? Theme.ACCENT : pct >= 45 ? Theme.TEXT : Theme.DANGER, false)), 9, 18, 9, 18);
        row.setOpaque(true); row.setBackground(striped ? Theme.STRIPE : Theme.SURFACE);
        return row;
    }

    /** Horizontal bars for competitions so long tournament names never clip or collide. */
    private static JComponent competitionBarsChart(List<components.af> comps) {
        List<String> names = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        for (components.af rec : comps) {
            if (names.size() >= 6) break;
            String nm = rec.tZ() == null ? "-" : rec.tZ();
            int cut = nm.indexOf('(');
            if (cut > 0) nm = nm.substring(0, cut).trim();
            names.add(nm);
            int g = rec.w();
            values.add(g > 0 ? Math.round((rec.cm() * 3f + rec.uF()) * 100f / (g * 3f)) : 0);
        }
        return new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                int count = values.size();
                if (count == 0) return;
                int width = getWidth(), rowH = 26, labelW = Math.min(148, width / 2), pctW = 38, gap = 8;
                int trackX = labelW + gap, trackW = Math.max(24, width - trackX - pctW - gap);
                Graphics2D g2 = Icons.smooth(g);
                Font lblFont = Theme.font(Theme.CAPTION, false), pctFont = Theme.font(Theme.CAPTION, true);
                for (int idx = 0; idx < count; idx++) {
                    int y = idx * rowH;
                    int pct = Math.max(0, Math.min(100, values.get(idx)));
                    g.setFont(lblFont); g.setColor(Theme.MUTED);
                    FontMetrics fmL = g.getFontMetrics();
                    String lbl = Ui.shorten(fmL, names.get(idx), labelW);
                    Ui.write(this, g, lbl, 0, y + (rowH - fmL.getHeight()) / 2 + fmL.getAscent());

                    int barH = 8, barY = y + (rowH - barH) / 2;
                    g2.setColor(Theme.FIELD);
                    g2.fill(new RoundRectangle2D.Double(trackX, barY, trackW, barH, barH, barH));
                    double fillW = pct > 0 ? Math.max(barH, trackW * pct / 100d) : 0;
                    if (fillW > 0) {
                        g2.setColor(pct >= 60 ? Theme.ACCENT : pct >= 40 ? Theme.INFO : Theme.DANGER);
                        g2.fill(new RoundRectangle2D.Double(trackX, barY, fillW, barH, barH, barH));
                    }

                    g.setFont(pctFont); g.setColor(Theme.TEXT);
                    FontMetrics fmP = g.getFontMetrics();
                    String pTxt = pct + "%";
                    Ui.write(this, g, pTxt, width - fmP.stringWidth(pTxt), y + (rowH - fmP.getHeight()) / 2 + fmP.getAscent());
                }
                g2.dispose();
            }
        };
    }

    /** Vertical bars for multi-season evolution, where short year labels always fit cleanly. */
    private static JComponent seasonBarsChart(List<SeasonGroup> groups) {
        List<String> labels = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        int start = Math.min(groups.size(), 8) - 1;
        for (int idx = start; idx >= 0; idx--) {
            labels.add(groups.get(idx).year());
            values.add(groups.get(idx).pct());
        }
        return new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                int count = values.size();
                if (count == 0) return;
                int width = getWidth(), height = getHeight(), top = 18, bottom = 22, usable = Math.max(24, height - top - bottom);
                Graphics2D g2 = Icons.smooth(g);
                g2.setColor(Theme.LINE);
                g2.drawLine(0, top + usable, width, top + usable);
                g2.drawLine(0, top + usable / 2, width, top + usable / 2);
                double slot = width / (double) count;
                int barW = Math.min(34, Math.max(14, (int) Math.round(slot * .54)));
                Font valFont = Theme.font(Theme.CAPTION, true), lblFont = Theme.font(Theme.CAPTION, false);
                for (int idx = 0; idx < count; idx++) {
                    int pct = Math.max(0, Math.min(100, values.get(idx)));
                    int bh = Math.max(pct > 0 ? 4 : 2, (int) Math.round(usable * pct / 100d));
                    int bx = (int) Math.round(idx * slot + (slot - barW) / 2d), by = top + usable - bh;
                    g2.setColor(pct >= 60 ? Theme.ACCENT : pct >= 40 ? Theme.INFO : Theme.DANGER);
                    g2.fill(new RoundRectangle2D.Double(bx, by, barW, bh, 6, 6));
                    g.setFont(valFont); g.setColor(Theme.TEXT);
                    String vTxt = pct + "%"; FontMetrics fmV = g.getFontMetrics();
                    int vx = Math.max(0, Math.min(width - fmV.stringWidth(vTxt), bx + (barW - fmV.stringWidth(vTxt)) / 2));
                    Ui.write(this, g, vTxt, vx, by - 5);
                    g.setFont(lblFont); g.setColor(Theme.MUTED);
                    FontMetrics fmL = g.getFontMetrics();
                    String lTxt = labels.get(idx);
                    if (fmL.stringWidth(lTxt) > slot - 4 && lTxt.length() == 4) lTxt = "'" + lTxt.substring(2);
                    lTxt = Ui.shorten(fmL, lTxt, (int) Math.floor(slot - 4));
                    int lx = Math.max(0, Math.min(width - fmL.stringWidth(lTxt), (int) Math.round(idx * slot + (slot - fmL.stringWidth(lTxt)) / 2d)));
                    Ui.write(this, g, lTxt, lx, top + usable + 16);
                }
                g2.dispose();
            }
        };
    }

    private static JPanel metricPct(String title, int val, int total, Color tone) {
        int share = total > 0 ? Math.round(val * 100f / total) : 0;
        JLabel num = Ui.color(Ui.size(Ui.strong(String.valueOf(val)), Theme.HEADING, true), tone);
        JLabel sub = Ui.size(Ui.muted(title + " (" + share + "%)"), Theme.CAPTION, false);
        return Ui.col(1, num, sub);
    }

    private static JLabel numHead(String s, int w) { return Ui.width(Ui.center(Ui.size(Ui.muted(s), Theme.CAPTION, true)), w); }
    private static JLabel numCell(int v, int w, Color col, boolean bold) { return strCell(String.valueOf(v), w, col, bold); }
    private static JLabel strCell(String s, int w, Color col, boolean bold) { return Ui.width(Ui.center(Ui.color(Ui.size(Ui.text(s), Theme.BODY, bold), col)), w); }
    private static String signed(int n) { return n > 0 ? "+" + n : String.valueOf(n); }

    // ------------------------------------------------------------------ a.bb: Cores do time

    private static void colors(JComponent screen, View view) {
        best.ah club = Ui.field(screen, "zu");
        JLabel nativeBg = Ui.field(screen, "zv"), nativeFg = Ui.field(screen, "zw");
        JButton save = Ui.field(screen, "zn"), cancel = Ui.field(screen, "ud");

        Color initBg = club != null ? club.kB() : nativeBg.getBackground();
        Color initFg = club != null ? club.kC() : nativeFg.getBackground();
        // Restore true club colors onto native labels so saving unchanged colors never loses them.
        nativeBg.setBackground(initBg);
        nativeFg.setBackground(initFg);
        Color[] chosen = { initBg, initFg };
        String clubName = club != null ? club.getNome() : "Clube";
        String tag = clubTag(clubName);
        Icon crest = Game.crest(club, 44);

        JComponent preview = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                int w = getWidth(), h = getHeight();
                Graphics2D g2 = Icons.smooth(g);
                Color bg = chosen[0], fg = chosen[1];
                Shape round = new RoundRectangle2D.Double(0, 0, w, h, 12, 12);
                g2.setColor(Theme.FIELD);
                g2.fill(round);

                // Thin club stripe along the left edge (never floods the dark modal with white).
                Shape oldClip = g2.getClip();
                g2.clip(round);
                g2.setColor(bg);
                g2.fillRect(0, 0, 6, h);
                g2.setClip(oldClip);
                g2.setColor(Theme.LINE);
                g2.draw(new RoundRectangle2D.Double(.5, .5, w - 1, h - 1, 12, 12));

                // Top row: crest + club name on dark surface + jersey silhouette in club colors.
                crest.paintIcon(this, g2, 18, 15);
                int shirtX = w - 74, shirtY = 13;
                g.setFont(Theme.font(Theme.SECTION, true)); g.setColor(Theme.TEXT);
                FontMetrics fmTitle = g.getFontMetrics();
                String shownName = Ui.shorten(fmTitle, clubName, Math.max(40, shirtX - 88));
                Ui.write(this, g, shownName, 74, 34);
                g.setFont(Theme.font(Theme.CAPTION, false)); g.setColor(Theme.MUTED);
                Ui.write(this, g, "Prévia na camisa, tabela e placar", 74, 53);

                paintShirt(g2, g, this, shirtX, shirtY, bg, fg);

                // Divider between identity row and live UI badges.
                int divY = 74;
                g2.setColor(Theme.LINE);
                g2.drawLine(18, divY, w - 18, divY);

                // Bottom row: table jersey badge + scoreboard club badge.
                int rowY = divY + 13;
                int bW = 34, bH = 24, bX = 18;
                g2.setColor(bg); g2.fill(new RoundRectangle2D.Double(bX, rowY, bW, bH, 7, 7));
                g2.setColor(Theme.EDGE); g2.draw(new RoundRectangle2D.Double(bX + .5, rowY + .5, bW - 1, bH - 1, 7, 7));
                g.setFont(Theme.font(Theme.BODY, true)); g.setColor(fg);
                FontMetrics fmB = g.getFontMetrics();
                Ui.write(this, g, "9", bX + (bW - fmB.stringWidth("9")) / 2, rowY + (bH - fmB.getHeight()) / 2 + fmB.getAscent());
                g.setFont(Theme.font(Theme.CAPTION, false)); g.setColor(Theme.MUTED);
                FontMetrics fmCap = g.getFontMetrics();
                Ui.write(this, g, "Nº na tabela", bX + bW + 10, rowY + (bH - fmCap.getHeight()) / 2 + fmCap.getAscent());

                // Scoreboard pill sample on the right side of bottom row.
                g.setFont(Theme.font(Theme.BODY, true));
                FontMetrics fmTag = g.getFontMetrics();
                int pillW = Math.max(50, fmTag.stringWidth(tag) + 20);
                String scoreSample = "2 × 1";
                int scoreW = fmTag.stringWidth(scoreSample);
                int pillX = w - 18 - scoreW - 12 - pillW;
                g2.setColor(bg); g2.fill(new RoundRectangle2D.Double(pillX, rowY, pillW, bH, 7, 7));
                g2.setColor(Theme.EDGE); g2.draw(new RoundRectangle2D.Double(pillX + .5, rowY + .5, pillW - 1, bH - 1, 7, 7));
                g.setColor(fg);
                Ui.write(this, g, tag, pillX + (pillW - fmTag.stringWidth(tag)) / 2, rowY + (bH - fmTag.getHeight()) / 2 + fmTag.getAscent());
                g.setColor(Theme.TEXT);
                Ui.write(this, g, scoreSample, pillX + pillW + 12, rowY + (bH - fmTag.getHeight()) / 2 + fmTag.getAscent());
                g2.dispose();
            }
        };

        JLabel contrastLbl = Ui.chip("Bom contraste", Theme.ACCENT);
        JLabel bgHex = Ui.size(Ui.muted(hex(chosen[0])), Theme.CAPTION, false);
        JLabel fgHex = Ui.size(Ui.muted(hex(chosen[1])), Theme.CAPTION, false);
        JButton swapBtn = Ui.quiet(new JButton(), "Inverter", "arrow-left-right");
        JButton resetBtn = Ui.quiet(new JButton(), "Restaurar", "rotate-ccw");

        JButton[] swatchBtns = new JButton[2];
        Runnable sync = () -> {
            nativeBg.setBackground(chosen[0]);
            nativeFg.setBackground(chosen[1]);
            bgHex.setText(hex(chosen[0]));
            fgHex.setText(hex(chosen[1]));
            double ratio = Theme.contrast(chosen[0], chosen[1]);
            if (ratio >= 4.5) {
                contrastLbl.setText("Bom contraste");
                contrastLbl.setForeground(Theme.ACCENT);
                contrastLbl.setToolTipText("Texto bem legível sobre a cor de fundo.");
            } else if (ratio >= 3.0) {
                contrastLbl.setText("Contraste razoável");
                contrastLbl.setForeground(Theme.WARNING);
                contrastLbl.setToolTipText("Para melhor leitura, aumente a diferença entre fundo e texto.");
            } else {
                contrastLbl.setText("Baixo contraste");
                contrastLbl.setForeground(Theme.DANGER);
                contrastLbl.setToolTipText("Cores muito próximas: nas tabelas o jogo ajustará o texto para manter a leitura.");
            }
            boolean dirty = chosen[0].getRGB() != initBg.getRGB() || chosen[1].getRGB() != initFg.getRGB();
            resetBtn.setEnabled(dirty);
            resetBtn.setToolTipText(dirty ? "Voltar às cores atuais do clube" : "As cores atuais já estão selecionadas");
            preview.repaint();
            for (JButton box : swatchBtns) if (box != null) box.repaint();
        };

        swatchBtns[0] = colorTile("Cor de fundo", bgHex, chosen, 0, () -> {
            Color picked = Shell.showColorDialog(screen, "Cor de fundo", chosen[0]);
            if (picked != null) { chosen[0] = picked; sync.run(); }
        });
        swatchBtns[1] = colorTile("Cor do texto", fgHex, chosen, 1, () -> {
            Color picked = Shell.showColorDialog(screen, "Cor do texto", chosen[1]);
            if (picked != null) { chosen[1] = picked; sync.run(); }
        });
        swapBtn.addActionListener(ev -> { Color tmp = chosen[0]; chosen[0] = chosen[1]; chosen[1] = tmp; sync.run(); });
        resetBtn.addActionListener(ev -> { chosen[0] = initBg; chosen[1] = initFg; sync.run(); });
        sync.run();

        Ui.quiet(cancel, "Cancelar", null);
        Ui.primary(save, "Salvar cores", "check");
        JPanel body = Ui.col(14,
            Ui.height(preview, 124),
            Ui.row(8, contrastLbl, Ui.fill(), swapBtn, resetBtn),
            Ui.line(),
            Ui.grid(2, 12, 0, swatchBtns[0], swatchBtns[1]));
        view.card("Cores do time", MODAL_W).subtitle("Escolha a cor principal e a cor do texto do clube.").close(cancel).enter(save).footer(cancel, save).body(body);
    }

    private static void paintShirt(Graphics2D g2, Graphics g, JComponent owner, int x, int y, Color bg, Color fg) {
        Path2D shirt = new Path2D.Double();
        shirt.moveTo(x + 18, y + 3);
        shirt.lineTo(x + 28, y + 9);
        shirt.lineTo(x + 38, y + 3);
        shirt.lineTo(x + 48, y + 6);
        shirt.lineTo(x + 56, y + 18);
        shirt.lineTo(x + 48, y + 25);
        shirt.lineTo(x + 43, y + 20);
        shirt.lineTo(x + 43, y + 46);
        shirt.lineTo(x + 13, y + 46);
        shirt.lineTo(x + 13, y + 20);
        shirt.lineTo(x + 8, y + 25);
        shirt.lineTo(x + 0, y + 18);
        shirt.lineTo(x + 8, y + 6);
        shirt.closePath();
        g2.setColor(bg);
        g2.fill(shirt);
        g2.setColor(Theme.EDGE);
        g2.draw(shirt);
        g2.setColor(fg);
        Path2D collar = new Path2D.Double();
        collar.moveTo(x + 19, y + 4);
        collar.lineTo(x + 28, y + 11);
        collar.lineTo(x + 37, y + 4);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(collar);
        g2.setStroke(new BasicStroke(1f));
        g.setFont(Theme.font(Theme.HEADING, true)); g.setColor(fg);
        FontMetrics fm = g.getFontMetrics();
        Ui.write(owner, g, "10", x + 28 - fm.stringWidth("10") / 2, y + 24 + fm.getAscent() / 2);
    }

    private static String clubTag(String name) {
        if (name == null || name.trim().isEmpty()) return "CLU";
        String clean = name.trim();
        String[] parts = clean.split("\\s+");
        if (parts.length >= 3) return ("" + parts[0].charAt(0) + parts[1].charAt(0) + parts[2].charAt(0)).toUpperCase(Locale.ROOT);
        if (parts.length == 2 && parts[0].length() >= 2) return (parts[0].substring(0, 2) + parts[1].charAt(0)).toUpperCase(Locale.ROOT);
        return clean.substring(0, Math.min(3, clean.length())).toUpperCase(Locale.ROOT);
    }

    private static JButton colorTile(String title, JLabel hexLbl, Color[] holder, int idx, Runnable onPick) {
        JComponent swatch = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                g2.setColor(holder[idx]); g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
                g2.setColor(Theme.EDGE); g2.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 8, 8));
                g2.dispose();
            }
        };
        JButton tile = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                boolean over = getModel().isRollover();
                g2.setColor(over ? Theme.RAISED_HOVER : Theme.RAISED);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(isFocusOwner() ? Theme.ACCENT : over ? Theme.EDGE : Theme.LINE);
                g2.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
            }
        };
        tile.setLayout(new Flex(false, 12));
        tile.setOpaque(false); tile.setContentAreaFilled(false); tile.setBorderPainted(false); tile.setFocusPainted(false);
        tile.setRolloverEnabled(true); tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Ui.pad(tile, 10, 12, 10, 12);
        tile.add(Ui.width(Ui.height(swatch, 36), 36));
        tile.add(Ui.grow(Ui.col(2, Ui.strong(title), hexLbl)));
        tile.add(new JLabel(Icons.of("palette", 16, Theme.MUTED)));
        tile.addActionListener(ev -> onPick.run());
        return tile;
    }

    private static String hex(Color col) { return String.format("#%06X", col.getRGB() & 0xffffff); }

    // ------------------------------------------------------------------ a.fy: Novo contrato

    private static void contract(JComponent screen, View view) {
        best.F player = Ui.field(screen, "CY");
        JSpinner salary = Ui.input(Ui.<JSpinner>field(screen, "IE"));
        JComboBox<?> duration = Ui.field(screen, "Bf");
        JButton cancel = Ui.quiet(Ui.<JButton>field(screen, "uC"), "Cancelar", null);
        JButton offer = Ui.primary(Ui.<JButton>field(screen, "ID"), "Oferecer contrato", "file-pen-line");

        int curSal = player.fj();
        int limit = (int) Math.round((double) player.fk() * 0.25);
        int daysLeft = player.fR();
        JLabel curDate = Ui.color(Ui.strong(player.fQ()), daysLeft <= 0 ? Theme.DANGER : daysLeft < 31 ? Theme.WARNING : Theme.TEXT);
        curDate.setToolTipText(daysLeft <= 0 ? "Contrato vencido" : daysLeft == 1 ? "Vence amanhã" : "Restam " + daysLeft + " dias de contrato");
        JPanel stats = Ui.grid(3, 12, 0,
            Ui.stat("Contrato até", curDate),
            Ui.stat("Salário atual", Ui.strong(Game.money(curSal))),
            Ui.stat("Valor de mercado", Ui.strong(Game.money(player.fk()))));

        JLabel liveMoney = Ui.size(Ui.strong(Game.money(curSal)), Theme.BODY, true);
        JLabel validation = Ui.size(Ui.muted(""), Theme.CAPTION, false);
        JTextField editorField = salary.getEditor() instanceof JSpinner.DefaultEditor ? ((JSpinner.DefaultEditor) salary.getEditor()).getTextField() : null;

        Runnable updateSalaryInfo = () -> {
            long val;
            try {
                String txt = editorField == null ? String.valueOf(salary.getValue()) : editorField.getText().replaceAll("[^0-9-]", "");
                val = txt.isEmpty() ? -1 : Long.parseLong(txt);
            } catch (NumberFormatException ex) { val = -1; }
            if (val <= 0) {
                liveMoney.setText("Valor inválido"); liveMoney.setForeground(Theme.DANGER);
                validation.setText("Informe um salário maior que zero."); validation.setForeground(Theme.DANGER);
                offer.setEnabled(false); offer.setToolTipText("Informe um salário válido");
            } else if (val >= limit) {
                liveMoney.setText(Game.money(val)); liveMoney.setForeground(Theme.DANGER);
                validation.setText("Acima do limite permitido para este jogador (" + Game.money(limit) + ")."); validation.setForeground(Theme.DANGER);
                offer.setEnabled(false); offer.setToolTipText("Salário acima do limite do jogador");
            } else {
                int diffPct = curSal > 0 ? Math.round((val - curSal) * 100f / curSal) : 0;
                String diffStr = diffPct == 0 ? "mesmo salário" : (diffPct > 0 ? "+" : "") + diffPct + "%";
                liveMoney.setText(Game.money(val)); liveMoney.setForeground(Theme.ACCENT);
                validation.setText("Variação: " + diffStr + " · Limite máximo: " + Game.money(limit)); validation.setForeground(Theme.MUTED);
                offer.setEnabled(true); offer.setToolTipText(null);
            }
        };
        salary.addChangeListener(ev -> updateSalaryInfo.run());
        if (editorField != null) Ui.typed(editorField, updateSalaryInfo);
        // Commit typed edits before the native offer listener (Swing invokes newest listeners first).
        offer.addActionListener(ev -> { try { salary.commitEdit(); } catch (Exception ignored) {} });

        JPanel quickSteps = Ui.row(8,
            Ui.preset("Atual", () -> salary.setValue(Math.max(1, curSal))),
            Ui.preset("+5%", () -> salary.setValue(clampedSalary(curSal, 1.05, limit))),
            Ui.preset("+10%", () -> salary.setValue(clampedSalary(curSal, 1.10, limit))),
            Ui.preset("+15%", () -> salary.setValue(clampedSalary(curSal, 1.15, limit))),
            Ui.fill());

        String[] durNames = new String[duration.getItemCount()];
        for (int idx = 0; idx < durNames.length; idx++) durNames[idx] = String.valueOf(duration.getItemAt(idx));
        Ui.Tabs durTabs = Ui.choices(Math.max(0, duration.getSelectedIndex()), idx -> duration.setSelectedIndex(idx), durNames);
        duration.addActionListener(ev -> durTabs.select(duration.getSelectedIndex()));

        String note = "O novo prazo é somado ao contrato atual. Se o valor for recusado, o jogador fará uma contraproposta."
            + (Boolean.TRUE.equals(player.ft()) ? " Ao renovar, o jogador também sai da lista de venda." : "");
        updateSalaryInfo.run();

        JPanel body = Ui.col(14,
            Game.player(player),
            Ui.line(),
            stats,
            Ui.line(),
            Ui.col(7, Ui.labeled("Novo salário", liveMoney, salary), validation, quickSteps),
            Ui.labeled("Duração", durTabs),
            Ui.paragraph(note).hint(490));
        view.card("Novo contrato", MODAL_W).close(cancel).enter(offer).focus(salary).footer(cancel, offer).body(body);
    }

    private static int clampedSalary(int base, double factor, int limit) {
        int raw = (int) Math.round(base * factor / 1000d) * 1000;
        if (raw <= base) raw = base + 1000;
        int cap = limit > 1000 ? limit - 1000 : Math.max(1, limit - 1);
        return Math.max(1, Math.min(raw, cap));
    }

    // ------------------------------------------------------------------ a.ji: Aposentar jogador

    private static void retire(JComponent screen, View view) {
        best.ah club = Ui.field(screen, "zu");
        best.F player = Ui.field(screen, "uz");
        JTextField nameField = Ui.placeholder(Ui.input(Ui.<JTextField>field(screen, "Nr")), "Gerar automaticamente");
        JComboBox<?> posCombo = Ui.input(Ui.<JComboBox<?>>field(screen, "Nq"));
        JButton cancel = Ui.quiet(Ui.<JButton>field(screen, "BZ"), "Cancelar", null);
        JButton confirm = Ui.danger(Ui.<JButton>field(screen, "Np"), "Aposentar jogador", "hand");

        // Display full position names without altering native combo items or indices.
        posCombo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object val, int idx, boolean sel, boolean foc) {
                super.getListCellRendererComponent(list, val, idx, sel, foc);
                String raw = val == null ? "" : String.valueOf(val);
                int mapped = idx >= 0 ? idx : posCombo.getSelectedIndex();
                setText(mapped >= 0 && mapped < POSITIONS.length ? POSITIONS[mapped] : raw);
                return this;
            }
        });

        int[] career = player.gw();
        String careerSummary = career[0] + (career[0] == 1 ? " jogo" : " jogos") + " · " + career[1] + (career[1] == 1 ? " gol" : " gols");
        JPanel stats = Ui.grid(3, 12, 0,
            Ui.stat("Salário atual", Ui.strong(Game.money(player.fj()))),
            Ui.stat("Valor de mercado", Ui.strong(Game.money(player.fk()))),
            Ui.stat("Na carreira", Ui.strong(careerSummary)));

        int youthCount = club == null ? 0 : club.kx();
        boolean academyFull = youthCount >= 20;
        Ui.Paragraph academyText = Ui.color(Ui.paragraph(academyFull
            ? "Academia de Juniores cheia (20/20). O novo jogador será promovido diretamente ao time principal."
            : "Academia de Juniores: " + youthCount + " de 20 vagas ocupadas. Se não houver vaga nos Juniores, ele será promovido ao time principal.").hint(460),
            academyFull ? Theme.WARNING : Theme.MUTED);
        academyText.setFont(Theme.font(Theme.BODY, academyFull));
        JPanel academyRow = Ui.row(10,
            Ui.align(Ui.pad(new JLabel(Icons.of(academyFull ? "triangle-alert" : "sprout", 17, academyFull ? Theme.WARNING : Theme.ACCENT)), 2, 0, 0, 0), "start"),
            Ui.grow(academyText));

        JLabel nameHint = Ui.size(Ui.muted("Deixe em branco para gerar um nome automático."), Theme.CAPTION, false);
        Runnable checkName = () -> {
            int len = nameField.getText().length();
            if (len == 1 || len >= 35) {
                nameHint.setText("Use entre 2 e 34 caracteres; fora disso o jogo gera um nome automático.");
                nameHint.setForeground(Theme.WARNING);
            } else {
                nameHint.setText("Deixe em branco para gerar um nome automático.");
                nameHint.setForeground(Theme.MUTED);
            }
        };
        Ui.typed(nameField, checkName);

        JPanel body = Ui.col(14,
            Game.player(player),
            Ui.line(),
            stats,
            Ui.line(),
            Ui.color(Ui.paragraph("Ao confirmar, o jogador encerra a carreira definitivamente e você recebe um novo jogador na Academia de Juniores. Escolha abaixo a posição e o nome da promessa.").hint(490), Theme.TEXT),
            academyRow,
            Ui.line(),
            Ui.strong("Novo jogador da base"),
            Ui.row(12, Ui.grow(Ui.labeled("Nome do novo jogador", nameField)), Ui.width(Ui.labeled("Posição", posCombo), 160)),
            nameHint);
        view.card("Aposentar jogador", MODAL_W).close(cancel).enter(confirm).focus(nameField).footer(cancel, confirm).body(body);
    }

    // ------------------------------------------------------------------ a.jc: Vender jogador

    private static void sell(JComponent screen, View view) {
        best.F player = Ui.field(screen, "CY");
        int feePct = Ui.<Integer>field(screen, "Nl");
        JRadioButton auction = Ui.option(Ui.<JRadioButton>field(screen, "Km"), "Leilão");
        JRadioButton fixed = Ui.option(Ui.<JRadioButton>field(screen, "Kn"), "Preço fixo");
        JTextField priceField = Ui.placeholder(Ui.input(Ui.<JTextField>field(screen, "uE")), "Valor em milhares");
        JButton cancel = Ui.quiet(Ui.<JButton>field(screen, "uC"), "Cancelar", null);
        JButton confirm = Ui.primary(Ui.<JButton>field(screen, "vb"), "Iniciar leilão", "tag");
        JLabel nativePriceLabel = Ui.field(screen, "uI");
        JLabel nativeValidation = Ui.field(screen, "uH");
        boolean onSale = Boolean.TRUE.equals(player.ft());

        JPanel header = Game.player(player);
        if (onSale) header.add(Ui.pad(Ui.row(0, Ui.chip("À venda por " + Game.money(player.fl()), Theme.WARNING), Ui.fill()), 4, 0, 0, 0));

        JPanel context = Ui.grid(3, 12, 0,
            Ui.stat("Valor de mercado", Ui.strong(Game.money(player.fk()))),
            Ui.stat("Salário atual", Ui.strong(Game.money(player.fj()))),
            Ui.stat("Multa de rescisão", Ui.color(Ui.strong(feePct == 0 ? "Isento" : feePct + "% da venda"), feePct == 0 ? Theme.ACCENT : Theme.WARNING)));

        JPanel auctionCard = radioCard(auction, "Disputa imediata entre clubes interessados.");
        JPanel fixedCard = radioCard(fixed, "Aguarda proposta no elenco pelo valor fixado.");
        JPanel modeBlock = Ui.grid(2, 10, 0, auctionCard, fixedCard);

        JLabel fieldTitle = Ui.muted("Preço inicial (em milhares)");
        JLabel liveFormatted = Ui.size(Ui.strong(""), Theme.BODY, true);
        JLabel fieldFeedback = Ui.size(Ui.muted(""), Theme.CAPTION, false);
        JLabel feeValue = Ui.color(Ui.strong("-"), feePct == 0 ? Theme.ACCENT : Theme.WARNING);
        JLabel netValue = Ui.color(Ui.strong("-"), Theme.ACCENT);

        Runnable syncPrice = () -> {
            String raw = nativeValidation.getText();
            boolean invalid = raw == null || raw.toLowerCase(Locale.ROOT).contains("inv");
            if (invalid) {
                liveFormatted.setText("Valor inválido"); liveFormatted.setForeground(Theme.DANGER);
                fieldFeedback.setText("Digite um número inteiro em milhares (ex.: 1500 para 1 milhão 500 mil).");
                fieldFeedback.setForeground(Theme.DANGER);
                feeValue.setText("-"); netValue.setText("-");
                confirm.setEnabled(false); confirm.setToolTipText("Informe um valor válido");
            } else {
                long total = 0;
                try { total = Long.parseLong(priceField.getText().trim() + "000"); } catch (NumberFormatException ignored) {}
                long fee = Math.round(total * (double) feePct / 100d);
                long net = Math.max(0, total - fee);
                liveFormatted.setText(raw); liveFormatted.setForeground(Theme.TEXT);
                fieldFeedback.setText(auction.isSelected() ? "Valor pedido em milhares: o leilão começa a partir deste preço."
                    : "O jogador ficará listado esperando proposta neste valor.");
                fieldFeedback.setForeground(Theme.MUTED);
                feeValue.setText(feePct == 0 ? "Isento" : "-" + Game.money(fee));
                netValue.setText(Game.money(net));
                confirm.setEnabled(true); confirm.setToolTipText(null);
            }
        };

        Runnable syncMode = () -> {
            String txt = nativePriceLabel.getText();
            fieldTitle.setText(txt != null && txt.toLowerCase(Locale.ROOT).contains("fix") ? "Preço fixado (em milhares)" : "Preço inicial (em milhares)");
            auctionCard.repaint(); fixedCard.repaint();
            syncPrice.run();
        };
        auction.addActionListener(ev -> syncMode.run());
        fixed.addActionListener(ev -> syncMode.run());
        nativeValidation.addPropertyChangeListener("text", ev -> syncPrice.run());
        Ui.typed(priceField, () -> SwingUtilities.invokeLater(syncPrice));
        syncMode.run();

        int baseK = Math.max(1, Math.round(player.fk() / 1000f));
        JPanel presets = Ui.row(8,
            Ui.preset("-10%", () -> priceField.setText(String.valueOf(Math.max(1, Math.round(baseK * 0.9f))))),
            Ui.preset("Mercado", () -> priceField.setText(String.valueOf(baseK))),
            Ui.preset("+10%", () -> priceField.setText(String.valueOf(Math.max(1, Math.round(baseK * 1.1f))))),
            Ui.preset("+25%", () -> priceField.setText(String.valueOf(Math.max(1, Math.round(baseK * 1.25f))))),
            Ui.fill());

        JPanel breakdown = Ui.col(6,
            Ui.pair(feePct == 0 ? "Multa de rescisão" : "Multa estimada (" + feePct + "%)", feeValue),
            Ui.pair("Receita líquida estimada", netValue),
            Ui.size(Ui.muted(feePct > 0
                ? "Jogadores com contrato ativo pagam multa de rescisão sobre a venda."
                : "Sem contrato ativo: este jogador é isento de multa de rescisão."), Theme.CAPTION, false));

        JButton unlist = null;
        if (onSale) {
            unlist = Ui.quiet(new JButton(), "Tirar da venda", "undo-2");
            unlist.addActionListener(ev -> {
                if (best.S.iF() != null && Ui.field(best.S.iF(), "uz") == player) best.S.iF().qR();
                else { player.c(false); player.fm(); }
                Ui.click(cancel);
            });
        }

        JPanel body = Ui.col(12,
            header,
            Ui.line(),
            context,
            Ui.line(),
            Ui.labeled("Forma de venda", modeBlock),
            Ui.col(7, Ui.row(8, fieldTitle, Ui.fill(), liveFormatted), priceField, fieldFeedback, presets),
            Ui.line(),
            breakdown);
        view.card("Vender jogador", MODAL_W).close(cancel).enter(confirm).focus(priceField).footer(unlist, cancel, confirm).body(body);
    }

    private static JPanel radioCard(JRadioButton radio, String desc) {
        radio.setFont(Theme.font(Theme.CONTROL, true));
        boolean[] hover = { false };
        JPanel box = new JPanel(new Flex(true, 3)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                boolean active = radio.isSelected();
                g2.setColor(active ? Theme.SELECTED : hover[0] ? Theme.RAISED_HOVER : Theme.FIELD);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(active ? Theme.ACCENT : hover[0] ? Theme.EDGE : Theme.LINE);
                g2.draw(new RoundRectangle2D.Double(.5, .5, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
            }
        };
        box.setOpaque(false); box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Ui.pad(box, 8, 12, 10, 12);
        Ui.Paragraph note = Ui.paragraph(desc).hint(190);
        note.setFont(Theme.font(Theme.CAPTION, false));
        box.add(radio);
        box.add(Ui.pad(note, 0, 24, 0, 0));
        box.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent ev) { hover[0] = true; box.repaint(); }
            @Override public void mouseExited(MouseEvent ev) { hover[0] = false; box.repaint(); }
            @Override public void mouseClicked(MouseEvent ev) { if (!radio.isSelected()) radio.doClick(); }
        });
        return box;
    }

    // ------------------------------------------------------------------ a.dk: Estatísticas do jogador

    private static void stats(JComponent screen, View view) {
        best.F player = Ui.field(screen, "CY");
        JButton close = Ui.field(screen, "vb");
        JTable careerTable = Ui.field(screen, "Fl"), seasonTable = Ui.field(screen, "vN");
        JScrollPane careerScroll = Ui.field(screen, "wi"), seasonScroll = Ui.field(screen, "zf");
        List<?> matches = Ui.field(screen, "Fk");

        best.ah club = player == null ? null : player.fg();
        int[] careerTotals = player == null ? new int[6] : player.gw();
        int sGames = player == null ? 0 : player.gu(), sGoals = player == null ? 0 : player.gt(), sAssists = player == null ? 0 : player.gs();
        String sRating = player == null ? "--" : player.gn(), cRating = player == null ? "--" : player.gx();

        int wins = 0, draws = 0, losses = 0;
        List<Double> recentRatings = new ArrayList<>();
        if (matches != null) {
            for (Object obj : matches) {
                if (!(obj instanceof components.x)) continue;
                components.x item = (components.x) obj;
                if (item.C() >= 2.0 && recentRatings.size() < 10) recentRatings.add(item.C());
                best.I game = item.tR();
                if (club != null && game != null && game.hc() != null && game.hd() != null) {
                    if (game.hc() == club) {
                        if (game.hu() > game.hw()) wins++; else if (game.hu() < game.hw()) losses++; else draws++;
                    } else if (game.hd() == club) {
                        if (game.hw() > game.hu()) wins++; else if (game.hw() < game.hu()) losses++; else draws++;
                    }
                }
            }
        }
        Collections.reverse(recentRatings);

        JPanel seasonCard = Ui.card(10,
            Ui.row(8, Ui.heading("Temporada atual"), Ui.fill(), club != null ? Ui.size(Ui.muted(club.getNome()), Theme.CAPTION, false) : null),
            Ui.grid(4, 8, 0,
                Ui.stat("Jogos", Ui.size(Ui.strong(String.valueOf(sGames)), Theme.SECTION, true)),
                Ui.stat("Gols", Ui.size(Ui.strong(String.valueOf(sGoals)), Theme.SECTION, true)),
                Ui.stat("Assist.", Ui.size(Ui.strong(String.valueOf(sAssists)), Theme.SECTION, true)),
                Ui.stat("Nota média", Ui.color(Ui.size(Ui.strong(sRating), Theme.SECTION, true), ratingTone(sRating)))));

        int wdlTotal = wins + draws + losses;
        int wdlPct = wdlTotal > 0 ? Math.round((wins * 3f + draws) * 100f / (wdlTotal * 3f)) : 0;
        JPanel midCard;
        if (wdlTotal > 0 || !recentRatings.isEmpty()) {
            JPanel wdlInfo = Ui.row(10,
                Ui.color(Ui.size(Ui.strong(wins + " V"), Theme.BODY, true), Theme.ACCENT),
                Ui.color(Ui.size(Ui.strong(draws + " E"), Theme.BODY, true), Theme.WARNING),
                Ui.color(Ui.size(Ui.strong(losses + " D"), Theme.BODY, true), Theme.DANGER),
                Ui.fill(),
                Ui.size(Ui.muted(wdlTotal > 0 ? wdlPct + "% aprov." : ""), Theme.CAPTION, true));
            midCard = Ui.card(8,
                Ui.row(8, Ui.heading("Desempenho recente"), Ui.fill(), !recentRatings.isEmpty() ? Ui.size(Ui.muted("Últimas " + recentRatings.size() + " notas"), Theme.CAPTION, false) : null),
                wdlTotal > 0 ? Ui.share(new int[] { wins, draws, losses }, Theme.ACCENT, Theme.WARNING, Theme.DANGER) : null,
                wdlTotal > 0 ? wdlInfo : null,
                recentRatings.isEmpty() ? null : Ui.height(ratingsSpark(recentRatings), 44));
        } else {
            int daysLeft = player == null ? 0 : player.fR();
            JLabel untilLbl = Ui.color(Ui.strong(player == null || player.fQ() == null ? "-" : player.fQ()),
                daysLeft <= 0 ? Theme.DANGER : daysLeft < 31 ? Theme.WARNING : Theme.TEXT);
            midCard = Ui.card(10,
                Ui.row(8, Ui.heading("Situação no clube"), Ui.fill(), Ui.size(Ui.muted("Sem jogos na temporada"), Theme.CAPTION, false)),
                Ui.row(8,
                    Ui.grow(Ui.stat("Valor", Ui.strong(player == null ? "-" : Game.shortMoney(player.fk())))),
                    Ui.grow(Ui.stat("Salário", Ui.strong(player == null ? "-" : Game.money(player.fj())))),
                    Ui.stat("Contrato até", untilLbl)));
        }

        JLabel yellows = Ui.size(Ui.muted(String.valueOf(careerTotals[2])), Theme.CAPTION, true);
        yellows.setIcon(Icons.cards(1, 0, 14)); yellows.setIconTextGap(4); yellows.setToolTipText("Cartões amarelos na carreira");
        JLabel reds = Ui.size(Ui.muted(String.valueOf(careerTotals[3])), Theme.CAPTION, true);
        reds.setIcon(Icons.cards(0, 1, 14)); reds.setIconTextGap(4); reds.setToolTipText("Cartões vermelhos na carreira");
        JLabel injuries = Ui.size(Ui.muted(careerTotals[4] + (careerTotals[4] == 1 ? " lesão" : " lesões")), Theme.CAPTION, false);
        injuries.setIcon(Icons.of("activity", 14, Theme.MUTED)); injuries.setIconTextGap(5); injuries.setToolTipText("Contusões na carreira");
        JPanel careerCard = Ui.card(10,
            Ui.row(12, Ui.heading("Carreira"), Ui.fill(), yellows, reds, injuries),
            Ui.grid(4, 8, 0,
                Ui.stat("Jogos", Ui.size(Ui.strong(String.valueOf(careerTotals[0])), Theme.SECTION, true)),
                Ui.stat("Gols", Ui.size(Ui.strong(String.valueOf(careerTotals[1])), Theme.SECTION, true)),
                Ui.stat("Assist.", Ui.size(Ui.strong(String.valueOf(careerTotals[5])), Theme.SECTION, true)),
                Ui.stat("Nota média", Ui.color(Ui.size(Ui.strong(cRating), Theme.SECTION, true), ratingTone(cRating)))));

        Tables.layout(careerTable)
            .fixed("Ano", "Ano", 60, "Temporada").with(careerCell(0))
            .grow("Time", "Time", 160, "Clube").with(careerCell(1))
            .fixed("J", "J", 44, "Jogos").with(careerCell(2))
            .fixed("G", "G", 44, "Gols").with(careerCell(3))
            .fixed("CA", "CA", 44, "Cartões amarelos").above(490).with(careerCell(4))
            .fixed("CV", "CV", 44, "Cartões vermelhos").above(490).with(careerCell(5))
            .fixed("Ct.", "Les.", 48, "Contusões").above(540).with(careerCell(6))
            .fixed("A", "A", 44, "Assistências").with(careerCell(7))
            .fixed("NM", "Nota", 60, "Nota média").with(careerCell(8))
            .apply();

        Tables.layout(seasonTable)
            .fixed(0, "Data", 96, "Data da partida").with(seasonCell(0, club))
            .grow(1, "Mandante", 120, "Time da casa").left().with(seasonCell(1, club))
            .fixed(2, "Placar", 60, "Placar").center().with(seasonCell(2, club))
            .grow(3, "Visitante", 120, "Time visitante").right().with(seasonCell(3, club))
            .fixed(4, "Nota", 58, "Nota na partida").center().with(seasonCell(4, club))
            .apply();

        int promoted = player == null ? 0 : player.fL();
        JLabel promoChip = promoted > 0 && c.a.SR != null ? Ui.chip("Base " + (promoted + c.a.SR.iU()), Theme.INFO) : null;
        JComponent careerBody = Ui.orEmpty(careerTable, Ui.table(careerScroll, careerTable),
            Ui.empty("history", "Sem histórico de carreira", "As temporadas disputadas pelo jogador aparecerão aqui."));
        JComponent seasonBody = Ui.orEmpty(seasonTable, Ui.table(seasonScroll, seasonTable),
            Ui.empty("calendar", "Nenhum jogo na temporada", "As partidas e notas desta temporada aparecerão aqui."));

        int matchCount = matches == null ? 0 : matches.size();
        JPanel careerSheet = Ui.grow(Ui.align(Ui.sheet(Ui.row(10, Ui.heading("Histórico na carreira"), Ui.fill(), promoChip), careerBody), "fill"), 1.08);
        JPanel seasonSheet = Ui.grow(Ui.align(Ui.sheet(Ui.row(10, Ui.heading("Jogos na temporada"), Ui.fill(), Ui.muted(matchCount == 1 ? "1 jogo" : matchCount + " jogos")), seasonBody), "fill"), 1.0);

        JPanel kpis = Ui.grid(3, 16, 0, seasonCard, midCard, careerCard);
        JPanel body = Ui.col(16, kpis, Ui.grow(Ui.row(16, careerSheet, seasonSheet)));

        view.page("Estatísticas do jogador").limit(1560);
        if (player != null) {
            JLabel titleName = Ui.title(player.getNome());
            titleName.setIcon(Game.flag(player.getPais(), 26)); titleName.setIconTextGap(10);
            JPanel titleLine = Ui.row(10, titleName);
            if (Boolean.TRUE.equals(player.gm())) titleLine.add(Ui.chip("Top mundial", Theme.WARNING));
            else if (Boolean.TRUE.equals(player.ff())) titleLine.add(Ui.chip("Estrela", Theme.ACCENT));
            String sub = Game.about(player) + (club != null ? " · " + club.getNome() : "")
                + (c.a.SR != null && c.a.SR.isHabilidadeIndividual() ? "" : " · Força " + player.fi());
            view.titled(titleLine).subtitle(sub);
        }
        view.close(close).body(body);
    }

    private static TableCellRenderer careerCell(int colIdx) {
        final class Cell extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                setIcon(null);
                setHorizontalTextPosition(SwingConstants.TRAILING);
                setForeground(Theme.TEXT);
                setFont(Theme.font(Theme.BODY, false));
                if (!(val instanceof best.k)) return this;
                best.k rec = (best.k) val;
                int baseYear = c.a.SR == null ? 0 : c.a.SR.iU();
                if (rec.cC() > 0) {
                    if (colIdx == 0) { setText(String.valueOf(rec.cC() + baseYear)); setForeground(Theme.INFO); }
                    else if (colIdx == 1) { setText("Promovido da base"); setIcon(Icons.of("sprout", 16, Theme.INFO)); setForeground(Theme.INFO); }
                    return this;
                }
                boolean total = rec.H() == -1;
                setFont(Theme.font(Theme.BODY, total || colIdx == 8));
                switch (colIdx) {
                    case 0:
                        setText(total ? "" : String.valueOf(rec.H() + baseYear));
                        setForeground(Theme.MUTED);
                        break;
                    case 1:
                        if (total) {
                            setText("Total na carreira");
                            setIcon(Game.blank(18));
                            setForeground(Theme.TEXT);
                        } else {
                            String clubName = rec.ck();
                            setText(clubName == null ? "-" : clubName);
                            setIcon(Game.crest(rec.cu(), 18));
                            setForeground(Theme.TEXT);
                        }
                        break;
                    case 2: setNum(rec.w(), total); break;
                    case 3: setNum(rec.y(), total); break;
                    case 4: setNum(rec.cv(), total); break;
                    case 5: setNum(rec.cw(), total); break;
                    case 6: setNum(rec.cx(), total); break;
                    case 7: setNum(rec.cD(), total); break;
                    case 8:
                        String rating = total ? rec.cG() : rec.cE();
                        setText(rating == null ? "--" : rating);
                        setForeground(ratingTone(rating));
                        break;
                    default: break;
                }
                return this;
            }
            private void setNum(int num, boolean total) {
                setText(String.valueOf(num));
                setForeground(total ? Theme.TEXT : num == 0 ? Theme.FAINT : Theme.TEXT);
            }
        }
        return new Cell();
    }

    private static TableCellRenderer seasonCell(int colIdx, best.ah playerClub) {
        final class Cell extends DefaultTableCellRenderer {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                setIcon(null);
                setHorizontalTextPosition(SwingConstants.TRAILING);
                setForeground(Theme.TEXT);
                setFont(Theme.font(Theme.BODY, false));
                if (!(val instanceof components.x)) return this;
                components.x item = (components.x) val;
                best.I game = item.tR();
                if (game == null || game.hc() == null || game.hd() == null) return this;
                switch (colIdx) {
                    case 0:
                        if (c.a.SR != null && c.a.SR.R() != null && game.hM() >= 0 && game.hM() < c.a.SR.R().size()) {
                            Object cal = c.a.SR.R().get(game.hM());
                            if (cal instanceof best.a) setText(((best.a) cal).f());
                        }
                        setForeground(Theme.MUTED);
                        break;
                    case 1:
                        setText(game.hc().getNome());
                        setIcon(Game.crest(game.hc(), 18));
                        setFont(Theme.font(Theme.BODY, game.hc() == playerClub));
                        break;
                    case 2:
                        setText(game.hu() + " × " + game.hw());
                        setFont(Theme.font(Theme.BODY, true));
                        break;
                    case 3:
                        setHorizontalTextPosition(SwingConstants.LEADING);
                        setText(game.hd().getNome());
                        setIcon(Game.crest(game.hd(), 18));
                        setFont(Theme.font(Theme.BODY, game.hd() == playerClub));
                        break;
                    case 4:
                        double score = item.C();
                        setFont(Theme.font(Theme.BODY, true));
                        if (score < 2.0) { setText("-"); setForeground(Theme.FAINT); }
                        else {
                            setText(score >= 10.0 ? "10" : String.format(Locale.forLanguageTag("pt-BR"), "%.1f", score));
                            setForeground(score > 7.0 ? Theme.ACCENT : score < 5.0 ? Theme.DANGER : Theme.TEXT);
                        }
                        break;
                    default: break;
                }
                return this;
            }
        }
        return new Cell();
    }

    private static Color ratingTone(String rating) {
        if (rating == null || rating.startsWith("-")) return Theme.MUTED;
        try {
            double val = Double.parseDouble(rating.replace(',', '.'));
            return val > 7.0 ? Theme.ACCENT : val < 5.0 ? Theme.DANGER : Theme.TEXT;
        } catch (NumberFormatException ex) { return Theme.TEXT; }
    }

    private static JComponent ratingsSpark(List<Double> ratings) {
        return new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                int count = ratings.size();
                if (count == 0) return;
                int width = getWidth(), height = getHeight(), barH = Math.max(12, height - 16);
                Graphics2D g2 = Icons.smooth(g);
                int gap = 4, barW = Math.min(28, Math.max(12, (width - gap * (count - 1)) / count));
                Font ft = Theme.font(Theme.CAPTION, true);
                for (int idx = 0; idx < count; idx++) {
                    double score = Math.max(0, Math.min(10, ratings.get(idx)));
                    int bh = Math.max(4, (int) Math.round(barH * (score / 10d)));
                    int bx = idx * (barW + gap), by = barH - bh;
                    g2.setColor(score > 7.0 ? Theme.ACCENT : score < 5.0 ? Theme.DANGER : Theme.INFO);
                    g2.fill(new RoundRectangle2D.Double(bx, by, barW, bh, 4, 4));
                    g.setFont(ft); g.setColor(Theme.MUTED);
                    String txt = score >= 10.0 ? "10" : String.format(Locale.forLanguageTag("pt-BR"), "%.1f", score);
                    FontMetrics fm = g.getFontMetrics();
                    if (fm.stringWidth(txt) <= barW + 2) Ui.write(this, g, txt, bx + (barW - fm.stringWidth(txt)) / 2, height - 2);
                }
                g2.dispose();
            }
        };
    }
}
