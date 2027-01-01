package mods;

import java.util.*;
import javax.swing.*;

/** What every screen asks Brasfoot: crests, flags and amounts. */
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

    /** "9 milhões 714 mil" */
    public static String money(long amount) { return best.C.c(amount); }
    /** "9.7M" */
    public static String shortMoney(long amount) { return best.C.a(amount, 0); }
}
