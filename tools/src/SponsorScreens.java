package mods;

import best.ah;
import java.awt.*;
import javax.swing.*;

/** The sponsor of the club, a page that only exists in the mod. */
final class SponsorScreens {
    private SponsorScreens() {}

    /** Called for every new main screen: a new season pays the running contract. */
    static void settle() { JComponent career = Shell.career(); if (career != null) { Sponsorship.settle(Ui.field(career, "zu"), c.a.SR.H()); Ui.call(career, "qx"); } }

    /** Opened by the navigation bar. */
    static void open() {
        JComponent career = Shell.career();
        if (career == null) return;
        ah club = Ui.field(career, "zu"); settle(); JPanel page = Ui.panel(new BorderLayout()); fill(page, club, c.a.SR.H());
        View v = new View(null); v.page("Patrocínio").subtitle("Temporada " + Game.year(c.a.SR.H())).close(() -> Shell.close(v)).body(page);
        Shell.open(v); Ui.call(career, "qx");
    }
    private static void fill(JPanel page, ah club, int year) {
        Sponsorship.Contract contract = Sponsorship.contract(club); boolean active = contract != null && contract.active(year);
        JPanel cards = Ui.grid(active ? contract.seasons : 3, 16, 16);
        if (active) for (int y = contract.last() - contract.seasons + 1; y <= contract.last(); y++) cards.add(payment(y, contract));
        else for (Sponsorship.Offer o : Sponsorship.offers(club, year)) cards.add(offer(o, () -> {
            if (Shell.ask("Assinar com " + o.brand + "?", "O contrato vale por " + seasons(o.seasons) + " e paga " + Game.money(o.yearly) + " em cada uma. Até o fim dele o clube não pode trocar de patrocinador.", "handshake", Theme.ACCENT, "Assinar", "Voltar") != 0) return;
            Sponsorship.sign(club, o, year); fill(page, club, year);
        }));
        JPanel words = Ui.col(6, Ui.size(Ui.title(active ? contract.brand + " patrocina o " + club.getNome() : "A camisa do " + club.getNome() + " está sem patrocinador"), Theme.NUMBER, true),
            Ui.color(Ui.paragraph(active ? Game.money(contract.yearly) + " por temporada, até o fim de " + Game.year(contract.last()) + ". Novas propostas chegam quando o contrato terminar." : "Escolha uma das propostas desta temporada. O primeiro pagamento entra no caixa na hora e os outros, no começo de cada temporada.").hint(620), Theme.TEXT));
        JPanel cash = Ui.stat("Caixa do clube", Ui.size(Ui.heading(Game.money(club.kb())), Theme.SECTION, true));
        JPanel photo = Ui.stage("vestiario", "bottom", new BorderLayout()); photo.add(Ui.pad(Ui.row(24, Ui.align(new JLabel(Game.crest(club, 72)), "end"), Ui.grow(Ui.align(words, "end")), Ui.align(cash, "end")), 24, 28, 24, 28), BorderLayout.SOUTH);
        Ui.Card frame = new Ui.Card(new BorderLayout()); frame.add(photo);
        page.removeAll(); page.add(Ui.col(16, Ui.grow(frame), cards)); page.revalidate(); page.repaint();
    }
    private static JComponent offer(Sponsorship.Offer o, Runnable sign) {
        return Ui.card(14, Ui.row(8, Ui.icon(Ui.size(Ui.heading(o.brand), Theme.SECTION, true), "handshake", 20)), Ui.col(2, Ui.size(Ui.heading(Game.money(o.yearly)), Theme.TITLE, true), Ui.muted("por temporada")), Ui.line(),
            Ui.pair("Duração", Ui.strong(seasons(o.seasons))), Ui.pair("Total do contrato", Ui.strong(Game.money(o.yearly * o.seasons))), Ui.button("Assinar com " + o.brand, "pencil", sign));
    }
    private static JComponent payment(int year, Sponsorship.Contract c) {
        boolean paid = year <= c.paid;
        return Ui.card(10, Ui.row(8, Ui.grow(Ui.heading("Temporada " + Game.year(year))), Ui.chip(paid ? "Recebido" : "A receber", paid ? Theme.ACCENT : Theme.MUTED)), Ui.size(Ui.heading(Game.money(c.yearly)), Theme.TITLE, true), Ui.muted(paid ? "Já está no caixa do clube" : "Entra no caixa no começo de " + Game.year(year)));
    }
    private static String seasons(int n) { return n == 1 ? "1 temporada" : n + " temporadas"; }
}
