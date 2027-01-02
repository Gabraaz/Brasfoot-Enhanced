package mods;

import best.F;
import best.ah;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import javax.swing.*;

/** A made-up career for the tests that do not open the whole game. */
final class Fixtures {
    private static int players;
    private Fixtures() {}
    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }

    static void startGame(String save) {
        Theme.install(); new best.M(true); c.a.SR = new best.f(); c.a.SR.k(1); c.a.SR.l(0); c.a.SR.R().add(new best.a()); c.a.SR.bs().setTc(save); c.a.SR.d(save);
    }
    static ah club(int id, boolean human, long cash) { ah c = new ah(); c.bX(id); c.k(human); c.e(cash); c.setReputacao(3); c.setNivel(3); c.setDivisao(1); TransferNegotiation.field(c, "mV", "Clube " + id); return c; }
    static F player(ah club) {
        F p = new F(); p.setNome("Jogador de teste"); p.setIdade(26); p.setPosicao(2); p.ad(60); p.ae(100000); p.af(5000000); p.ag(5000000);
        TransferNegotiation.field(p, "ei", ++players); TransferNegotiation.field(p, "ej", 0); p.n(club); p.a(365L, true); club.kc().add(p); return p;
    }
    /** The real main screen over two made-up clubs. */
    static JPanel career(JFrame frame) throws Exception {
        ah club = new ah(), rival = new ah(); best.al league = new best.al("Paulista"); best.I match = new best.I();
        for (ah team : new ah[] { club, rival }) { team.N(new ArrayList<Object>()); team.h(league); TransferNegotiation.field(team, "mV", "Clube"); }
        league.z(club); match.s(club); match.t(rival); TransferNegotiation.field(match, "fx", new f.A()); best.f.a(club, match);
        return new a.eg(frame);
    }
    /** Runs the scenario as the game would and ends the process: with a failure, the build stops. */
    static void run(String passed, Callable<?> scenario) throws Exception {
        Throwable[] error = { null };
        SwingUtilities.invokeAndWait(() -> { try { scenario.call(); } catch (Throwable t) { error[0] = t; } });
        if (error[0] != null) { error[0].printStackTrace(); System.exit(1); }
        System.out.println(passed); System.exit(0);
    }
}
