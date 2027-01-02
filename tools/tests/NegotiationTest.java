package mods;

import best.F;
import best.ah;
import java.io.*;
import static mods.Fixtures.*;

/** A transfer over the real classes of the career: who pays, who receives, who owns the player and what is remembered afterwards. */
public final class NegotiationTest {
    /** Stands for the screen of a received offer, which learns here whether the player was sold. */
    public static final class Offer { boolean Nv; }
    private static NegotiationScreens.Deal deal(F player, ah buyer, int received, Object host) { return new NegotiationScreens.Deal(new View(null), player, buyer, received, host, () -> {}); }

    private static Object scenario() throws Exception {
        startGame("negociacao");
        for (String name : new String[] { "a.iA", "a.cz", "a.jm", "best.F", "best.ah" }) Class.forName(name);
        ah seller = club(1, false, 100000000), buyer = club(2, true, 100000000); F player = player(seller);

        NegotiationScreens.Deal buy = deal(player, buyer, 0, null);
        buy.offer.setValue(buy.minimum); buy.send.doClick(0);
        check(buy.contract && player.fg() == seller && buyer.kb() == 100000000, "The agreement between the clubs only opens the talk about the contract");
        buy.wage.setValue(300000); buy.term = 2; buy.send.doClick(0);
        check(player.fg() == buyer && !seller.kc().contains(player) && buyer.kc().contains(player), "The player changes clubs");
        check(buyer.kb() == 100000000L - buy.agreed && seller.kb() == 100000000L + buy.agreed, "One debit and one credit");
        check(player.fj() == 300000 && player.fR() >= 729 && player.fR() <= 730, "Salary and length of the contract");
        long cash = buyer.kb(); buy.send.doClick(0); buy.accept.doClick(0); buy.close.doClick(0);
        check(cash == buyer.kb() && c.a.SR.bo().size() == 1, "Nothing is paid or recorded twice");

        F wanted = player(seller); NegotiationScreens.Deal low = deal(wanted, buyer, 0, null); low.offer.setValue(1);
        for (int i = 0; i < 4 && !low.finished; i++) low.send.doClick(0);
        check(low.finished && wanted.fg() == seller, "Offers far too low end the conversation");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(wanted); }
        F loaded; try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) { loaded = (F) in.readObject(); }
        check(TransferNegotiation.state(loaded, seller, buyer)[0] > TransferNegotiation.day(), "The pause survives saving and loading");
        check(deal(wanted, buyer, 0, null).finished, "Opening the window again does not skip the pause");
        c.a.SR.bb().add(java.util.Calendar.DAY_OF_MONTH, NegotiationRules.COOLDOWN_DAYS);
        check(!deal(wanted, buyer, 0, null).finished, "The pause ends in days of the game");

        ah full = club(4, true, 100000000); while (full.kc().size() < 34) player(full);
        F last = player(seller); NegotiationScreens.Deal room = deal(last, full, 0, null); check(room.send.isEnabled(), "A squad of 34 players still has room");
        player(full); room = deal(last, full, 0, null); room.send.doClick(0);
        check(!room.send.isEnabled() && !room.started && last.fg() == seller && TransferNegotiation.state(last, seller, full)[0] <= TransferNegotiation.day(), "A full squad stops the offer without using up the conversation");

        ah other = club(3, false, 100000000); F mine = player(buyer); Offer offer = new Offer(); NegotiationScreens.Deal sell = deal(mine, other, 5000000, offer);
        sell.offer.setValue(sell.maximum); sell.send.doClick(0); if (mine.fg() != other) sell.accept.doClick(0);
        check(mine.fg() == other && offer.Nv, "A received offer can be answered with another price");
        F kept = player(buyer); deal(kept, other, 5000000, new Offer()).close.doClick(0);
        check(kept.fg() == buyer && TransferNegotiation.state(kept, buyer, other)[0] > TransferNegotiation.day(), "Refusing keeps the player and counts as a conversation");
        return null;
    }
    public static void main(String[] args) throws Exception {
        System.setProperty("user.dir", java.nio.file.Files.createTempDirectory("brasfoot-negotiation-").toString());
        run("Negociação: compra, venda, pagamento único, contrato e pausa de 14 dias.", NegotiationTest::scenario);
    }
}
