package mods;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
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
        return new Icon() { public int getIconWidth() { return size; } public int getIconHeight() { return size; } public void paintIcon(Component c, Graphics g, int x, int y) {} };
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

    /** One number of two clubs: its name between the values and two bars that grow from the middle. */
    public static JComponent versus(String name, int home, int away, String unit, String hint) {
        JComponent bars = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                int w = getWidth(), middle = w / 2, most = Math.max(1, Math.max(home, away)), room = middle - 3, left = room * home / most, right = room * away / most; String one = number(home) + unit, two = number(away) + unit;
                g.setFont(Theme.font(Theme.BODY, false)); g.setColor(Theme.MUTED); Ui.write(this, g, name, middle - g.getFontMetrics().stringWidth(name) / 2, 14);
                g.setFont(Theme.font(Theme.BODY, true)); g.setColor(Theme.TEXT); Ui.write(this, g, one, 0, 14); Ui.write(this, g, two, w - g.getFontMetrics().stringWidth(two), 14);
                Graphics2D ink = Icons.smooth(g); ink.setColor(Theme.LINE); ink.fillRoundRect(0, 21, room, 5, 5, 5); ink.fillRoundRect(middle + 3, 21, room, 5, 5, 5);
                ink.setColor(Theme.ACCENT); ink.fillRoundRect(room - left, 21, left, 5, 5, 5); ink.setColor(Theme.INFO); ink.fillRoundRect(middle + 3, 21, right, 5, 5, 5); ink.dispose();
            }
        };
        bars.setPreferredSize(new Dimension(220, 28)); bars.setMinimumSize(new Dimension(120, 28)); bars.setToolTipText(hint); return bars;
    }
    /** A pitch seen from above, with a goal at the top and the other at the bottom. */
    static void pitch(Graphics2D ink, int w, int h) {
        Shape before = ink.getClip(); ink.clip(new RoundRectangle2D.Double(0, 0, w, h, 12, 12)); ink.setColor(Theme.SELECTED); ink.fillRect(0, 0, w, h);
        ink.setColor(Theme.tint(Theme.BG, 50)); for (int i = 0; i < 10; i += 2) ink.fillRect(0, h * i / 10, w, h * (i + 1) / 10 - h * i / 10);
        int edge = Math.max(8, Math.min(w, h) / 34), box = w * 42 / 100, deep = h * 15 / 100, circle = Math.min(w, h) / 4; Stroke line = ink.getStroke(); ink.setColor(Theme.tint(Theme.TEXT, 50)); ink.setStroke(new BasicStroke(1.5f));
        ink.drawRect(edge, edge, w - 2 * edge, h - 2 * edge); ink.drawLine(edge, h / 2, w - edge, h / 2); ink.drawOval((w - circle) / 2, (h - circle) / 2, circle, circle);
        for (int y : new int[] { edge, h - edge - deep }) ink.drawRect((w - box) / 2, y, box, deep);
        for (int y : new int[] { edge, h - edge - deep * 2 / 5 }) ink.drawRect((w - box / 2) / 2, y, box / 2, deep * 2 / 5);
        ink.setStroke(line); ink.setClip(before);
    }

    /** "12.345" */
    static String number(long n) { return String.format(Locale.GERMANY, "%,d", n); }
    /** Calendar year of a season, which Brasfoot numbers from 1. */
    public static int year(int season) { return c.a.SR.iU() + season; }
    /** "9 milhões 714 mil". Brasfoot would write "1 mil" for 1.560, the salary of a junior. */
    public static String money(long amount) { return amount > 0 && amount < 10000 && amount % 1000 != 0 ? number(amount) : best.C.c(amount); }
    /** "9.7M" */
    public static String shortMoney(long amount) { return best.C.a(amount, 0); }
}
