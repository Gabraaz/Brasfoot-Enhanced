package mods;

import best.ah;
import java.util.HashSet;
import java.util.Set;
import static mods.Fixtures.*;

/** The sponsor belongs to one save and one club, and pays once in each season. */
public final class SponsorshipTest {
    private static Object scenario() {
        startGame("carreira-antiga"); ah club = club(139, true, 10000);
        Sponsorship.Offer[] offers = Sponsorship.offers(club, 1); Set<String> brands = new HashSet<>(); for (Sponsorship.Offer o : offers) { brands.add(o.brand); check(o.yearly > 0 && o.seasons >= 1 && o.seasons <= 2, "Offers of one or two seasons"); }
        check(brands.size() == 3, "Three different brands"); check(Sponsorship.contract(club) == null, "A club starts without a sponsor");
        Sponsorship.sign(club, new Sponsorship.Offer("Spotify", 1000, 2), 1);
        check(club.kb() == 11000, "The first payment comes with the signature");
        check(Sponsorship.contract(club).active(1) && Sponsorship.contract(club).last() == 2, "Two seasons");
        c.a.SR.bs().setI("Outra partida - 2ª rodada"); check(Sponsorship.contract(club) != null, "The contract does not depend on the next match");
        Sponsorship.settle(club, 1); check(club.kb() == 11000, "No second payment in the same season");
        c.a.SR.bs().setTc("carreira-nova"); check(Sponsorship.contract(club(139, true, 0)) == null, "Another save with the same club has no sponsor");
        c.a.SR.bs().setTc("carreira-antiga"); Sponsorship.settle(club, 2); Sponsorship.settle(club, 2);
        check(club.kb() == 12000 && Sponsorship.contract(club).active(2), "One payment in the next season");
        check(!Sponsorship.contract(club).active(3), "And then the contract ends");
        check(Sponsorship.Contract.parse("Betano|550243|2|1|1").encode().equals("Betano|550243|2|1|1") && Sponsorship.Contract.parse("linha|estragada") == null, "Contracts of older versions are still read");
        return null;
    }
    public static void main(String[] args) throws Exception {
        System.setProperty("user.dir", java.nio.file.Files.createTempDirectory("brasfoot-sponsorship-").toString());
        run("Patrocínio: assinatura, pagamento anual e separação entre carreiras.", SponsorshipTest::scenario);
    }
}
