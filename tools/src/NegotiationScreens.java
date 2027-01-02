package mods;

import best.F;
import best.ah;
import java.awt.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.event.ChangeListener;
import static mods.NegotiationRules.*;

/** The negotiation of a transfer: first the two clubs, then the player. What is accepted is decided by {@link NegotiationRules}. */
final class NegotiationScreens {
    private static final int[] DAYS = { 180, 365, 730, 1095 };
    private static final String[] TERMS = { "6 meses", "1 ano", "2 anos", "3 anos" };
    private NegotiationScreens() {}
    static void register() { Screens.add("a.jm", NegotiationScreens::received); }

    /** Your offer for a player of another club. Returns when it is closed. */
    static void open(F player, ah buyer) { View v = new View(null); new Deal(v, player, buyer, 0, null, () -> Shell.close(v)); Shell.open(v); }

    /** Another club wants one of your players. */
    private static void received(JComponent s, View v) {
        F player = Ui.field(s, "uz"); ah buyer = Ui.field(s, "Nu"); JButton yes = Ui.field(s, "vb"), no = Ui.field(s, "vc");
        if (!Ui.<Boolean>field(s, "Nx")) { new Deal(v, player, buyer, Ui.<Integer>field(s, "Nw"), s, () -> Ui.click(no)); return; }
        int[] year = player.gw();
        v.card("Pedido de empréstimo", 560).close(no).body(Ui.col(16, Game.club(buyer, 44, "Quer este jogador emprestado"), Ui.line(), Game.player(player), Game.skills(player),
            Ui.grid(4, 16, 0, fact("Jogos", String.valueOf(year[0])), fact("Gols", String.valueOf(year[1])), fact("Valor do passe", Game.shortMoney(player.fk())), fact("Salário", Game.shortMoney(player.fj())))))
            .footer(Ui.secondary(no, "Recusar", null), Ui.primary(yes, "Emprestar", null));
    }
    private static JPanel fact(String name, String value) { return Ui.stat(name, Ui.strong(value)); }

    static final class Deal {
        final View view; final F player; final ah buyer, seller; final boolean incoming; final Object host; final Runnable leave;
        final Context ctx; final long[] record; final double variation; final int minimum, floor, maximum;
        final JSpinner offer, wage; final JButton send = new JButton(), accept = new JButton(), close = new JButton(), match = Ui.quiet(new JButton(), "Igualar", null);
        JPanel quick = Ui.row(4); final JPanel form = Ui.panel(new BorderLayout()), talk = Ui.col(10); final JLabel round = Ui.muted(""), warning = Ui.color(Ui.text(" "), Theme.DANGER), mood = Ui.strong("");
        final JProgressBar interest = Ui.meter(new JProgressBar(0, 100));
        int rounds, wageRounds, agreed, counter, lastOffer, lastDemand, buyerOffer, term = 1; boolean started, finished, contract;

        Deal(View v, F p, ah b, int received, Object h, Runnable leave) {
            view = v; player = p; buyer = b; seller = p.fg(); incoming = h != null; host = h; this.leave = leave; ctx = TransferNegotiation.context(p, b);
            record = TransferNegotiation.state(p, seller, buyer); variation = new Random(record[1]).nextDouble() * .06 - .03;
            minimum = sellerMinimum(ctx, variation); floor = sellerFloor(ctx, minimum); maximum = Math.max(buyerMaximum(ctx, variation), (int) Math.min(Math.max(0, b.kb()), received));
            offer = amount(Math.max(1, incoming ? received : ctx.listed ? ctx.asking : ctx.market), Integer.MAX_VALUE - 1000); wage = amount(Math.min(100000000, ctx.salary), 100000000);
            counter = incoming ? received : ctx.listed ? ctx.asking : 0; buyerOffer = incoming ? received : 0;
            ChangeListener typed = e -> { ready(); interest(); }; offer.addChangeListener(typed); wage.addChangeListener(typed);
            Ui.quiet(close, incoming ? "Recusar" : "Desistir", null); Ui.secondary(accept, "Aceitar", null); Ui.primary(send, incoming ? "Enviar contraproposta" : "Enviar proposta", "send");
            send.addActionListener(e -> safely(this::submit)); accept.addActionListener(e -> safely(this::accept)); close.addActionListener(e -> leave());
            match.addActionListener(e -> (contract ? wage : offer).setValue(counter));
            JPanel who = Ui.row(28, Ui.grow(Game.player(player)), fact("Valor do passe", Game.shortMoney(ctx.market)), fact("Salário", Game.shortMoney(ctx.salary)), fact("Contrato", time(ctx.contractDays)));
            Ui.Card chat = new Ui.Card(new BorderLayout()); chat.color(Theme.BG);
            chat.add(Ui.pad(Ui.row(12, Ui.grow(Ui.strong("Conversa")), round), 12, 16, 10, 16), BorderLayout.NORTH); chat.add(Ui.scrollColumn(Ui.pad(talk, 2, 16, 16, 16)));
            v.card(incoming ? "Proposta recebida" : "Negociação", 900).close(this::leave).enter(send).body(Ui.col(16, who, Ui.line(), Ui.row(24, Ui.width(Ui.align(form, "fill"), 340), Ui.height(Ui.grow(chat), 330)))).footer(close, accept, send);
            clubs(); interest(); ready();
            if (record[0] > TransferNegotiation.day()) { stop(); long days = record[0] - TransferNegotiation.day(); say(incoming ? buyer : seller, "Vocês já conversaram sobre este jogador. A próxima conversa só pode acontecer em " + days + (days == 1 ? " dia" : " dias") + " do jogo.", null); }
            else if (incoming) say(buyer, "Oferece " + Game.money(received) + " por " + player.getNome() + ".", null);
            else if (ctx.listed) say(seller, player.getNome() + " está à venda por " + Game.money(counter) + ".", null);
            else say(seller, "Aguarda a sua proposta por " + player.getNome() + ".", null);
        }
        private static JSpinner amount(int value, int top) { JSpinner s = Ui.input(new JSpinner(new SpinnerNumberModel(value, 1, top, 1000))); ((JSpinner.DefaultEditor) s.getEditor()).getTextField().setHorizontalAlignment(JTextField.RIGHT); return s; }

        // ---------------------------------------------------------------- what is on the left

        private void clubs() {
            JLabel cash = Ui.strong(""), after = Ui.strong("");
            ChangeListener sum = e -> { long left = incoming ? seller.kb() + number(offer) : buyer.kb() - number(offer); after.setText(Game.money(left)); Ui.color(after, left < 0 ? Theme.DANGER : Theme.TEXT); };
            cash.setText(Game.money(incoming ? seller.kb() : buyer.kb())); offer.addChangeListener(sum); sum.stateChanged(null);
            boolean fixed = ctx.listed && !incoming; send.setVisible(!fixed); accept.setVisible(counter > 0);
            if (fixed) { Ui.primary(accept, "Comprar por " + Game.money(counter), null); view.enter(accept); } else if (counter > 0) accept.setText("Aceitar " + Game.money(counter));
            show(Ui.col(12, step(incoming ? null : "Etapa 1 de 2", incoming ? "Acordo entre os clubes" : "Acordo com o clube"),
                fixed ? Ui.stat("Preço pedido", Ui.size(Ui.heading(Game.money(counter)), Theme.SECTION, true)) : field(incoming ? "Sua contraproposta" : "Sua proposta", offer, incoming ? new int[] { 5, 10, 20 } : new int[] { -10, 5, 10 }),
                Ui.pair(incoming ? "Seu caixa hoje" : "Seu caixa", cash), Ui.pair(incoming ? "Depois da venda" : "Depois da compra", after), warning, Ui.grow(Ui.space(1, 1)), feeling()));
        }
        private void player() {
            view.enter(send); Ui.primary(send, "Propor contrato", "send"); Ui.secondary(accept, "Aceitar", null); send.setVisible(true); accept.setVisible(false);
            show(Ui.col(12, step("Etapa 2 de 2", "Contrato com o jogador"), field("Salário oferecido", wage, new int[] { 5, 10, 25 }), Ui.labeled("Duração do contrato", Ui.choices(term, i -> term = i, TERMS)),
                Ui.pair("Salário atual", Ui.strong(Game.money(ctx.salary))), warning, Ui.grow(Ui.space(1, 1)), feeling()));
            ((JSpinner.DefaultEditor) wage.getEditor()).getTextField().requestFocusInWindow();
        }
        private void result(String title, boolean good, JComponent... lines) {
            JPanel all = Ui.col(12, Ui.row(10, new JLabel(Icons.of(good ? "circle-check" : "circle-x", 26, good ? Theme.ACCENT : Theme.DANGER)), Ui.grow(Ui.heading(title))));
            for (JComponent l : lines) all.add(l);
            show(all);
        }
        private static JPanel step(String number, String name) { return Ui.col(2, number == null ? null : Ui.size(Ui.muted(number), Theme.CAPTION, false), Ui.heading(name)); }
        /** The amount, the same amount in words and shortcuts that only fill the field. */
        private JPanel field(String name, JSpinner input, int[] percents) {
            JLabel words = Ui.muted(""); ChangeListener read = e -> words.setText(Game.money(number(input))); input.addChangeListener(read); read.stateChanged(null);
            quick = Ui.row(6); int top = ((Number) ((SpinnerNumberModel) input.getModel()).getMaximum()).intValue();
            for (int n : percents) { String label = (n > 0 ? "+" : "") + n + "%"; quick.add(Ui.preset(label, () -> input.setValue((int) Math.max(1, Math.min(top, Math.round(number(input) * (1 + n / 100.0))))))); }
            quick.add(Ui.fill()); quick.add(Ui.compact(match)); match.setToolTipText("Usar o valor que o outro lado pediu"); match.setEnabled(counter > 0 && !ctx.listed);
            return Ui.col(6, Ui.labeled(name, words, input), quick);
        }
        private JPanel feeling() { return Ui.col(8, Ui.pair(incoming ? "Vontade de sair" : "Vontade de vir", mood), interest); }
        private void show(JComponent content) { form.removeAll(); form.add(content); form.revalidate(); form.repaint(); }

        private void say(ah who, String text, Color tone) { say(Game.crest(who, 26), who == (incoming ? seller : buyer), text, tone); }
        private void say(Icon face, boolean mine, String text, Color tone) {
            Ui.Card bubble = new Ui.Card(new BorderLayout()); bubble.color(mine ? Theme.SELECTED : Theme.RAISED); bubble.add(Ui.pad(Ui.color(Ui.paragraph(text).hint(300), tone == null ? Theme.TEXT : tone), 9, 13, 10, 13));
            JLabel crest = Ui.align(new JLabel(face), "start");
            talk.add(mine ? Ui.row(10, Ui.space(40, 1), Ui.grow(bubble), crest) : Ui.row(10, crest, Ui.grow(bubble), Ui.space(40, 1)));
            talk.revalidate(); SwingUtilities.invokeLater(() -> talk.scrollRectToVisible(new Rectangle(0, talk.getHeight() - 1, 1, 1)));
        }
        private void count(int n) { round.setText("Rodada " + n + " de " + MAX_ROUNDS); }
        private void interest() { double value = NegotiationRules.interest(ctx, number(wage), variation * 100); mood.setText(interestLabel(value)); interest.setValue((int) value); interest.setForeground(value >= 60 ? Theme.ACCENT : value >= 35 ? Theme.WARNING : Theme.DANGER); }
        private static int number(JSpinner s) { return ((Number) s.getValue()).intValue(); }
        private static String time(int days) { if (days <= 0) return "Encerrado"; if (days < 60) return days + (days == 1 ? " dia" : " dias"); int months = Math.round(days / 30.4f), years = months / 12; months %= 12; return (years == 0 ? "" : years + (years == 1 ? " ano" : " anos") + (months == 0 ? "" : " e ")) + (months == 0 ? "" : months + (months == 1 ? " mês" : " meses")); }

        // ---------------------------------------------------------------- the conversation

        private void safely(Runnable action) { try { action.run(); } catch (RuntimeException e) { stop(); warning.setText("Algo deu errado na negociação."); Screens.report("negociação", e); } }
        private int read(JSpinner input) { try { input.commitEdit(); } catch (java.text.ParseException e) { warning.setText("Digite um valor válido."); return -1; } return number(input); }
        private void stop() { finished = true; send.setVisible(false); accept.setVisible(false); offer.setEnabled(false); wage.setEnabled(false); for (Component c : quick.getComponents()) c.setEnabled(false); Ui.primary(close, "Fechar", null); view.enter(close); }
        private void begin() { if (!started) { started = true; remember(); } }
        private void remember() { record[0] = TransferNegotiation.day() + COOLDOWN_DAYS; TransferNegotiation.saveState(player, seller, buyer, record); }
        /** Refusing an offer, or leaving in the middle of a conversation, also counts as a negotiation. */
        private void leave() { if (!finished && (incoming || started)) { started = finished = true; remember(); } leave.run(); }

        private boolean valid() {
            if (finished || !started && record[0] > TransferNegotiation.day()) return false;
            if (player.fg() != seller || !seller.kc().contains(player) || buyer.kc().contains(player)) { reject(seller, "O jogador já mudou de clube."); return false; }
            return ready();
        }
        /** A full squad does not end the conversation: it can go on when there is room, without the pause between two negotiations. */
        private boolean ready() {
            boolean full = buyer.lh(); send.setEnabled(!full || incoming); accept.setEnabled(!full);
            warning.setText(!full ? " " : incoming ? buyer.getNome() + " está com o elenco cheio." : "Seu elenco está cheio: 35 jogadores."); return !full;
        }
        private void reject(ah who, String text) { begin(); stop(); say(who, text, Theme.DANGER); result("Sem acordo", false, Ui.paragraph("Uma nova conversa sobre este jogador só depois de " + COOLDOWN_DAYS + " dias do jogo.")); }

        private void submit() {
            if (!valid()) return;
            if (contract) { salary(); return; }
            int amount = read(offer); if (amount < 0) return;
            if (!incoming && amount > buyer.kb()) { warning.setText("Seu caixa não cobre esta proposta."); return; }
            begin(); count(++rounds); say(incoming ? seller : buyer, (incoming ? "Você pediu " : "Você ofereceu ") + Game.money(amount) + ".", null);
            Decision decision = incoming ? buyerRound(amount, lastDemand, buyerOffer, maximum, rounds, variation) : sellerRound(amount, lastOffer, counter > 0 ? counter : minimum, floor, rounds, variation);
            if (decision == Decision.REJECT) { reject(incoming ? buyer : seller, "Encerrou a negociação sem acordo."); return; }
            if (decision == Decision.ACCEPT) { agreement(amount); return; }
            if (incoming) { counter = buyerOffer = nextBuyerOffer(amount, lastDemand, buyerOffer, maximum, rounds, variation); lastDemand = amount; }
            else { counter = nextSellerAsk(amount, lastOffer, counter > 0 ? counter : minimum, floor, rounds, variation); lastOffer = amount; }
            accept.setVisible(true); accept.setText("Aceitar " + Game.money(counter)); match.setEnabled(true);
            say(incoming ? buyer : seller, (incoming ? "Aceita pagar " : "Pede ") + Game.money(counter) + "." + (rounds == MAX_ROUNDS - 1 ? " É a última rodada." : ""), null);
        }
        private void accept() {
            if (!valid() || counter <= 0) return;
            begin(); if (contract) { wage.setValue(Math.min(100000000, counter)); salary(); } else agreement(counter);
        }
        private void agreement(int price) {
            if (price > buyer.kb()) { reject(buyer, incoming ? "Não tem dinheiro para pagar esse valor." : "Seu caixa não cobre esse valor."); return; }
            // The other club may belong to another person playing this career.
            if (Boolean.TRUE.equals(seller.jZ()) && !incoming && Shell.ask("Acordo entre clubes", seller.getNome() + ": aceitar " + Game.money(price) + " por " + player.getNome() + "?", "handshake", Theme.ACCENT, "Aceitar", "Recusar") != 0) { reject(seller, "Recusou a proposta."); return; }
            agreed = price; double level = NegotiationRules.interest(ctx, ctx.salary, variation * 100); say(incoming ? buyer : seller, "Acordo fechado por " + Game.money(price) + ".", Theme.ACCENT);
            if (level < 15) { turnDown(incoming ? "Não quer jogar no " + buyer.getNome() + "." : "Não quer jogar no seu clube."); return; }
            if (incoming) { int salary = salaryMinimum(ctx, level); if (NegotiationRules.interest(ctx, salary, variation * 100) < 35) turnDown("Recusou o contrato do " + buyer.getNome() + "."); else complete(salary, 365); return; }
            contract = true; counter = 0; count(1); player();
        }
        private Icon face() { return Game.flag(player.getPais(), 26); }
        private void turnDown(String text) { begin(); stop(); say(face(), false, player.getNome() + ": " + text, Theme.DANGER); result("Sem acordo com o jogador", false, Ui.paragraph("Uma nova conversa sobre este jogador só depois de " + COOLDOWN_DAYS + " dias do jogo.")); }
        private void salary() {
            int amount = read(wage); if (amount < 0) return;
            int days = DAYS[term], wanted = salaryMinimum(ctx, NegotiationRules.interest(ctx, ctx.salary, variation * 100)); count(++wageRounds);
            if (ctx.age >= 34 && days > 365) wanted = money(wanted * 1.15);
            say(buyer, "Você ofereceu salário de " + Game.money(amount) + " por " + TERMS[term] + ".", null);
            if (amount >= wanted && NegotiationRules.interest(ctx, amount, variation * 100) >= 35) { complete(amount, days); return; }
            if (wageRounds >= MAX_ROUNDS) { turnDown("Encerrou a conversa sobre o salário."); return; }
            counter = money(Math.max(wanted, amount * 1.1)); if (NegotiationRules.interest(ctx, counter, variation * 100) < 35) counter = money(Math.max(counter, ctx.salary * 1.6));
            say(face(), false, player.getNome() + ": pede " + Game.money(counter) + " por " + TERMS[term] + ".", null);
            accept.setVisible(true); accept.setText("Aceitar " + Game.money(counter)); match.setEnabled(true);
        }
        private void complete(int salary, int days) {
            if (!valid()) return;
            if (agreed <= 0 || agreed > buyer.kb()) { reject(buyer, "Não há dinheiro para concluir a compra."); return; }
            player.a(buyer, agreed, false, false, false);
            // Brasfoot only moves the money of the clubs of the people who play; the other ones are settled here, once.
            if (!Boolean.TRUE.equals(buyer.jZ())) buyer.w(agreed, 1);
            if (!Boolean.TRUE.equals(seller.jZ())) seller.v(agreed, 1);
            player.ae(salary); player.a((long) days, true); best.l.l(true);
            if (host != null) TransferNegotiation.field(host, "Nv", true);
            stop(); say(face(), false, player.getNome() + (incoming ? " se despede do clube." : " aceitou o contrato."), Theme.ACCENT);
            result(incoming ? "Venda concluída" : "Contratação concluída", true, Ui.paragraph(player.getNome() + " agora joga no " + buyer.getNome() + "."), Ui.pair("Valor", Ui.strong(Game.money(agreed))), Ui.pair("Salário", Ui.strong(Game.money(salary))), Ui.pair("Contrato", Ui.strong(time(days))), Ui.pair("Seu caixa", Ui.strong(Game.money((incoming ? seller : buyer).kb()))));
        }
    }
}
