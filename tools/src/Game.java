package mods;

import java.util.*;
import javax.swing.*;

/** What every screen asks Brasfoot: crests, flags and amounts, and how players and clubs are presented. */
public final class Game {
    private static final Map<List<Object>, Icon> PICTURES = new HashMap<>();
    private Game() {}

    /** Crest of a club, or flag of a national team, in a square of this size. */
    public static Icon crest(best.ah club, int size) {
        if (club == null) return blank(size);
        ImageIcon whole = club.K(true);
        return whole == null ? blank(size) : fitted(whole, size);
    }
    public static Icon flag(int country, int size) {
        String file = size <= 20 ? "/aflags/" + country + ".png" : "/aflagslarge/flag_" + country + ".png";
        return PICTURES.computeIfAbsent(Arrays.asList(file, size), k -> { java.net.URL url = Game.class.getResource(file); return url == null ? blank(size) : Ui.fit(new ImageIcon(url), size); });
    }
    private static Icon fitted(ImageIcon whole, int size) {
        if (PICTURES.size() > 4000) PICTURES.clear();
        return PICTURES.computeIfAbsent(Arrays.asList(whole, size), k -> Ui.fit(whole, size));
    }
    /** An invisible square, which keeps the texts aligned when there is no picture. */
    public static Icon blank(int size) {
        return new Icon() { public int getIconWidth() { return size; } public int getIconHeight() { return size; } public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {} };
    }

    /** Who a card is about: flag, name, position, side and age, with the strength at the right end. */
    public static JPanel player(best.F f) {
        JLabel name = Ui.size(Ui.heading(f.getNome()), Theme.HEADING, true), force = Ui.color(Ui.size(Ui.heading(String.valueOf(f.fi())), Theme.SECTION, true), Theme.ACCENT);
        name.setIcon(flag(f.getPais(), 22)); name.setIconTextGap(8); force.setToolTipText("Força");
        return Ui.col(3, Ui.row(10, Ui.grow(name), force), Ui.muted(about(f)));
    }
    /** "Goleiro, lado esquerdo, 37 anos" */
    public static String about(best.F f) { return best.aq.rH[f.getPosicao()] + ", lado " + best.aq.rL[f.getLado()].toLowerCase(Locale.ROOT) + ", " + f.getIdade() + " anos"; }
    /** The seven skills of a player, or nothing in the careers that only use the strength. */
    public static JPanel skills(best.F f) {
        if (!c.a.SR.isHabilidadeIndividual()) return null;
        String[] names = { "Gol", "Desarme", "Armação", "Finalização", "Velocidade", "Técnica", "Passe" }; int[] values = { f.gK(), f.gN(), f.gO(), f.gP(), f.gJ(), f.gL(), f.gM() };
        JPanel all = Ui.grid(4, 16, 10); for (int i = 0; i < names.length; i++) all.add(Ui.stat(names[i], Ui.strong(String.valueOf(values[i]))));
        return all;
    }
    /** Crest and name of a club, with one line about it or none. */
    public static JPanel club(best.ah club, int size, String note) {
        return Ui.row(12, new JLabel(crest(club, size)), Ui.grow(Ui.col(2, Ui.size(Ui.heading(club == null ? "-" : club.getNome()), size >= 48 ? Theme.SECTION : Theme.HEADING, true), note == null ? null : Ui.muted(note))));
    }
    /** Two clubs face to face around a score, a date or a choice, which stays in the exact middle. */
    public static JPanel duel(best.ah home, JComponent middle, best.ah away, int size) { return Ui.row(16, Ui.grow(Ui.width(side(home, size), 0)), middle, Ui.grow(Ui.width(side(away, size), 0))); }
    private static JPanel side(best.ah club, int size) { return Ui.col(8, Ui.center(new JLabel(crest(club, size))), Ui.center(Ui.size(Ui.heading(club == null ? "-" : club.getNome()), Theme.HEADING, true))); }

    /** Calendar year of a season, which Brasfoot numbers from 1. */
    public static int year(int season) { return c.a.SR.bb().get(Calendar.YEAR) + season - c.a.SR.H(); }
    /** "9 milhões 714 mil" */
    public static String money(long amount) { return best.C.c(amount); }
    /** "9.7M" */
    public static String shortMoney(long amount) { return best.C.a(amount, 0); }
}
