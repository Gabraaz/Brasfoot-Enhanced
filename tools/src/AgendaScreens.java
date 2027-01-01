package mods;

import javax.swing.*;

/** Calendar, friendlies and the job center. */
final class AgendaScreens {
    private AgendaScreens() {}
    static void register() {
        Screens.add("a.L", (s, v) -> v.page("Calendário").close(Ui.<JButton>field(s, "vm")).actions(Ui.input(Ui.<JComboBox<?>>field(s, "va"))).body(Ui.sheet(Ui.table(Ui.field(s, "ut"), Ui.field(s, "vN")))));
        Screens.add("a.h", (s, v) -> v.page("Amistosos").close(Ui.<JButton>field(s, "uo")).body(Ui.card(12, Ui.text("teste"), Ui.input(Ui.<JComboBox<?>>field(s, "up")), Ui.input(Ui.<JComboBox<?>>field(s, "uq")), Ui.primary(Ui.<JButton>field(s, "ud"), "Marcar", "check"))));
    }
}
