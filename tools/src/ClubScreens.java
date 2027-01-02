package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.text.DateFormat;
import java.util.*;
import java.util.function.*;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Finances, stadium, youth academy, training, messages, human coaches, preferences, about and save-as. */
final class ClubScreens {
    private static final String FILTER = "mods.youthPosition";
    private static final String[] SECTORS = { "Geral", "Arquibancada", "Cadeira", "Camarote" };
    private static final Color[] SECTOR_TONES = { Theme.ACCENT, Theme.INFO, Theme.WARNING, Theme.MUTED };
    private static final int[] EXPAND_STEPS = { 500, 1000, 250, 50 };
    private static final String[][] POSITIONS = { { "Goleiros", "G" }, { "Laterais", "L" }, { "Zagueiros", "Z" }, { "Meias", "M" }, { "Atacantes", "A" } };
    static final String[] SCORE_COLORS = { "#14191b", "#13049c", "#860f14" };
    private static final String[] SCORE_NAMES = { "Preto", "Azul", "Vermelho" };

    private ClubScreens() {}

    static void register() {
        Screens.add("a.cW", ClubScreens::finances);
        Screens.add("a.cl", ClubScreens::stadium);
        Screens.add("a.cq", ClubScreens::expandStadium);
        Screens.add("a.ds", ClubScreens::youth);
        Screens.add("a.l", ClubScreens::youthNickname);
        Screens.add("a.iQ", ClubScreens::training);
        Screens.add("a.bn", ClubScreens::messages);
        Screens.add("a.ip", ClubScreens::coaches);
        Screens.add("a.a", ClubScreens::addCoach);
        Screens.add("a.fB", ClubScreens::preferences);
        Screens.add("a.aX", ClubScreens::positionColors);
        Screens.add("a.jp", ClubScreens::about);
        Screens.add("a.fw", ClubScreens::saveAs);
    }

    // ------------------------------------------------------------------ a.cW finances

    private static void finances(JComponent s, View v) {
        best.ah club = Ui.field(s, "uk");
        JButton close = Ui.field(s, "vm"), borrow = Ui.field(s, "DY"), pay = Ui.field(s, "DX");
        JLabel cashWatch = Ui.field(s, "DZ"), loanHeading = Ui.field(s, "uh");
        int seasonYear = Game.year(c.a.SR.H());
        long limit = loanLimit(club);

        JLabel cashVal = Ui.size(Ui.heading(""), Theme.TITLE, true);
        JLabel netVal = Ui.size(Ui.heading(""), Theme.SECTION, true), wageVal = Ui.size(Ui.heading(""), Theme.SECTION, true), debtVal = Ui.size(Ui.heading(""), Theme.SECTION, true);
        JLabel debtSub = Ui.muted(""), revShareLbl = Ui.strong(""), expShareLbl = Ui.strong("");
        JLabel revTotal = Ui.strong(""), expTotal = Ui.strong("");
        JLabel loanStatus = Ui.chip("", Theme.ACCENT), loanUsedPct = Ui.strong(""), loanDebt = Ui.strong(""), loanAvail = Ui.strong(""), loanInterest = Ui.strong("");
        JLabel loanNotice = Ui.color(Ui.muted(""), Theme.WARNING);
        loanNotice.setVisible(false);

        int[] shareData = { 0, 0 };
        JComponent balanceShare = Ui.share(shareData, Theme.ACCENT, Theme.DANGER);
        int[] creditPct = { 0 };
        JComponent creditBar = Ui.bar(() -> creditPct[0], () -> creditPct[0] >= 100 ? Theme.DANGER : creditPct[0] >= 70 ? Theme.WARNING : Theme.INFO);

        String[] revNames = { "Ingressos", "Venda de jogadores", "Prêmios", "Patrocínio e sócio-torcedor", "Multas e outros" };
        String[] expNames = { "Compra de jogadores", "Estádio", "Salários", "Juros de empréstimo", "Multa de rescisão", "Diversos" };
        MoneyRow[] revRows = new MoneyRow[revNames.length];
        MoneyRow[] expRows = new MoneyRow[expNames.length];
        JPanel revList = Ui.col(8), expList = Ui.col(8);
        for (int i = 0; i < revNames.length; i++) { revRows[i] = new MoneyRow(revNames[i], Theme.ACCENT); revList.add(revRows[i].panel); }
        for (int i = 0; i < expNames.length; i++) { expRows[i] = new MoneyRow(expNames[i], Theme.DANGER); expList.add(expRows[i].panel); }

        Ui.secondary(borrow, "Pegar 500 mil", "plus");
        Ui.secondary(pay, "Pagar 500 mil", "undo-2");

        Runnable refresh = () -> {
            best.C fin = club.kL();
            long cash = club.kb();
            long rev = fin == null ? 0L : fin.ez();
            long exp = fin == null ? 0L : fin.eB();
            long net = fin == null ? 0L : fin.eC();
            long wages = club.kK();
            long debt = fin == null ? 0L : fin.eN();
            long interest = fin == null ? 0L : fin.eQ();

            cashVal.setText(Game.money(cash));
            Ui.color(cashVal, cash < 0 ? Theme.DANGER : cash > 0 ? Theme.ACCENT : Theme.TEXT);
            netVal.setText((net > 0 ? "+" : "") + Game.money(net));
            Ui.color(netVal, net > 0 ? Theme.ACCENT : net < 0 ? Theme.DANGER : Theme.TEXT);
            wageVal.setText(Game.money(wages));
            debtVal.setText(Game.money(debt));
            Ui.color(debtVal, debt > 0 ? Theme.WARNING : Theme.TEXT);
            debtSub.setText(debt > 0 ? "Juros mensais: " + Game.money(interest) : "Nenhuma dívida ativa");

            long[] revs = fin == null ? new long[5] : new long[] { fin.eE(), fin.eG(), fin.eF(), fin.eH(), fin.eR() };
            long[] exps = fin == null ? new long[6] : new long[] { fin.eJ(), fin.eI(), fin.eO(), fin.eK(), fin.eM(), fin.eL() };
            long revMax = 1L; for (long val : revs) revMax = Math.max(revMax, val);
            long expMax = 1L; for (long val : exps) expMax = Math.max(expMax, val);
            for (int i = 0; i < revRows.length; i++) revRows[i].set(revs[i], revMax);
            for (int i = 0; i < expRows.length; i++) expRows[i].set(exps[i], expMax);

            revTotal.setText(Game.money(rev));
            expTotal.setText(Game.money(exp));
            revShareLbl.setText("Receitas " + Game.shortMoney(rev));
            expShareLbl.setText("Despesas " + Game.shortMoney(exp));
            long scale = Math.max(1L, (rev + exp) / 10000L);
            shareData[0] = (int) Math.min(Integer.MAX_VALUE / 2, rev / scale);
            shareData[1] = (int) Math.min(Integer.MAX_VALUE / 2, exp / scale);
            balanceShare.repaint();

            long avail = Math.max(0L, limit - debt);
            creditPct[0] = limit <= 0 ? 0 : (int) Math.min(100, Math.round(100.0 * debt / limit));
            creditBar.repaint();
            loanUsedPct.setText(creditPct[0] + "%");
            loanDebt.setText(Game.money(debt));
            loanAvail.setText(Game.money(avail));
            loanInterest.setText(Game.money(interest));
            if (debt >= limit) { loanStatus.setText("No limite"); Ui.color(loanStatus, Theme.DANGER); }
            else if (debt > 0) { loanStatus.setText("Ativo"); Ui.color(loanStatus, Theme.WARNING); }
            else { loanStatus.setText("Quitado"); Ui.color(loanStatus, Theme.ACCENT); }

            boolean canBorrow = debt < limit;
            borrow.setEnabled(canBorrow);
            borrow.setToolTipText(canBorrow ? "Adiciona 500 mil ao caixa (juros de 3% ao mês)" : "Limite máximo de empréstimo alcançado para esta divisão");
            boolean canPay = debt > 0 && cash >= 500000L;
            pay.setEnabled(canPay);
            pay.setToolTipText(debt <= 0 ? "Não há empréstimo ativo para quitar" : cash < 500000L ? "É preciso ter ao menos 500 mil em caixa" : "Quita 500 mil da dívida atual");
            String msg = loanHeading.getText();
            boolean warn = msg != null && msg.toLowerCase(Locale.ROOT).contains("limite");
            loanNotice.setText(warn ? "Limite máximo de empréstimo alcançado." : "");
            loanNotice.setVisible(warn);
        };
        cashWatch.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(refresh));
        loanHeading.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(refresh));
        refresh.run();

        JPanel kpis = Ui.row(16,
            Ui.grow(Ui.align(kpiCard("Dinheiro em caixa", "wallet", cashVal, Ui.muted("Disponível para negociações e obras")), "fill"), 1.25),
            Ui.grow(Ui.align(kpiCard("Resultado de " + seasonYear, "chart-column", netVal, Ui.muted("Receitas menos despesas")), "fill"), 1.05),
            Ui.grow(Ui.align(kpiCard(c.a.SR.isSalarioMensal() ? "Folha mensal" : "Folha semanal", "users", wageVal, Ui.muted("Elenco e juniores")), "fill"), 1.0),
            Ui.grow(Ui.align(kpiCard("Dívida bancária", "banknote", debtVal, debtSub), "fill"), 1.0));

        Ui.Card balanceCard = Ui.pad(Ui.card(8,
            Ui.row(12, Ui.heading("Balanço da temporada"), Ui.fill(), Ui.color(revShareLbl, Theme.ACCENT), Ui.muted("·"), Ui.color(expShareLbl, Theme.DANGER)),
            balanceShare), 12, 18, 12, 18);
        JPanel revCard = Ui.card("Receitas", Ui.color(revTotal, Theme.ACCENT), revList);
        JPanel expCard = Ui.card("Despesas", Ui.color(expTotal, Theme.DANGER), expList);
        JPanel breakdown = Ui.col(16, balanceCard, Ui.grid(2, 16, 16, revCard, expCard));

        JPanel loanCard = Ui.card(14,
            Ui.row(10, Ui.icon(Ui.heading("Empréstimo bancário"), "banknote", 18), Ui.fill(), loanStatus),
            Ui.labeled("Uso do limite", loanUsedPct, creditBar),
            Ui.col(8,
                Ui.pair("Valor emprestado", loanDebt),
                Ui.pair("Crédito disponível", loanAvail),
                Ui.pair("Limite da divisão", Ui.strong(Game.money(limit))),
                Ui.pair("Juros mensais (3%)", loanInterest)),
            loanNotice,
            Ui.fill(),
            Ui.line(),
            Ui.col(8, borrow, pay));

        JPanel content = Ui.col(16, kpis, Ui.row(16, Ui.grow(Ui.align(breakdown, "start")), Ui.width(Ui.align(loanCard, "fill"), 320)));
        v.page("Finanças").subtitle(club.getNome() + ", temporada " + seasonYear).limit(1320).close(close).body(Ui.scrollColumn(content));
    }

    private static long loanLimit(best.ah club) {
        int[] limits = { 1000000, 5000000, 3000000, 2000000, 1500000 };
        int div = club.getDivisao();
        return div >= 1 && div <= 4 ? limits[div] : limits[0];
    }

    private static JPanel kpiCard(String title, String icon, JLabel value, JLabel sub) {
        return Ui.card(6, Ui.row(8, Ui.icon(Ui.size(Ui.muted(title), Theme.CAPTION, true), icon, 15)), value, sub);
    }

    private static final class MoneyRow {
        final JPanel panel;
        private final JLabel amount = Ui.right(Ui.strong(""));
        private final int[] pct = { 0 };
        private final JComponent bar;

        MoneyRow(String name, Color tone) {
            bar = Ui.bar(() -> pct[0], () -> tone);
            panel = Ui.col(5, Ui.row(8, Ui.grow(Ui.text(name)), amount), bar);
        }

        void set(long value, long max) {
            amount.setText(Game.money(value));
            Ui.color(amount, value == 0 ? Theme.MUTED : Theme.TEXT);
            pct[0] = value <= 0 || max <= 0 ? 0 : (int) Math.max(3, Math.min(100, Math.round(100.0 * value / max)));
            bar.repaint();
        }
    }

    // ------------------------------------------------------------------ a.cl stadium

    private static void stadium(JComponent s, View v) {
        best.v st = Ui.field(s, "dH");
        best.ah club = Ui.field(s, "zY");
        int[] suggested = Ui.field(s, "BX");
        JButton expandBtn = Ui.field(s, "BY"), closeBtn = Ui.field(s, "BZ"), resetBtn = Ui.field(s, "Ca");
        JCheckBox autoCheck = Ui.field(s, "Cb");
        JLabel workLabel = Ui.field(s, "zh");
        JSpinner[] spinners = { Ui.<JSpinner>field(s, "Cl"), Ui.<JSpinner>field(s, "Ci"), Ui.<JSpinner>field(s, "Cj"), Ui.<JSpinner>field(s, "Ck") };
        int[] caps = st.dT();
        int totalCap = st.dW();
        String photo = totalCap < 25000 ? "estadio1" : totalCap < 55000 ? "estadio2" : "estadio3";

        // Hero banner with stadium photo.
        int pitch = Math.max(0, Math.min(best.aq.pb.length - 1, st.dX()));
        Color pitchTone = pitch <= 1 ? Theme.ACCENT : pitch == 2 ? Theme.WARNING : Theme.DANGER;
        JLabel maxIncomeVal = Ui.size(Ui.heading(""), Theme.SECTION, true);
        JLabel cashVal = Ui.size(Ui.heading(Game.money(club.kb())), Theme.SECTION, true);
        JPanel headline = Ui.col(6,
            Ui.size(Ui.title(st.dS()), Theme.NUMBER, true),
            Ui.row(10, Ui.icon(Ui.strong(Game.number(totalCap) + " lugares"), "users", 16), Ui.chip("Gramado: " + best.aq.pb[pitch], pitchTone)));
        JPanel stage = Ui.stage(photo, "bottom", new BorderLayout());
        stage.add(Ui.pad(Ui.row(20,
            Ui.align(new JLabel(Game.crest(club, 64)), "end"),
            Ui.grow(Ui.align(headline, "end")),
            Ui.align(onPhoto("Renda com casa cheia", maxIncomeVal), "end"),
            Ui.align(onPhoto("Caixa do clube", cashVal), "end")), 20, 24, 18, 24), BorderLayout.SOUTH);
        Ui.Card banner = new Ui.Card(new BorderLayout());
        banner.add(stage);
        Ui.height(banner, 136);

        // Sector prices & capacity table.
        Ui.quiet(resetBtn, "Aplicar sugeridos", "rotate-ccw");
        Ui.option(autoCheck, "Usar sempre os preços sugeridos");
        JLabel[] diffChips = new JLabel[4];
        JLabel[] sectorIncome = new JLabel[4];
        JPanel sectorsBody = Ui.col(10,
            Ui.row(10,
                Ui.grow(Ui.size(Ui.muted("Setor"), Theme.CAPTION, true)),
                Ui.width(Ui.right(Ui.size(Ui.muted("Lugares"), Theme.CAPTION, true)), 92),
                Ui.width(Ui.center(Ui.size(Ui.muted("Sugerido"), Theme.CAPTION, true)), 74),
                Ui.width(Ui.center(Ui.size(Ui.muted("Preço"), Theme.CAPTION, true)), 92),
                Ui.width(Ui.center(Ui.size(Ui.muted("Faixa"), Theme.CAPTION, true)), 86),
                Ui.width(Ui.right(Ui.size(Ui.muted("Renda máx."), Theme.CAPTION, true)), 96)));
        for (int i = 0; i < 4; i++) {
            Ui.input(spinners[i]);
            diffChips[i] = Ui.chip("Sugerido", Theme.ACCENT);
            sectorIncome[i] = Ui.right(Ui.strong(""));
            int pctShare = totalCap <= 0 ? 0 : (int) Math.round(100.0 * caps[i] / totalCap);
            JPanel nameCell = Ui.row(8, new JLabel(dotIcon(SECTOR_TONES[i], 10)), Ui.col(1, Ui.strong(SECTORS[i]), Ui.size(Ui.muted(pctShare + "% do estádio"), Theme.CAPTION, false)));
            JPanel chipWrap = Ui.panel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            chipWrap.add(diffChips[i]);
            sectorsBody.add(Ui.row(10,
                Ui.grow(nameCell),
                Ui.width(Ui.right(Ui.strong(Game.number(caps[i]))), 92),
                Ui.width(Ui.center(Ui.muted(String.valueOf(suggested[i]))), 74),
                Ui.width(spinners[i], 92),
                Ui.width(chipWrap, 86),
                Ui.width(sectorIncome[i], 96)));
        }

        Runnable syncPrices = () -> {
            resetBtn.setToolTipText(autoCheck.isSelected() ? "Desmarque a opção de preços sugeridos para editar manualmente" : "Volta os quatro setores para o preço sugerido");
            long totalMax = 0L;
            for (int i = 0; i < 4; i++) {
                int price = ((Number) spinners[i].getValue()).intValue();
                int diff = price - suggested[i];
                long inc = (long) caps[i] * price;
                totalMax += inc;
                sectorIncome[i].setText(Game.shortMoney(inc));
                if (diff == 0) { diffChips[i].setText("Sugerido"); Ui.color(diffChips[i], Theme.ACCENT); }
                else if (diff > 0) { diffChips[i].setText("+" + diff); Ui.color(diffChips[i], Theme.WARNING); }
                else { diffChips[i].setText(String.valueOf(diff)); Ui.color(diffChips[i], Theme.INFO); }
            }
            maxIncomeVal.setText(Game.money(totalMax));
        };
        for (JSpinner sp : spinners) sp.addChangeListener(ev -> syncPrices.run());
        autoCheck.addActionListener(ev -> SwingUtilities.invokeLater(syncPrices));
        resetBtn.addActionListener(ev -> SwingUtilities.invokeLater(syncPrices));
        syncPrices.run();

        JPanel pricesCard = Ui.card(14,
            Ui.row(10, Ui.heading("Setores e ingressos"), Ui.fill(), resetBtn),
            Ui.share(caps, SECTOR_TONES),
            sectorsBody,
            Ui.line(),
            Ui.row(12, autoCheck, Ui.fill(), Ui.size(Ui.muted("Cada ponto acima do sugerido tira perto de 3% do público. Abaixo, atrai mais."), Theme.CAPTION, false)));

        // Right card: expansion status & capacity ceiling.
        int[] seasonMax = stadiumLimits();
        int maxTotal = seasonMax[0] + seasonMax[1] + seasonMax[2] + seasonMax[3];
        int[] capPct = { maxTotal <= 0 ? 0 : (int) Math.min(100, Math.round(100.0 * totalCap / maxTotal)) };
        JLabel statusChip = Ui.chip("Disponível", Theme.ACCENT);
        JPanel workBox = Ui.col(10);
        Ui.primary(expandBtn, "Expandir estádio", "hammer");

        Runnable syncWork = () -> {
            cashVal.setText(Game.money(club.kb()));
            workBox.removeAll();
            best.B activeWork = findExpansion(st);
            boolean building = activeWork != null || (workLabel.getText() != null && !workLabel.getText().trim().isEmpty());
            if (building) {
                statusChip.setText("Em obra"); Ui.color(statusChip, Theme.WARNING);
                String endText = activeWork != null && activeWork.ew() != null
                    ? DateFormat.getDateInstance().format(activeWork.ew().getTime())
                    : workLabel.getText().replace("Expansão com término em:", "").trim();
                workBox.add(Ui.row(10, Ui.icon(Ui.strong("Obra em andamento"), "hammer", 17)));
                workBox.add(Ui.pair("Previsão de término", Ui.color(Ui.strong(endText), Theme.WARNING)));
                if (activeWork != null) {
                    int[] added = Ui.field(activeWork, "dJ");
                    int sum = 0; for (int val : added) sum += val;
                    if (sum > 0) {
                        workBox.add(Ui.pair("Novos lugares", Ui.color(Ui.strong("+" + Game.number(sum)), Theme.ACCENT)));
                        for (int i = 0; i < 4; i++) if (added[i] > 0) workBox.add(Ui.pair(SECTORS[i], Ui.muted("+" + Game.number(added[i]))));
                    }
                }
            } else {
                statusChip.setText("Disponível"); Ui.color(statusChip, Theme.ACCENT);
                int remainingTotal = 0;
                for (int i = 0; i < 4; i++) {
                    int rem = Math.max(0, seasonMax[i] - caps[i]);
                    remainingTotal += rem;
                    workBox.add(Ui.pair(SECTORS[i], Ui.muted(rem > 0 ? "até +" + Game.number(rem) : "No limite")));
                }
                if (remainingTotal <= 0) {
                    expandBtn.setEnabled(false);
                    expandBtn.setToolTipText("O estádio já atingiu o limite máximo desta temporada");
                }
            }
            workBox.revalidate(); workBox.repaint();
        };
        workLabel.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(syncWork));
        syncWork.run();

        JPanel expansionCard = Ui.card(14,
            Ui.row(10, Ui.heading("Ampliação"), Ui.fill(), statusChip),
            Ui.labeled("Capacidade frente ao limite", Ui.strong(Game.number(totalCap) + " / " + Game.number(maxTotal)), Ui.bar(() -> capPct[0], () -> Theme.ACCENT)),
            Ui.line(),
            workBox);

        JPanel content = Ui.col(16, Ui.grow(banner), Ui.row(16, Ui.grow(Ui.align(pricesCard, "fill")), Ui.width(Ui.align(expansionCard, "fill"), 350)));
        // The price being typed is kept too, even when Esc closes the page.
        v.page("Estádio").actions(expandBtn).close(() -> { for (JSpinner sp : spinners) commit(sp); Ui.click(closeBtn); }).body(Ui.scrollColumn(content));
    }

    private static JPanel onPhoto(String name, JLabel value) { return Ui.col(3, Ui.color(Ui.size(Ui.muted(name), Theme.CAPTION, true), Theme.TEXT), value); }
    private static void commit(JSpinner spinner) { try { spinner.commitEdit(); } catch (java.text.ParseException invalid) { /* the last valid number stays */ } }

    private static int[] stadiumLimits() {
        // Mirrors native a.cq's exact branch order so displayed limits always match what the game accepts.
        if (c.a.SR.H() >= 2) return best.aq.pa[1];
        return new int[] { 18000, 80000, 9000, 700 };
    }

    private static best.B findExpansion(best.v st) {
        if (c.a.SR == null || c.a.SR.bw() == null) return null;
        for (Object item : c.a.SR.bw()) if (item instanceof best.B && ((best.B) item).ev() == st) return (best.B) item;
        return null;
    }

    // ------------------------------------------------------------------ a.cq expand stadium

    private static void expandStadium(JComponent s, View v) {
        best.v st = Ui.field(s, "dH");
        best.ah club = Ui.field(s, "zu");
        int[] maxAdd = Ui.field(s, "Cp");
        int[] current = Ui.field(s, "Cq");
        JSpinner[] spinners = { Ui.<JSpinner>field(s, "CA"), Ui.<JSpinner>field(s, "CB"), Ui.<JSpinner>field(s, "CC"), Ui.<JSpinner>field(s, "CD") };
        JButton closeBtn = Ui.field(s, "ud"), quoteBtn = Ui.field(s, "Cu"), buildBtn = Ui.field(s, "Cv");

        JPanel grid = Ui.grid(2, 16, 14);
        for (int i = 0; i < 4; i++) {
            Ui.input(spinners[i]);
            if (maxAdd[i] > 0 && spinners[i].getModel() instanceof SpinnerNumberModel) {
                ((SpinnerNumberModel) spinners[i].getModel()).setStepSize(Math.min(EXPAND_STEPS[i], maxAdd[i]));
            }
            JLabel limitLbl = Ui.size(Ui.muted(maxAdd[i] > 0 ? "Até +" + Game.number(maxAdd[i]) + " lugares" : "Setor no limite máximo"), Theme.CAPTION, false);
            grid.add(Ui.col(6, Ui.row(8, new JLabel(dotIcon(SECTOR_TONES[i], 8)), Ui.strong(SECTORS[i]), Ui.fill(), Ui.muted("Atual: " + Game.number(current[i]))), spinners[i], limitLbl));
        }

        JPanel quoteArea = Ui.col(10);
        Runnable renderQuote = () -> {
            int added = 0;
            for (JSpinner sp : spinners) added += ((Number) sp.getValue()).intValue();
            quoteArea.removeAll();
            if (added <= 0) {
                quoteArea.add(Ui.muted("Escolha quantos lugares construir em cada setor para ver o orçamento e o prazo."));
            } else {
                int cost = Ui.<Integer>field(s, "Ct");
                Calendar end = Ui.field(s, "dI");
                boolean canAfford = club.kb() >= cost;
                String date = end == null ? "-" : DateFormat.getDateInstance().format(end.getTime());
                JLabel costLbl = Ui.color(Ui.size(Ui.heading(Game.money(cost)), Theme.HEADING, true), canAfford ? Theme.ACCENT : Theme.DANGER);
                quoteArea.add(Ui.grid(3, 14, 0,
                    Ui.stat("Novos lugares", Ui.strong("+" + Game.number(added) + " (total " + Game.number(st.dW() + added) + ")")),
                    Ui.stat("Custo da obra", costLbl),
                    Ui.stat("Previsão de término", Ui.strong(date))));
                if (!canAfford) {
                    quoteArea.add(Ui.row(8, Ui.icon(Ui.color(Ui.text("Saldo insuficiente: faltam " + Game.money(cost - club.kb()) + "."), Theme.DANGER), "triangle-alert", 16)));
                } else {
                    quoteArea.add(Ui.muted("Caixa restante após iniciar a obra: " + Game.money(club.kb() - cost)));
                }
            }
            // Brasfoot hides the button without a quote and refuses in a message box without the money.
            buildBtn.setVisible(true); buildBtn.setEnabled(added > 0 && club.kb() >= Ui.<Integer>field(s, "Ct"));
            quoteArea.revalidate(); quoteArea.repaint();
        };
        // The quote follows the numbers, so its button is not needed.
        quoteBtn.setVisible(false);
        for (JSpinner sp : spinners) sp.addChangeListener(ev -> { Ui.click(quoteBtn); renderQuote.run(); });
        renderQuote.run();

        JButton cancel = Ui.quiet(new JButton(), "Cancelar", null);
        cancel.addActionListener(ev -> Ui.click(closeBtn));
        Ui.primary(buildBtn, "Iniciar construção", "hammer");

        v.card("Expandir estádio", 620)
            .subtitle(st.dS() + " · Caixa disponível: " + Game.money(club.kb()))
            .close(closeBtn)
            .body(Ui.col(16, grid, Ui.line(), quoteArea))
            .footer(cancel, buildBtn);
    }

    // ------------------------------------------------------------------ a.ds youth academy

    private static void youth(JComponent s, View v) {
        best.ah club = Ui.field(s, "zu");
        best.ah myClub = Ui.field(s, "Af");
        boolean own = Boolean.TRUE.equals(Ui.field(s, "FM"));
        JButton closeBtn = Ui.field(s, "vb"), promoteBtn = Ui.field(s, "FQ"), dismissBtn = Ui.field(s, "FP"), buyBtn = Ui.field(s, "FN"), nickBtn = Ui.field(s, "FO");
        JScrollPane tableScroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "FR");

        Tables.layout(table)
            .fixed(0, "", 30, "Situação")
            .fixed("P", "Pos.", 48, "Posição")
            .fixed("Pais", "País", 78, "Nacionalidade").left().above(920)
            .grow("Nome", "Nome", 190, null)
            .fixed("Idade", "Idade", 54, null)
            .fixed("L", "Lado", 48, "Lado preferido: direito ou esquerdo").above(840)
            .grow("Desenvolvimento", "Desenvolvimento", 125, "Progresso na base")
            .fixed("CPE", "Potencial", 104, "Capacidade potencial estimada")
            .fixed("Car", "Estilo", 84, "Características").above(980)
            .fixed("Valor estimado", "Valor", 78, "Valor estimado").right()
            .fixed("Salário", "Salário", 72, "Salário atual").right().above(880)
            .apply();

        Ui.primary(promoteBtn, "Promover ao elenco", "arrow-up");
        Ui.secondary(nickBtn, "Definir apelido", "pencil");
        Ui.danger(dismissBtn, "Dispensar", "user-x");
        Ui.primary(buyBtn, "Propor compra", "handshake");
        if (!own && !buyBtn.isEnabled()) buyBtn.setToolTipText("Sua academia já atingiu o limite de 20 juniores");

        JLabel countLbl = Ui.muted("");
        Ui.icon(countLbl, "sprout", 16);

        JPanel detailBody = Ui.col(12);
        JPanel actionsBox = own ? Ui.col(8, promoteBtn, nickBtn, dismissBtn) : Ui.col(8, buyBtn);

        Runnable applyFilter = () -> {
            Object wanted = table.getClientProperty(FILTER);
            if (!(wanted instanceof Integer) || !(table.getRowSorter() instanceof TableRowSorter)) return;
            int pos = (Integer) wanted;
            @SuppressWarnings("unchecked")
            TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) table.getRowSorter();
            sorter.setRowFilter(pos < 0 ? null : new RowFilter<TableModel, Integer>() {
                @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) {
                    Object val = row.getValue(0);
                    return !(val instanceof best.F) || ((best.F) val).getPosicao() == pos;
                }
            });
            if (table.getSelectedRow() < 0 && table.getRowCount() > 0) table.setRowSelectionInterval(0, 0);
        };

        Runnable syncDetail = () -> {
            int row = table.getSelectedRow();
            best.F junior = null;
            if (row >= 0 && row < table.getRowCount()) {
                int modelRow = table.convertRowIndexToModel(row);
                Object val = table.getModel().getValueAt(modelRow, 0);
                if (val instanceof best.F) junior = (best.F) val;
            }
            // Keep native a.ds.FL aligned with the visible row even when a filter replaces row 0 without moving the index.
            Ui.call(s, "z", junior);
            boolean has = junior != null;
            int size = club.ky().size();
            countLbl.setText(own ? size + "/20" : size == 1 ? "1 júnior" : size + " juniores");
            promoteBtn.setEnabled(has && club.kc().size() < 35);
            promoteBtn.setToolTipText(!has ? "Selecione um júnior na lista" : club.kc().size() >= 35 ? "O elenco profissional está cheio (35/35)" : null);
            nickBtn.setEnabled(has);
            dismissBtn.setEnabled(has);
            if (!own) {
                boolean canBuy = has && myClub.ky().size() < 20;
                buyBtn.setEnabled(canBuy);
                buyBtn.setToolTipText(myClub.ky().size() >= 20 ? "Sua academia já atingiu o limite de 20 juniores" : !has ? "Selecione um júnior na lista" : null);
            }

            detailBody.removeAll();
            if (junior == null) {
                detailBody.add(Ui.empty("sprout", "Nenhum júnior selecionado", "Escolha um atleta na lista para ver potencial e ações."));
            } else {
                JLabel nameLbl = Ui.size(Ui.heading(junior.getNome()), Theme.SECTION, true);
                nameLbl.setIcon(Game.flag(junior.getPais(), 22));
                int dev = Math.max(0, Math.min(100, junior.fE()));
                int[] devArr = { dev };
                JComponent devBar = Ui.bar(() -> devArr[0], () -> Ui.level(dev));
                String traits = traitNames(junior);
                detailBody.add(Ui.col(3, nameLbl, Ui.muted(Game.about(junior))));
                detailBody.add(Ui.line());
                detailBody.add(Ui.pair("Potencial", new JLabel(Icons.stars(Math.max(2, junior.fD())))));
                detailBody.add(Ui.labeled("Desenvolvimento", Ui.strong(dev + "%"), devBar));
                detailBody.add(Ui.pair("Características", Ui.strong(traits)));
                detailBody.add(Ui.line());
                detailBody.add(Ui.pair("Valor estimado", Ui.strong(Game.money(junior.fk()))));
                detailBody.add(Ui.pair("Salário", Ui.strong(Game.money(junior.fj()))));
                if (own) {
                    int pro = club.kc().size();
                    detailBody.add(Ui.pair("Elenco profissional", Ui.color(Ui.strong(pro + "/35"), pro >= 35 ? Theme.DANGER : Theme.TEXT)));
                } else {
                    int mine = myClub.ky().size();
                    detailBody.add(Ui.pair("Suas vagas na base", Ui.color(Ui.strong(mine + "/20"), mine >= 20 ? Theme.DANGER : Theme.TEXT)));
                }
            }
            detailBody.revalidate(); detailBody.repaint();
        };

        TableModelListener modelWatcher = ev -> SwingUtilities.invokeLater(syncDetail);
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) syncDetail.run(); });
        table.getModel().addTableModelListener(modelWatcher);
        table.addPropertyChangeListener("model", ev -> { table.getModel().addTableModelListener(modelWatcher); SwingUtilities.invokeLater(() -> { applyFilter.run(); syncDetail.run(); }); });
        table.addPropertyChangeListener("rowSorter", ev -> SwingUtilities.invokeLater(() -> { applyFilter.run(); syncDetail.run(); }));

        Ui.Tabs posFilter = Ui.choices(0, idx -> { table.putClientProperty(FILTER, idx - 1); applyFilter.run(); syncDetail.run(); },
            "Todos", "Goleiros", "Laterais", "Zagueiros", "Meias", "Atacantes");
        JComponent listArea = Ui.orEmpty(table, Ui.table(tableScroll, table),
            Ui.empty("sprout", "Nenhum júnior encontrado", "Altere o filtro de posição ou aguarde novos atletas na academia."));
        JPanel sheet = Ui.sheet(Ui.row(12, Ui.heading(own ? "Academia de juniores" : "Base do " + club.getNome()), countLbl, Ui.fill(), posFilter), listArea);
        JPanel detailCard = Ui.card(14, Ui.grow(detailBody), Ui.line(), actionsBox);
        syncDetail.run();

        v.page("Juniores").limit(1560).close(closeBtn);
        if (!own) v.titled(Game.club(club, 34, "Academia de juniores"));
        v.body(Ui.row(16, Ui.grow(Ui.align(sheet, "fill")), Ui.width(Ui.align(detailCard, "fill"), 336)));
    }

    private static String traitNames(best.F player) {
        int c1 = player.getCr1(), c2 = player.getCr2();
        String s1 = c1 >= 0 && c1 < best.aq.qM.length ? best.aq.qM[c1] : "";
        String s2 = c2 >= 0 && c2 < best.aq.qM.length ? best.aq.qM[c2] : "";
        if (s1.isEmpty()) return s2.isEmpty() ? "-" : s2;
        return s2.isEmpty() || s1.equals(s2) ? s1 : s1 + ", " + s2;
    }

    // ------------------------------------------------------------------ a.l youth nickname

    private static void youthNickname(JComponent s, View v) {
        best.F junior = Ui.field(s, "uz");
        JButton cancelBtn = Ui.field(s, "uC"), okBtn = Ui.field(s, "uD");
        JTextField input = Ui.placeholder(Ui.input(Ui.<JTextField>field(s, "uE")), "Ex.: Pedrinho (2 a 32 caracteres)");
        JLabel err = Ui.color(Ui.muted(Ui.<JLabel>field(s, "uH")), Theme.DANGER);
        JLabel counter = Ui.muted("0/32");

        Ui.typed(input, () -> {
            int len = input.getText().length();
            counter.setText(len + "/32");
            Ui.color(counter, len > 32 ? Theme.DANGER : Theme.MUTED);
            if (len >= 2 && len <= 32) err.setVisible(false);
        });

        JPanel playerRow = Ui.row(12, new JLabel(Game.flag(junior.getPais(), 24)),
            Ui.grow(Ui.col(2, Ui.strong(junior.getNome()), Ui.muted(Game.about(junior)))));

        v.card("Definir apelido", 460)
            .subtitle("O apelido substitui o nome atual do júnior nas listas e partidas.")
            .close(cancelBtn).enter(okBtn).focus(input)
            .body(Ui.col(14, playerRow, Ui.line(), Ui.labeled("Novo apelido", counter, input), err))
            .footer(Ui.quiet(cancelBtn, "Cancelar", null), Ui.primary(okBtn, "Salvar apelido", "check"));
    }

    // ------------------------------------------------------------------ a.iQ training

    private static void training(JComponent s, View v) {
        best.ah club = Ui.field(s, "uk");
        JButton closeBtn = Ui.field(s, "vm");
        JRadioButton mainBtn = Ui.option(Ui.<JRadioButton>field(s, "MW"), "Habilidades principais");
        JRadioButton secBtn = Ui.option(Ui.<JRadioButton>field(s, "MX"), "Habilidades secundárias");
        JCheckBox autoCheck = Ui.option(Ui.<JCheckBox>field(s, "MY"), "Deixar o auxiliar técnico decidir semanalmente");
        mainBtn.setFont(Theme.font(Theme.HEADING, true));
        secBtn.setFont(Theme.font(Theme.HEADING, true));

        JLabel mainChip = Ui.chip("Em foco", Theme.ACCENT), secChip = Ui.chip("Em foco", Theme.ACCENT);
        JLabel modeChip = Ui.chip("", Theme.INFO);
        JLabel mainProfileTag = Ui.chip("Em foco", Theme.ACCENT), secProfileTag = Ui.chip("Em foco", Theme.ACCENT);

        Ui.Card mainCard = Ui.card(10,
            Ui.row(10, Ui.grow(mainBtn), mainChip),
            Ui.row(6, Ui.chip("Gol", Theme.MUTED), Ui.chip("Desarme", Theme.MUTED), Ui.chip("Armação", Theme.MUTED), Ui.chip("Finalização", Theme.MUTED)),
            Ui.paragraph("Concentra o treino nos fundamentos diretos de defesa, criação e finalização.").hint(440));
        Ui.Card secCard = Ui.card(10,
            Ui.row(10, Ui.grow(secBtn), secChip),
            Ui.row(6, Ui.chip("Velocidade", Theme.MUTED), Ui.chip("Técnica", Theme.MUTED), Ui.chip("Passe", Theme.MUTED)),
            Ui.paragraph("Concentra o treino em velocidade, controle de bola e precisão nos passes.").hint(440));
        Ui.Card autoCard = Ui.card(8,
            Ui.row(10, Ui.grow(autoCheck), modeChip),
            Ui.paragraph("Quando ativado, o auxiliar técnico escolhe automaticamente o foco a cada semana.").hint(440));

        clickCard(mainCard, mainBtn);
        clickCard(secCard, secBtn);

        // Real squad averages computed from club.kc().
        int squadCount = 0, developing = 0, gkCount = 0, fieldCount = 0;
        long sumGol = 0, sumDes = 0, sumArm = 0, sumFin = 0, sumVel = 0, sumTec = 0, sumPas = 0;
        for (Object item : club.kc()) {
            best.F player = (best.F) item;
            squadCount++;
            if (player.getIdade() < 32) developing++;
            if (player.getPosicao() == 0) { gkCount++; sumGol += player.gK(); }
            else { fieldCount++; sumDes += player.gN(); sumArm += player.gO(); sumFin += player.gP(); }
            sumVel += player.gJ(); sumTec += player.gL(); sumPas += player.gM();
        }
        int avgGol = gkCount == 0 ? 0 : (int) Math.round(sumGol / (double) gkCount);
        int avgDes = fieldCount == 0 ? 0 : (int) Math.round(sumDes / (double) fieldCount);
        int avgArm = fieldCount == 0 ? 0 : (int) Math.round(sumArm / (double) fieldCount);
        int avgFin = fieldCount == 0 ? 0 : (int) Math.round(sumFin / (double) fieldCount);
        int avgVel = squadCount == 0 ? 0 : (int) Math.round(sumVel / (double) squadCount);
        int avgTec = squadCount == 0 ? 0 : (int) Math.round(sumTec / (double) squadCount);
        int avgPas = squadCount == 0 ? 0 : (int) Math.round(sumPas / (double) squadCount);

        boolean[] mainActive = { false }, secActive = { false };
        JPanel profileCard = Ui.card(12,
            Ui.row(10, Ui.heading("Média atual do elenco"), Ui.fill(), Ui.muted(squadCount + " jogadores · " + developing + " em evolução")),
            Ui.line(),
            Ui.row(8, Ui.strong("Principais"), Ui.fill(), mainProfileTag),
            skillBar("Gol (goleiros)", avgGol, () -> mainActive[0] ? Theme.ACCENT : Theme.INFO),
            skillBar("Desarme", avgDes, () -> mainActive[0] ? Theme.ACCENT : Theme.INFO),
            skillBar("Armação", avgArm, () -> mainActive[0] ? Theme.ACCENT : Theme.INFO),
            skillBar("Finalização", avgFin, () -> mainActive[0] ? Theme.ACCENT : Theme.INFO),
            Ui.line(),
            Ui.row(8, Ui.strong("Secundárias"), Ui.fill(), secProfileTag),
            skillBar("Velocidade", avgVel, () -> secActive[0] ? Theme.ACCENT : Theme.INFO),
            skillBar("Técnica", avgTec, () -> secActive[0] ? Theme.ACCENT : Theme.INFO),
            skillBar("Passe", avgPas, () -> secActive[0] ? Theme.ACCENT : Theme.INFO),
            Ui.fill(),
            Ui.size(Ui.muted("Jogadores com menos de 32 anos evoluem com o treino semanal."), Theme.CAPTION, false));

        Runnable sync = () -> {
            boolean auto = autoCheck.isSelected();
            boolean primary = mainBtn.isSelected();
            mainActive[0] = !auto && primary;
            secActive[0] = !auto && !primary;
            mainCard.edge(mainActive[0] ? Theme.ACCENT : primary ? Theme.EDGE : Theme.LINE);
            secCard.edge(secActive[0] ? Theme.ACCENT : !primary ? Theme.EDGE : Theme.LINE);
            autoCard.edge(auto ? Theme.INFO : Theme.LINE);
            mainChip.setVisible(primary);
            mainChip.setText(auto ? "Padrão" : "Em foco");
            Ui.color(mainChip, auto ? Theme.MUTED : Theme.ACCENT);
            secChip.setVisible(!primary);
            secChip.setText(auto ? "Padrão" : "Em foco");
            Ui.color(secChip, auto ? Theme.MUTED : Theme.ACCENT);
            modeChip.setText(auto ? "Automático" : "Manual");
            Ui.color(modeChip, auto ? Theme.INFO : Theme.ACCENT);
            mainProfileTag.setVisible(mainActive[0]);
            secProfileTag.setVisible(secActive[0]);
            profileCard.repaint();
        };
        mainBtn.addActionListener(ev -> SwingUtilities.invokeLater(sync));
        secBtn.addActionListener(ev -> SwingUtilities.invokeLater(sync));
        autoCheck.addActionListener(ev -> SwingUtilities.invokeLater(sync));
        sync.run();

        JPanel left = Ui.col(16, mainCard, secCard, autoCard);
        JPanel body = Ui.row(16, Ui.grow(Ui.align(left, "start"), 1.15), Ui.grow(Ui.align(profileCard, "start"), 1.0));
        v.page("Treino").subtitle(club.getNome()).limit(1320).close(closeBtn).body(Ui.scrollColumn(body));
    }

    private static void clickCard(Ui.Card card, AbstractButton target) {
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent ev) { if (target.isEnabled()) target.doClick(); } });
    }

    private static JPanel skillBar(String name, int value, Supplier<Color> tone) {
        int[] pct = { Math.max(0, Math.min(100, value)) };
        return Ui.row(12, Ui.width(Ui.text(name), 118), Ui.grow(Ui.bar(() -> pct[0], tone)), Ui.width(Ui.right(Ui.strong(String.valueOf(value))), 32));
    }

    // ------------------------------------------------------------------ a.bn messages

    private static void messages(JComponent s, View v) {
        JButton closeBtn = Ui.field(s, "vm"), fineBtn = Ui.field(s, "Aa"), skipBtn = Ui.field(s, "zZ");
        JLabel actionLbl = Ui.field(s, "Ab"), bodyLbl = Ui.field(s, "Ac");
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "Ad");
        ArrayList<?> list = Ui.field(s, "oh");

        Icon unreadDot = dotIcon(Theme.ACCENT, 8), readGap = Game.blank(8);
        TableCellRenderer inboxCell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                setIcon(null);
                if (!(val instanceof components.as)) return this;
                components.as msg = (components.as) val;
                boolean unread = !msg.vo();
                setFont(Theme.font(Theme.BODY, unread));
                if (col == 0) {
                    setText(msg.getData());
                    setForeground(unread ? Theme.TEXT : Theme.MUTED);
                    setIcon(unread ? unreadDot : readGap);
                } else {
                    setText(messageSubject(msg));
                    setForeground(unread ? Theme.TEXT : Theme.MUTED);
                    if (msg.vr()) setIcon(Icons.of("triangle-alert", 15, Theme.WARNING));
                }
                return this;
            }
        };
        Tables.layout(table)
            .fixed("Data", "Data", 114, null).left().with(inboxCell)
            .grow("Assunto", "Assunto", 280, null).with(inboxCell)
            .apply();

        JLabel summary = Ui.muted("");
        JLabel subjectLbl = Ui.size(Ui.heading("Selecione uma mensagem"), Theme.SECTION, true);
        JLabel dateLbl = Ui.icon(Ui.muted(""), "calendar", 15);
        JLabel stateChip = Ui.chip("Lida", Theme.MUTED);
        Ui.Paragraph bodyText = Ui.color(Ui.paragraph(bodyLbl).hint(540), Theme.TEXT);

        JLabel promptTitle = Ui.strong(""), fineInfo = Ui.muted("");
        Ui.danger(fineBtn, "Aplicar multa", "banknote");
        Ui.secondary(skipBtn, "Não multar", null);
        JPanel decisionPanel = Ui.col(12,
            Ui.line(),
            Ui.row(12,
                Ui.align(new JLabel(Icons.of("triangle-alert", 22, Theme.WARNING)), "start"),
                Ui.grow(Ui.col(2, promptTitle, fineInfo)),
                skipBtn, fineBtn));

        JLabel outcomeLbl = Ui.color(Ui.strong(""), Theme.ACCENT);
        JPanel outcomePanel = Ui.col(10,
            Ui.line(),
            Ui.row(10, new JLabel(Icons.of("circle-check", 18, Theme.ACCENT)), outcomeLbl));

        Runnable sync = () -> {
            int total = list == null ? 0 : list.size(), unread = 0;
            if (list != null) for (Object item : list) if (item instanceof components.as && !((components.as) item).vo()) unread++;
            summary.setText(total == 0 ? "Nenhuma mensagem" : unread == 0 ? total + (total == 1 ? " mensagem" : " mensagens")
                : total + (total == 1 ? " mensagem · " : " mensagens · ") + unread + (unread == 1 ? " não lida" : " não lidas"));

            components.as current = Ui.field(s, "zX");
            if (current != null) {
                subjectLbl.setText(messageSubject(current));
                dateLbl.setText(current.getData());
                if (current.vr()) { stateChip.setText("Decisão pendente"); Ui.color(stateChip, Theme.WARNING); }
                else { stateChip.setText("Lida"); Ui.color(stateChip, Theme.MUTED); }
            }
            boolean asking = fineBtn.isVisible();
            boolean done = !asking && actionLbl.isVisible();
            decisionPanel.setVisible(asking);
            if (asking) {
                promptTitle.setText(actionLbl.getText());
                int fine = current == null ? 0 : current.lY();
                fineInfo.setText(fine > 0 ? "Valor da multa: " + Game.money(fine) + " (10% do salário do jogador)." : "");
                fineInfo.setVisible(fine > 0);
            }
            outcomePanel.setVisible(done);
            if (done) outcomeLbl.setText("Multa aplicada ao jogador.");
            table.repaint();
        };
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) SwingUtilities.invokeLater(sync); });
        fineBtn.addActionListener(ev -> SwingUtilities.invokeLater(sync));
        skipBtn.addActionListener(ev -> SwingUtilities.invokeLater(sync));
        sync.run();

        JPanel inboxSheet = Ui.sheet(Ui.row(10, Ui.heading("Caixa de entrada"), Ui.fill()), Ui.table(scroll, table));
        JPanel readerCard = Ui.card(14,
            Ui.col(6, Ui.row(12, Ui.grow(subjectLbl), stateChip), dateLbl),
            Ui.line(),
            Ui.grow(Ui.scrollColumn(Ui.pad(bodyText, 4, 0, 8, 0))),
            decisionPanel,
            outcomePanel);

        JComponent content = Ui.orEmpty(table,
            Ui.row(16, Ui.width(Ui.align(inboxSheet, "fill"), 448), Ui.grow(Ui.align(readerCard, "fill"))),
            Ui.empty("mail", "Nenhuma mensagem na caixa de entrada", "Avisos da diretoria, da torcida e dos jogadores aparecerão aqui."));
        v.page("Mensagens").subtitle(summary).limit(1320).close(closeBtn).body(content);
    }

    private static String messageSubject(components.as msg) {
        String base = msg.vm() >= 0 && msg.vm() < best.ar.tP.length ? best.ar.tP[msg.vm()] : "";
        String extra = msg.vp() == null ? "" : msg.vp();
        String full = (base + " " + extra).replaceAll("\\s+", " ").trim();
        return full.isEmpty() ? "Mensagem" : full;
    }

    // ------------------------------------------------------------------ a.ip human coaches

    private static void coaches(JComponent s, View v) {
        JButton closeBtn = Ui.field(s, "vm"), addBtn = Ui.field(s, "MC"), removeBtn = Ui.field(s, "yZ");
        JLabel countSrc = Ui.field(s, "uh");
        JScrollPane scroll = Ui.field(s, "ut");
        JTable table = Ui.field(s, "MD");

        TableCellRenderer coachCell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, "", sel, foc, row, col);
                setIcon(null);
                if (!(val instanceof best.al)) return this;
                best.al coach = (best.al) val;
                if (col == 0) {
                    setText(coach.dS());
                    setIcon(Game.flag(coach.lE(), 18));
                    setForeground(Theme.TEXT);
                    setFont(Theme.font(Theme.BODY, true));
                } else {
                    best.ah club = coach.fg();
                    setText(club == null ? "Sem clube" : club.getNome());
                    setIcon(club == null ? Game.blank(20) : Game.crest(club, 20));
                    setForeground(club == null ? Theme.MUTED : Theme.TEXT);
                    setFont(Theme.font(Theme.BODY, false));
                }
                return this;
            }
        };
        Tables.layout(table)
            .grow("Tecnico", "Técnico", 220, null).with(coachCell)
            .grow("Time", "Clube atual", 220, null).with(coachCell)
            .apply();

        Ui.primary(addBtn, "Adicionar técnico", "user-plus");
        Ui.danger(removeBtn, "Remover técnico", "user-x");
        JLabel countChip = Ui.chip("", Theme.MUTED);
        JPanel detail = Ui.col(12);

        Runnable sync = () -> {
            int total = c.a.SR.M().size();
            countChip.setText(total + " / 20");
            addBtn.setEnabled(total < 20);
            addBtn.setToolTipText(total >= 20 ? "Limite de 20 técnicos humanos atingido" : null);

            int row = table.getSelectedRow();
            best.al selected = row >= 0 && row < c.a.SR.M().size() ? (best.al) c.a.SR.M().get(row) : null;
            removeBtn.setEnabled(selected != null);

            detail.removeAll();
            if (selected == null) {
                detail.add(Ui.empty("user-cog", "Nenhum técnico selecionado", "Escolha um técnico na lista para ver os detalhes."));
            } else {
                best.ah club = selected.fg();
                best.ah national = selected.jo();
                JLabel nameLbl = Ui.size(Ui.heading(selected.dS()), Theme.SECTION, true);
                nameLbl.setIcon(Game.flag(selected.lE(), 24));
                detail.add(Ui.row(10, Ui.grow(nameLbl), Ui.chip(club != null ? "Em atividade" : "Livre", club != null ? Theme.ACCENT : Theme.MUTED)));
                detail.add(club != null ? Game.club(club, 42, "Clube atual") : Ui.muted("Sem clube no momento"));
                if (national != null) detail.add(Game.club(national, 32, "Seleção"));
                detail.add(Ui.line());

                int games = selected.A(), wins = selected.lJ(), losses = selected.lK();
                int draws = Math.max(0, games - wins - losses);
                int titles = selected.cT() == null ? 0 : selected.cT().size();
                detail.add(Ui.grid(2, 14, 12,
                    Ui.stat("Jogos", Ui.strong(Game.number(games))),
                    Ui.stat("Títulos", Ui.strong(Game.number(titles))),
                    Ui.stat("Ranking", Ui.strong(Game.number(selected.lI()) + " pts")),
                    Ui.stat("Vitórias", Ui.strong(Game.number(wins)))));
                if (games > 0) {
                    detail.add(Ui.col(6,
                        Ui.share(new int[] { wins, draws, losses }, Theme.ACCENT, Theme.MUTED, Theme.DANGER),
                        Ui.row(10, Ui.size(Ui.color(Ui.muted(wins + " V"), Theme.ACCENT), Theme.CAPTION, true),
                            Ui.size(Ui.muted(draws + " E"), Theme.CAPTION, true),
                            Ui.size(Ui.color(Ui.muted(losses + " D"), Theme.DANGER), Theme.CAPTION, true))));
                }
                detail.add(Ui.fill());
                if (club != null) {
                    detail.add(Ui.line());
                    detail.add(Ui.row(8, Ui.align(new JLabel(Icons.of("info", 16, Theme.MUTED)), "start"),
                        Ui.grow(Ui.paragraph("Para remover um técnico em atividade, peça demissão do clube antes.").hint(270))));
                }
            }
            detail.revalidate(); detail.repaint();
        };

        countSrc.addPropertyChangeListener("text", ev -> SwingUtilities.invokeLater(() -> {
            if (table.getModel() instanceof AbstractTableModel) ((AbstractTableModel) table.getModel()).fireTableDataChanged();
            if (table.getSelectedRow() < 0 && table.getRowCount() > 0) table.setRowSelectionInterval(0, 0);
            sync.run();
        }));
        table.getSelectionModel().addListSelectionListener(ev -> { if (!ev.getValueIsAdjusting()) sync.run(); });
        sync.run();

        JPanel listSheet = Ui.sheet(
            Ui.row(10, Ui.heading("Técnicos humanos"), countChip, Ui.fill(), removeBtn),
            Ui.orEmpty(table, Ui.table(scroll, table), Ui.empty("user-cog", "Nenhum técnico humano", "Adicione um técnico para começar a controlar um clube.")));
        JPanel detailCard = Ui.card(14, Ui.grow(detail));
        v.page("Técnicos").limit(1320).actions(addBtn).close(closeBtn)
            .body(Ui.row(16, Ui.grow(Ui.align(listSheet, "fill")), Ui.width(Ui.align(detailCard, "fill"), 348)));
    }

    // ------------------------------------------------------------------ a.a add coach

    private static void addCoach(JComponent s, View v) {
        JButton addBtn = Ui.field(s, "uc"), cancelBtn = Ui.field(s, "ud");
        JTextField nameField = Ui.placeholder(Ui.input(Ui.<JTextField>field(s, "uf")), "Digite o nome do técnico");
        JComboBox<?> countryBox = Ui.input(Ui.<JComboBox<?>>field(s, "ue"));
        if (countryBox.getRenderer() instanceof JLabel) {
            JLabel renderer = (JLabel) countryBox.getRenderer();
            renderer.setOpaque(true);
            renderer.setIconTextGap(8);
            renderer.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        }
        v.card("Adicionar técnico humano", 460)
            .subtitle("O técnico entra disponível para assumir um clube na carreira.")
            .close(cancelBtn).enter(addBtn).focus(nameField)
            .body(Ui.col(14, Ui.labeled("Nome", nameField), Ui.labeled("Nacionalidade", countryBox)))
            .footer(Ui.quiet(cancelBtn, "Cancelar", null), Ui.primary(addBtn, "Adicionar", "user-plus"));
    }

    // ------------------------------------------------------------------ a.fB preferences

    private static void preferences(JComponent s, View v) {
        JButton closeBtn = Ui.field(s, "vm"), colorsBtn = Ui.field(s, "IM"), toResultsBtn = Ui.field(s, "yV"), toWatchBtn = Ui.field(s, "yZ");
        JComboBox<?> autoSave = Ui.input(Ui.<JComboBox<?>>field(s, "Jk"));
        JComboBox<?> gameSpeed = Ui.input(Ui.<JComboBox<?>>field(s, "Jp"));
        JComboBox<?> aiSpeed = Ui.input(Ui.<JComboBox<?>>field(s, "Jq"));
        JComboBox<?> aiPens = Ui.input(Ui.<JComboBox<?>>field(s, "Ji"));
        JComboBox<?> coachMoves = Ui.input(Ui.<JComboBox<?>>field(s, "Jo"));
        JComboBox<?> halfSubs = Ui.input(Ui.<JComboBox<?>>field(s, "Jm"));
        JComboBox<?> contractWarn = Ui.input(Ui.<JComboBox<?>>field(s, "IW"));

        JCheckBox auctions = Ui.field(s, "IL"), autoRenew = Ui.field(s, "IN"), scoreColorOn = Ui.field(s, "IO"), sounds = Ui.field(s, "IV");
        JCheckBox homeBold = Ui.field(s, "IU"), listColors = Ui.field(s, "IP"), groupState = Ui.field(s, "IQ"), hideLeagues = Ui.field(s, "IT");
        JCheckBox hideForeignState = Ui.field(s, "IR"), hideRegionals = Ui.field(s, "IS");

        JLabel[] scoreSrc = { Ui.<JLabel>field(s, "Ef"), Ui.<JLabel>field(s, "Eg"), Ui.<JLabel>field(s, "Eh") };
        JLabel[] themeSrc = { Ui.<JLabel>field(s, "Jr"), Ui.<JLabel>field(s, "Js"), Ui.<JLabel>field(s, "Jt"), Ui.<JLabel>field(s, "Ju"), Ui.<JLabel>field(s, "Jv") };

        JScrollPane leaguesScroll = Ui.field(s, "wi"), watchScroll = Ui.field(s, "zf"), resultsScroll = Ui.field(s, "ut");
        JTable leaguesTable = Ui.field(s, "JG"), watchTable = Ui.field(s, "afq"), resultsTable = Ui.field(s, "afr");

        // Tab 1: Geral (grouped by Partida, Automático, Salvamento, Som, Aparência).
        JPanel matchCard = Ui.card("Partida", null,
            Ui.grid(2, 12, 12,
                Ui.labeled("Velocidade das partidas", gameSpeed),
                Ui.labeled("Velocidade sem humanos", aiSpeed),
                Ui.labeled("Substituição no intervalo", halfSubs),
                Ui.labeled("Pênaltis sem humanos", aiPens)),
            Ui.labeled("Avisar mudanças de técnicos", coachMoves),
            Ui.line(),
            optionNote(homeBold, "Destacar eventos do time da casa", "Na partida, os lances do mandante aparecem em negrito na lista de jogos."));

        JPanel autoCard = Ui.card("Automático", null,
            Ui.labeled("Aviso de término de contrato", contractWarn),
            optionNote(autoRenew, "Renovar contratos encerrados automaticamente", "Mantém os jogadores no elenco quando o vínculo acaba."),
            optionNote(auctions, "Mostrar leilão de jogadores", "Exibe a tela de leilões quando houver jogadores disputados."));

        JPanel saveCard = Ui.card("Salvamento", null,
            Ui.labeled("Salvar automaticamente", autoSave),
            Ui.size(Ui.muted("Grava a carreira sozinho no intervalo escolhido."), Theme.CAPTION, false));

        JPanel soundCard = Ui.card("Som", null,
            optionNote(sounds, "Sons nos eventos dos jogos", "Toca efeitos de apito, gols, cartões e lesões durante a partida."));

        JPanel scoreSwatches = Ui.row(8);
        for (int i = 0; i < scoreSrc.length; i++) {
            int idx = i;
            scoreSwatches.add(swatchChoice(Theme.data(Color.decode(SCORE_COLORS[i])), SCORE_NAMES[i],
                () -> c.a.vM().getCorPlacar() == idx,
                () -> { Ui.click(scoreSrc[idx]); scoreSwatches.repaint(); }));
        }
        // The old color themes only painted the native windows.
        for (JLabel theme : themeSrc) theme.setVisible(false);
        Ui.secondary(colorsBtn, "Cores por posição", "palette");

        JPanel lookCard = Ui.card("Aparência", null,
            Ui.row(12, Ui.grow(Ui.option(scoreColorOn, "Cor nos placares de times humanos")), scoreSwatches),
            Ui.line(),
            Ui.row(12, Ui.grow(Ui.option(listColors, "Usar cores na lista de jogadores")), colorsBtn));

        JScrollPane generalTab = Ui.scrollColumn(Ui.row(16,
            Ui.grow(Ui.align(Ui.col(16, matchCard, autoCard), "start")),
            Ui.grow(Ui.align(Ui.col(16, lookCard, soundCard, saveCard), "start"))));

        // Tab 2: Competições sem humanos.
        Tables.layout(leaguesTable)
            .fixed("Ver", "Ver", 50, "Acompanhar liga sem humanos")
            .grow("País", "País", 200, null)
            .hide(2)
            .apply();
        // Native fV only toggles on column 0; allow clicking the country column too.
        leaguesTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent ev) {
                int row = leaguesTable.rowAtPoint(ev.getPoint()), col = leaguesTable.columnAtPoint(ev.getPoint());
                if (row >= 0 && col != 0 && ev.getClickCount() == 1) {
                    int modelRow = leaguesTable.convertRowIndexToModel(row);
                    ((b.A) leaguesTable.getModel()).ex(modelRow);
                    ((AbstractTableModel) leaguesTable.getModel()).fireTableRowsUpdated(modelRow, modelRow);
                } else if (row >= 0 && col == 0) {
                    SwingUtilities.invokeLater(leaguesTable::repaint);
                }
            }
        });

        Tables.layout(watchTable).grow(0, "", 180, null).apply();
        Tables.layout(resultsTable).grow(0, "", 180, null).apply();
        Ui.secondary(toResultsBtn, "", "chevron-right");
        toResultsBtn.setToolTipText("Mover competição selecionada para Ver só resultados");
        Ui.width(Ui.height(toResultsBtn, 36), 44);
        Ui.secondary(toWatchBtn, "", "chevron-left");
        toWatchBtn.setToolTipText("Mover competição selecionada para Ver partidas");
        Ui.width(Ui.height(toWatchBtn, 36), 44);

        JLabel watchCount = Ui.muted(""), resultsCount = Ui.muted("");
        Runnable syncComp = () -> {
            watchCount.setText(String.valueOf(watchTable.getRowCount()));
            resultsCount.setText(String.valueOf(resultsTable.getRowCount()));
            toResultsBtn.setEnabled(watchTable.getSelectedRow() >= 0);
            toWatchBtn.setEnabled(resultsTable.getSelectedRow() >= 0);
        };
        Runnable moved = () -> SwingUtilities.invokeLater(() -> {
            if (watchTable.getModel() instanceof AbstractTableModel) ((AbstractTableModel) watchTable.getModel()).fireTableDataChanged();
            if (resultsTable.getModel() instanceof AbstractTableModel) ((AbstractTableModel) resultsTable.getModel()).fireTableDataChanged();
            syncComp.run();
        });
        toResultsBtn.addActionListener(ev -> moved.run());
        toWatchBtn.addActionListener(ev -> moved.run());
        watchTable.getSelectionModel().addListSelectionListener(ev -> syncComp.run());
        resultsTable.getSelectionModel().addListSelectionListener(ev -> syncComp.run());
        watchTable.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent ev) { if (ev.getClickCount() == 2 && watchTable.getSelectedRow() >= 0) Ui.click(toResultsBtn); } });
        resultsTable.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent ev) { if (ev.getClickCount() == 2 && resultsTable.getSelectedRow() >= 0) Ui.click(toWatchBtn); } });
        syncComp.run();

        JPanel compChecks = Ui.card("Ligas e estaduais", null,
            Ui.option(hideLeagues, "Ocultar rodadas de ligas nacionais sem humanos"),
            Ui.option(hideForeignState, "Fora do Brasil, ocultar estaduais e regionais"),
            Ui.option(hideRegionals, "Ocultar regionais sem times humanos"),
            Ui.option(groupState, "Ver todos os estaduais agrupados"));
        JPanel leaguesSheet = Ui.sheet(
            Ui.row(10, Ui.heading("Ligas para acompanhar"), Ui.fill(), Ui.size(Ui.muted("Mesmo sem humanos"), Theme.CAPTION, false)),
            Ui.table(leaguesScroll, leaguesTable));
        JPanel leftComp = Ui.col(16, compChecks, Ui.grow(leaguesSheet));

        JPanel watchSheet = Ui.sheet(Ui.row(8, Ui.strong("Ver partidas"), Ui.fill(), watchCount),
            Ui.orEmpty(watchTable, Ui.table(watchScroll, watchTable), Ui.empty("trophy", "Nenhuma competição", "Mova torneios da direita para assistir às partidas.")));
        JPanel resultsSheet = Ui.sheet(Ui.row(8, Ui.strong("Ver só resultados"), Ui.fill(), resultsCount),
            Ui.orEmpty(resultsTable, Ui.table(resultsScroll, resultsTable), Ui.empty("trophy", "Nenhuma competição", "Mova torneios da esquerda para ver apenas o placar.")));
        JPanel rightComp = Ui.col(10,
            Ui.row(10, Ui.heading("Torneios sem times humanos"), Ui.fill(), Ui.size(Ui.muted("Duplo clique ou setas para mover"), Theme.CAPTION, false)),
            Ui.grow(Ui.row(12, Ui.grow(Ui.align(watchSheet, "fill")), Ui.align(Ui.col(10, toResultsBtn, toWatchBtn), "center"), Ui.grow(Ui.align(resultsSheet, "fill")))));
        JPanel compTab = Ui.row(16, Ui.width(Ui.align(leftComp, "fill"), 420), Ui.grow(Ui.align(rightComp, "fill")));

        CardLayout pages = new CardLayout();
        JPanel deck = Ui.panel(pages);
        deck.add(generalTab, "general");
        deck.add(compTab, "comp");
        Ui.Tabs tabs = Ui.tabs();
        tabs.add("Geral", "settings", true, () -> pages.show(deck, "general"));
        tabs.add("Competições", "trophy", false, () -> pages.show(deck, "comp"));

        v.page("Preferências")
            .subtitle("As mudanças valem na hora")
            .limit(1320)
            .close(closeBtn)
            .body(Ui.col(14, Ui.col(0, Ui.row(0, tabs), Ui.line()), Ui.grow(deck)));
    }

    private static JPanel optionNote(JCheckBox box, String title, String note) {
        Ui.option(box, title);
        return Ui.col(2, box, Ui.pad(Ui.size(Ui.muted(note), Theme.CAPTION, false), 0, 26, 0, 0));
    }

    private static JButton swatchChoice(Color fill, String tip, BooleanSupplier selected, Runnable onClick) {
        JButton btn = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Icons.smooth(g);
                int w = getWidth(), ht = getHeight();
                boolean on = selected.getAsBoolean();
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Double(3, 3, w - 6, ht - 6, 8, 8));
                g2.setStroke(new BasicStroke(on ? 2f : 1f));
                g2.setColor(on ? Theme.ACCENT : getModel().isRollover() ? Theme.TEXT : Theme.EDGE);
                g2.draw(new RoundRectangle2D.Double(1.5, 1.5, w - 3, ht - 3, 10, 10));
                if (on) {
                    g2.setColor(Theme.over(fill, null));
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D check = new Path2D.Double();
                    check.moveTo(w * .31, ht * .52); check.lineTo(w * .45, ht * .65); check.lineTo(w * .70, ht * .36);
                    g2.draw(check);
                }
                g2.dispose();
            }
        };
        btn.setBorder(null); btn.setContentAreaFilled(false); btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(tip);
        btn.addActionListener(ev -> onClick.run());
        return Ui.width(Ui.height(btn, 30), 30);
    }

    // ------------------------------------------------------------------ a.aX position colors

    private static void positionColors(JComponent s, View v) {
        JDialog dialog = Ui.field(s, "ub");
        JButton resetBtn = Ui.field(s, "zm"), saveBtn = Ui.field(s, "zn");
        JLabel[] swatches = { Ui.<JLabel>field(s, "zo"), Ui.<JLabel>field(s, "zp"), Ui.<JLabel>field(s, "zq"), Ui.<JLabel>field(s, "zr"), Ui.<JLabel>field(s, "zs") };

        JPanel rows = Ui.col(10);
        for (int i = 0; i < swatches.length; i++) {
            JLabel nativeSwatch = swatches[i];
            String posName = POSITIONS[i][0], posCode = POSITIONS[i][1];

            JLabel hexLbl = Ui.muted(hexOf(nativeSwatch.getBackground()));
            JComponent badge = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Color bg = safeColor(nativeSwatch.getBackground());
                    Graphics2D g2 = Icons.smooth(g);
                    g2.setColor(bg);
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 8, 8));
                    g2.dispose();
                    g.setFont(Theme.font(Theme.BODY, true));
                    g.setColor(Theme.over(bg, null));
                    FontMetrics fm = g.getFontMetrics();
                    Ui.write(this, g, posCode, (getWidth() - fm.stringWidth(posCode)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
            };
            Ui.width(Ui.height(badge, 26), 34);

            JButton pickBtn = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Color bg = safeColor(nativeSwatch.getBackground());
                    Graphics2D g2 = Icons.smooth(g);
                    g2.setColor(bg);
                    g2.fill(new RoundRectangle2D.Double(2, 2, getWidth() - 4, getHeight() - 4, 8, 8));
                    g2.setColor(getModel().isRollover() || isFocusOwner() ? Theme.ACCENT : Theme.EDGE);
                    g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 8, 8));
                    g2.dispose();
                }
            };
            pickBtn.setBorder(null); pickBtn.setContentAreaFilled(false); pickBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            pickBtn.setToolTipText("Escolher cor de " + posName.toLowerCase(Locale.ROOT));
            pickBtn.addActionListener(ev -> Ui.click(nativeSwatch));
            Ui.width(Ui.height(pickBtn, 30), 68);

            // Native a.aX assigns null if the user cancels JColorChooser; keep the previous color so saving never fails.
            nativeSwatch.addPropertyChangeListener("background", ev -> {
                if (ev.getNewValue() == null && ev.getOldValue() instanceof Color) {
                    nativeSwatch.setBackground((Color) ev.getOldValue());
                } else if (ev.getNewValue() instanceof Color) {
                    hexLbl.setText(hexOf((Color) ev.getNewValue()));
                    badge.repaint(); pickBtn.repaint();
                }
            });

            rows.add(Ui.row(12, badge, Ui.grow(Ui.strong(posName)), hexLbl, pickBtn));
        }

        JButton cancel = Ui.quiet(new JButton(), "Cancelar", null);
        cancel.addActionListener(ev -> Shell.dispose(dialog));

        v.card("Cores por posição", 460)
            .subtitle("Clique em uma cor para definir como cada posição aparece na lista de jogadores.")
            .close(() -> Shell.dispose(dialog)).enter(saveBtn)
            .body(rows)
            .footer(Ui.secondary(resetBtn, "Restaurar padrão", "rotate-ccw"), cancel, Ui.primary(saveBtn, "Salvar", "check"));
    }

    private static Color safeColor(Color color) { return color == null ? Theme.SURFACE : color; }
    private static String hexOf(Color color) { Color safe = safeColor(color); return String.format("#%06X", safe.getRGB() & 0xffffff); }

    // ------------------------------------------------------------------ a.jp about

    private static void about(JComponent s, View v) {
        JButton closeBtn = Ui.field(s, "vm");
        JLabel name = Ui.field(s, "ug"), site = Ui.field(s, "uh"), testers = Ui.field(s, "a_");
        JLabel extra1 = Ui.field(s, "ur"), author = Ui.field(s, "us"), reg = Ui.field(s, "vx"), extra2 = Ui.field(s, "vy");

        JPanel body = Ui.col(14,
            Ui.row(14,
                new JLabel(Icons.of("ball", 38, Theme.ACCENT)),
                Ui.grow(Ui.col(2, Ui.size(Ui.heading(name.getText()), Theme.SECTION, true), Ui.color(Ui.text(site.getText()), Theme.ACCENT))),
                reg.isVisible() ? Ui.chip(reg.getText(), Theme.WARNING) : null),
            Ui.line(),
            Ui.color(Ui.paragraph(author).hint(440), Theme.TEXT),
            Ui.paragraph(testers).hint(440));
        if (extra1.getText() != null && !extra1.getText().trim().isEmpty()) body.add(Ui.paragraph(extra1).hint(440));
        if (extra2.getText() != null && !extra2.getText().trim().isEmpty()) body.add(Ui.paragraph(extra2).hint(440));
        body.add(Ui.line());
        body.add(Ui.pair("Mod instalado", Ui.strong("Brasfoot Enhanced " + version())));

        v.card("Sobre", 500)
            .close(closeBtn).enter(closeBtn)
            .body(body)
            .footer(Ui.primary(closeBtn, "Fechar", null));
    }

    private static String version() {
        try (Scanner text = new Scanner(ClubScreens.class.getResourceAsStream("version.txt"), "UTF-8")) { return text.next(); }
    }

    // ------------------------------------------------------------------ a.fw save as

    private static void saveAs(JComponent s, View v) {
        JDialog dialog = Ui.field(s, "ub");
        JButton saveBtn = Ui.field(s, "zn");
        JTextField fileField = Ui.placeholder(Ui.input(Ui.<JTextField>field(s, "IA")), "Ex.: carreira2026");
        JLabel counter = Ui.muted("0/15");
        JLabel preview = Ui.size(Ui.muted("O arquivo será gravado na pasta sav/."), Theme.CAPTION, false);

        Ui.typed(fileField, () -> {
            String txt = fileField.getText();
            counter.setText(txt.length() + "/15");
            Ui.color(counter, txt.length() > 15 ? Theme.DANGER : Theme.MUTED);
            preview.setText(txt.isEmpty() ? "O arquivo será gravado na pasta sav/." : "Arquivo: sav/" + txt + ".s22");
        });

        JButton cancel = Ui.quiet(new JButton(), "Cancelar", null);
        cancel.addActionListener(ev -> Shell.dispose(dialog));

        v.card("Salvar carreira", 480)
            .subtitle("Escolha um nome de arquivo com até 15 caracteres.")
            .close(() -> Shell.dispose(dialog)).enter(saveBtn).focus(fileField)
            .body(Ui.col(10, Ui.labeled("Nome do arquivo", counter, fileField), preview))
            .footer(cancel, Ui.primary(saveBtn, "Salvar", "save"));
    }

    // ------------------------------------------------------------------ shared helpers

    private static Icon dotIcon(Color tone, int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component comp, Graphics g, int x, int y) {
                Graphics2D g2 = Icons.smooth(g);
                g2.setColor(tone);
                g2.fill(new Ellipse2D.Double(x, y, size, size));
                g2.dispose();
            }
        };
    }
}
