package mods;

import java.awt.*;
import java.awt.geom.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.*;

/** Vector icons of the whole game. Brasfoot's own little pictures are swapped for them by file name; crests, flags and shirts stay. */
public final class Icons {
    private static final Map<String, Path2D> SHAPES = new HashMap<>();
    private static final Map<String, Icon> NATIVE = new ConcurrentHashMap<>();
    private static final Color YELLOW_CARD = new Color(0xf6c945), RED_CARD = new Color(0xf0554d), SILVER = new Color(0xc9d3d0);

    /**
     * Native file | icon | size | tone. The tone "-" follows the text color of the component. Names with "*" are not in
     * icons.txt: they are painted by the classes at the end of this file.
     */
    private static final String[] TABLE = {
        "aicons/ball.png|ball|18|-", "aicons/ballsel.png|*on|18|-", "aicons/balldesel.png|*off|18|-", "aicons/bolaouro.png|award|96|warning",
        "aicons/bolaouro_s2.png|award|24|warning", "aicons/bolaouro_s3.png|award|18|warning", "aicons/build.png|hammer|18|-", "aicons/captain.png|*letter C|18|-",
        "aicons/contract.png|file-pen-line|20|-", "aicons/contractd.png|file-pen-line|20|faint", "aicons/downarray.png|arrow-down|18|-", "aicons/uparray.png|arrow-up|18|-",
        "aicons/escanteiosicone.png|flag-triangle-right|16|accent", "aicons/escudo.png|shield|52|faint", "aicons/escudo2.png|shield|22|faint",
        "aicons/estadio_icon16.png|stadium|18|-", "aicons/estadio_iconSmall.png|stadium|18|-", "aicons/estrela.png|*star|15|warning", "aicons/estrelared.png|*star|15|danger",
        "aicons/exit.png|log-out|18|-", "aicons/falsonove.png|*letter 9|18|-", "aicons/greencheck.png|check|16|accent", "aicons/home.png|house|18|-",
        "aicons/ic_bola_verde.png|ball|18|accent", "aicons/ic_bola_vermelha.png|ball|18|danger", "aicons/ic_ligas.png|trophy|18|-", "aicons/ic_small_player.png|users|16|-",
        "aicons/ica1.png|*cards 1 0|18|-", "aicons/ica2.png|*cards 2 0|18|-", "aicons/ica3.png|*cards 3 0|18|-", "aicons/icv.png|*cards 0 1|18|-",
        "aicons/icon01.png|settings|22|-", "aicons/icon02.png|calendar-days|22|-", "aicons/icon03.png|dumbbell|22|-", "aicons/icon04.png|list-ordered|22|-", "aicons/icon05.png|stadium|22|-",
        "aicons/icon06.png|shield|22|-", "aicons/icon07.png|search|22|-", "aicons/icon08.png|user-cog|22|-", "aicons/icon09.png|sprout|22|-", "aicons/icon10.png|trophy|22|-",
        "aicons/icon11.png|chart-column|22|-", "aicons/icon12.png|arrow-left-right|22|-", "aicons/icon16.png|ball|20|-", "aicons/icon22.png|activity|20|-", "aicons/icon22small.png|activity|18|-",
        "aicons/iconG.png|user|18|-", "aicons/iconPub.png|users|18|-", "aicons/icon_search.png|search|16|-", "aicons/iconadd.png|plus|16|-", "aicons/iconchecked.png|circle-check|18|accent",
        "aicons/iconcoach16.png|circle-user|16|-", "aicons/iconcolorpicker.png|palette|20|-", "aicons/iconcor.png|palette|18|-", "aicons/icondel.png|trash-2|16|-", "aicons/iconed.png|pencil|16|-",
        "aicons/iconemprestados.png|repeat|20|-", "aicons/iconfire.png|door-open|18|-", "aicons/iconhistoria.png|history|22|-", "aicons/iconmoney2.png|banknote|18|-", "aicons/iconmoneys.png|wallet|18|-",
        "aicons/iconpreco2.png|tag|16|-", "aicons/iconretrospecto.png|chart-column|20|-", "aicons/iconsellall.png|list-checks|18|-", "aicons/iconsetup.png|settings|18|-", "aicons/icontusao.png|*injury|16|-",
        "aicons/ja.png|user-plus|18|-", "aicons/jd.png|user-x|18|-", "aicons/je.png|square-pen|18|-", "aicons/kicker.png|target|16|accent", "aicons/loadt.png|folder-open|18|-", "aicons/messageicon.png|mail|20|-",
        "aicons/n02.png|users|18|-", "aicons/n03.png|wallet|18|-", "aicons/n04.png|mail|18|-", "aicons/paisVazio.png|globe|18|faint",
        "aicons/player_shirt_graysmall.png|user|16|muted", "aicons/player_shirt_greensmall.png|user|16|accent", "aicons/player_shirt_green.png|user|20|-", "aicons/player_shirt_tot.png|users|20|-",
        "aicons/retire.png|hand|20|-", "aicons/retiredisabled.png|hand|20|faint", "aicons/save1.png|save|18|-", "aicons/sell1.png|tag|20|-", "aicons/sell1d.png|tag|20|faint",
        "aicons/sell2.png|undo-2|20|-", "aicons/sell2d.png|undo-2|20|faint", "aicons/tabel.png|list-ordered|22|-", "aicons/tactics.png|clipboard-list|18|-", "aicons/trgen.png|trophy|72|faint",
        "aicons/trofeu_s01.png|trophy|18|warning", "aicons/trsmall.png|trophy|44|warning", "aicons/worldflag.png|globe|18|-",
        "aeicons/arrowlfet.png|arrow-left|16|danger", "aeicons/arrowright.png|arrow-right|16|accent", "aeicons/eca.png|*cards 1 0|16|-", "aeicons/ecacv.png|*cards 1 1|16|-", "aeicons/ecv.png|*cards 0 1|16|-",
        "aeicons/ect.png|*injury|16|-", "aeicons/egol.png|ball|16|-", "aeicons/egolc.png|ball|16|danger", "aeicons/esubs.png|repeat|16|info", "aeicons/ic_art.png|boot|22|warning",
        "aeicons/ic_champion.png|trophy|22|warning", "aeicons/ic_vice.png|trophy|22|silver", "aeicons/r_ch.png|trophy|16|warning", "aeicons/r_vice.png|trophy|16|silver",
        "aeicons/r_desce.png|arrow-down|16|danger", "aeicons/r_sobe.png|arrow-up|16|accent", "aeicons/r_eli.png|x|16|danger", "aeicons/r_nulo.png|ellipsis|16|faint",
        "aiconsb/b0.png|*tab Nacional|0|-", "aiconsb/b0s.png|*tab Nacional|1|-", "aiconsb/b1.png|*tab Internacional|0|-", "aiconsb/b1s.png|*tab Internacional|1|-", "aiconsb/b2.png|*tab Estadual|0|-",
        "aiconsb/b2s.png|*tab Estadual|1|-", "aiconsb/b3.png|*tab Seleções|0|-", "aiconsb/b3s.png|*tab Seleções|1|-", "aiconsb/b4.png|*tab Regional|0|-", "aiconsb/b4s.png|*tab Regional|1|-",
        "aiconsb/nacionais_sel.png|*tab Nacionais|1|-", "aiconsb/inter_sel.png|*tab Internacionais|1|-", "aiconsb/estaduais_sel.png|*tab Estaduais|1|-", "aiconsb/selecoes_sel.png|*tab Seleções|1|-",
        "aiconsb/lefta.png|chevron-left|20|accent", "aiconsb/leftar.png|chevron-right|20|accent", "aiconsb/leftd.png|chevron-right|20|faint", "aiconsb/leftda.png|chevron-left|20|faint",
        "aiconsc/verde.png|*bar verde|0|-", "aiconsc/azul.png|*bar azul|0|-", "aiconsc/azul2.png|*bar ciano|0|-", "aiconsc/amarelo.png|*bar amarelo|0|-", "aiconsc/amarelo2.png|*bar creme|0|-",
        "aiconsc/verm.png|*bar vermelho|0|-", "aiconsc/rosa.png|*bar rosa|0|-", "aiconsc/cinza.png|*bar cinza|0|-", "aiconsc/branco.png|*bar cinza|0|-", "aiconsc/verdeamarelo.png|*bar amarelo verde|0|-",
        "aiconsc/verdeazul.png|*bar azul verde|0|-", "aiconsc/verdeazulclaro.png|*bar ciano verde|0|-", "aiconsc/vermamarelo.png|*bar amarelo vermelho|0|-", "aiconsc/vermazul.png|*bar azul vermelho|0|-",
        "aiconsc/vermazulclaro.png|*bar ciano vermelho|0|-",
        "aiconsj/e1.png|*stars 2|0|-", "aiconsj/e15.png|*stars 3|0|-", "aiconsj/e2.png|*stars 4|0|-", "aiconsj/e25.png|*stars 5|0|-", "aiconsj/e3.png|*stars 6|0|-", "aiconsj/e35.png|*stars 7|0|-",
        "aiconsj/e4.png|*stars 8|0|-", "aiconsj/e45.png|*stars 9|0|-", "aiconsj/e5.png|*stars 10|0|-"
    };
    private static final Map<String, String> BY_FILE = new HashMap<>();
    static {
        for (String row : TABLE) BY_FILE.put(row.substring(0, row.indexOf('|')), row.substring(row.indexOf('|') + 1));
        for (int n = 1; n < 10; n++) BY_FILE.put("aicons/ic_chuteira" + n + ".png", "*count " + n + "|18|-");
        for (String part : new String[] { "", "-a", "-b", "-c", "-d", "-e", "-f", "-g", "-h", "-j", "-k", "-m" }) {
            InputStream file = Icons.class.getResourceAsStream("icons" + part + ".txt"); if (file == null) continue;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(file, "UTF-8"))) {
                for (String line; (line = in.readLine()) != null;) if (!line.startsWith("#")) SHAPES.put(line.substring(0, line.indexOf('|')), path(line.substring(line.indexOf('|') + 1)));
            } catch (Exception missing) { missing.printStackTrace(); }
        }
    }
    private Icons() {}

    /** An icon that follows the text color of whoever shows it. */
    public static Icon of(String name, int size) { return new Line(name, size, null); }
    public static Icon of(String name, int size, Color color) { return new Line(name, size, color); }
    public static boolean exists(String name) { return SHAPES.containsKey(name); }

    /** Swaps one of Brasfoot's pictures for the icon of the theme with the same meaning. */
    public static Icon replace(Icon icon) {
        if (!(icon instanceof ImageIcon)) return icon;
        String file = ((ImageIcon) icon).getDescription();
        if (file == null) return icon;
        int name = file.lastIndexOf('/'), folder = file.lastIndexOf('/', name - 1);
        if (folder < 0) return icon;
        String row = BY_FILE.get(file.substring(folder + 1));
        return row == null ? icon : NATIVE.computeIfAbsent(row, Icons::build);
    }
    /** Injury and cards of a player side by side, in place of the picture Brasfoot assembles for each one. */
    public static Icon status(best.F player) {
        int[] cards = c.a.SR == null || c.a.SR.bl() == null || c.a.SR.bl().hy() == null ? null : player.e(c.a.SR.bl().hy());
        boolean hurt = player.fP(), red = cards != null && cards[1] >= 1; int yellow = red || cards == null ? 0 : Math.min(3, cards[0]);
        if (!hurt && !red && yellow == 0) return null;
        return NATIVE.computeIfAbsent("status" + hurt + red + yellow, k -> {
            Icon first = hurt ? new Injury(16) : null, second = red || yellow > 0 ? new Cards(yellow, red ? 1 : 0, 18) : null;
            return first == null ? second : second == null ? first : new Pair(first, second);
        });
    }
    private static final class Pair implements Icon {
        final Icon a, b; Pair(Icon a, Icon b) { this.a = a; this.b = b; }
        public int getIconWidth() { return a.getIconWidth() + b.getIconWidth(); }
        public int getIconHeight() { return Math.max(a.getIconHeight(), b.getIconHeight()); }
        public void paintIcon(Component c, Graphics g, int x, int y) { a.paintIcon(c, g, x, y + (getIconHeight() - a.getIconHeight()) / 2); b.paintIcon(c, g, x + a.getIconWidth(), y + (getIconHeight() - b.getIconHeight()) / 2); }
    }
    private static Icon build(String row) {
        String[] part = row.split("\\|"), word = part[0].split(" ");
        int size = Integer.parseInt(part[1]);
        switch (word[0]) {
            case "*on": case "*off": return new Check("*on".equals(word[0]), size);
            case "*star": return new Star(size, tone(part[2]));
            case "*letter": return new Letter(word[1], size);
            case "*count": return new Letter(word[1], size);
            case "*cards": return new Cards(Integer.parseInt(word[1]), Integer.parseInt(word[2]), size);
            case "*injury": return new Injury(size);
            case "*tab": return new Tab(word[1], size == 1);
            case "*bar": return new Bar(zone(word[1]), zone(word[word.length - 1]));
            case "*stars": return new Stars(Integer.parseInt(word[1]));
            default: return new Line(word[0], size, tone(part[2]));
        }
    }
    private static Color tone(String name) {
        switch (name) { case "accent": return Theme.ACCENT; case "warning": return Theme.WARNING; case "danger": return Theme.DANGER; case "info": return Theme.INFO; case "muted": return Theme.MUTED; case "faint": return Theme.FAINT; case "silver": return SILVER; default: return null; }
    }
    /** The zones of a league table: the colors say who goes up, down or to another competition. */
    public static Color zone(String name) {
        switch (name) { case "verde": return new Color(0x8fd14a); case "azul": return new Color(0x4f9ff0); case "ciano": return new Color(0x6fd3f5); case "amarelo": return new Color(0xf2b632); case "creme": return new Color(0xf7dd8c); case "vermelho": return new Color(0xf0615a); case "rosa": return new Color(0xf0a0c4); default: return new Color(0x6c7b76); }
    }
    public static Icon cards(int yellow, int red, int size) { return new Cards(yellow, red, size); }
    public static Icon stars(int halves) { return new Stars(halves); }
    public static Icon bar(Color top, Color bottom) { return new Bar(top, bottom); }
    public static Icon star(int size, Color color) { return new Star(size, color); }

    static Graphics2D smooth(Graphics g) {
        Graphics2D a = (Graphics2D) g.create();
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        a.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return a;
    }
    private static Path2D path(String data) {
        Path2D p = new Path2D.Double();
        double[] v = new double[6];
        for (String step : data.split(" (?=[MLCZ])")) {
            String[] n = step.length() > 1 ? step.substring(1).trim().split(" ") : new String[0];
            for (int i = 0; i < n.length; i++) v[i] = Double.parseDouble(n[i]);
            switch (step.charAt(0)) { case 'M': p.moveTo(v[0], v[1]); break; case 'L': p.lineTo(v[0], v[1]); break; case 'C': p.curveTo(v[0], v[1], v[2], v[3], v[4], v[5]); break; default: p.closePath(); }
        }
        return p;
    }

    private abstract static class Drawn implements Icon {
        final int width, height;
        Drawn(int width, int height) { this.width = width; this.height = height; }
        public int getIconWidth() { return width; }
        public int getIconHeight() { return height; }
        public void paintIcon(Component c, Graphics g, int x, int y) { Graphics2D a = smooth(g); a.translate(x, y); draw(c, a); a.dispose(); }
        abstract void draw(Component c, Graphics2D a);
    }
    private static final class Line extends Drawn {
        final String name; final Color color;
        Line(String name, int size, Color color) { super(size, size); this.name = name; this.color = color; }
        void draw(Component c, Graphics2D a) {
            Path2D shape = SHAPES.get(name);
            if (shape == null) return;
            Color own = c == null ? Theme.TEXT : c.getForeground();
            if (own == null) own = Theme.TEXT;
            a.setColor(c != null && !c.isEnabled() ? Theme.FAINT : color != null ? color : own);
            double scale = width / 24d;
            // Around 1.7 px at every size, so that small and large icons look like the same family.
            a.setStroke(new BasicStroke((float) (Math.max(1.5, Math.min(1.9 + width / 60d, 3)) / scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            a.scale(scale, scale);
            a.draw(shape);
        }
    }
    private static final class Check extends Drawn {
        final boolean on;
        Check(boolean on, int size) { super(size, size); this.on = on; }
        void draw(Component c, Graphics2D a) {
            a.setColor(on ? Theme.ACCENT : Theme.FIELD); a.fill(new RoundRectangle2D.Double(1, 1, width - 2, height - 2, 7, 7));
            if (!on) { a.setColor(Theme.EDGE); a.draw(new RoundRectangle2D.Double(1, 1, width - 2, height - 2, 7, 7)); return; }
            a.setColor(Theme.ON_ACCENT); a.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double(); p.moveTo(width * .27, height * .53); p.lineTo(width * .44, height * .69); p.lineTo(width * .75, height * .34); a.draw(p);
        }
    }
    private static Shape star(double x, double y, double size) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = size / 2 * (i % 2 == 0 ? 1 : .45), t = -Math.PI / 2 + i * Math.PI / 5, px = x + size / 2 + r * Math.cos(t), py = y + size / 2 + r * Math.sin(t) + size * .03;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        return p;
    }
    private static final class Star extends Drawn {
        final Color color;
        Star(int size, Color color) { super(size, size); this.color = color; }
        void draw(Component c, Graphics2D a) { a.setColor(color); a.fill(star(0, 0, width)); }
    }
    /** Five stars counted in halves. */
    private static final class Stars extends Drawn {
        final int halves;
        Stars(int halves) { super(5 * 17, 16); this.halves = halves; }
        void draw(Component c, Graphics2D a) {
            for (int i = 0; i < 5; i++) {
                Shape s = star(i * 17, 0, 15);
                a.setColor(Theme.EDGE); a.fill(s);
                int part = Math.min(2, halves - i * 2);
                if (part > 0) { Shape clip = a.getClip(); a.clip(new Rectangle2D.Double(i * 17, 0, part == 2 ? 16 : 7.5, 16)); a.setColor(Theme.WARNING); a.fill(s); a.setClip(clip); }
            }
        }
    }
    private static final class Letter extends Drawn {
        final String text;
        Letter(String text, int size) { super(size, size); this.text = text; }
        void draw(Component c, Graphics2D a) {
            a.setColor(Theme.ACCENT); a.fill(new Ellipse2D.Double(.5, .5, width - 1, height - 1));
            a.setColor(Theme.ON_ACCENT); a.setFont(Theme.font(Math.max(10, width - 7), true));
            FontMetrics m = a.getFontMetrics(); a.drawString(text, (width - m.stringWidth(text)) / 2f, (height - m.getHeight()) / 2f + m.getAscent());
        }
    }
    private static final class Cards extends Drawn {
        final int yellow, red;
        Cards(int yellow, int red, int size) { super(size, size); this.yellow = yellow; this.red = red; }
        void draw(Component c, Graphics2D a) {
            int n = yellow + red; double w = width * .5, h = height * .72, step = n > 1 ? Math.min(w * .45, (width - w) / (n - 1)) : 0, x = (width - w - step * (n - 1)) / 2, y = (height - h) / 2;
            for (int i = 0; i < n; i++) {
                Shape card = new RoundRectangle2D.Double(x + i * step, y, w, h, 3, 3);
                a.setColor(i < yellow ? YELLOW_CARD : RED_CARD); a.fill(card);
                if (n > 1) { a.setColor(Theme.BG); a.setStroke(new BasicStroke(1f)); a.draw(card); }
            }
        }
    }
    private static final class Injury extends Drawn {
        Injury(int size) { super(size, size); }
        void draw(Component c, Graphics2D a) {
            a.setColor(RED_CARD); a.fill(new RoundRectangle2D.Double(.5, .5, width - 1, height - 1, 5, 5));
            a.setColor(Color.WHITE); double t = width * .2, m = width * .2; a.fill(new Rectangle2D.Double((width - t) / 2, m, t, height - 2 * m)); a.fill(new Rectangle2D.Double(m, (height - t) / 2, width - 2 * m, t));
        }
    }
    /** The native tab buttons are pictures with the text inside; here it is real text, underlined when chosen. */
    private static final class Tab extends Drawn {
        final String text; final boolean on;
        Tab(String text, boolean on) { super(textWidth(text) + 20, 34); this.text = text; this.on = on; }
        private static int textWidth(String text) { return new Canvas().getFontMetrics(Theme.font(Theme.CONTROL, true)).stringWidth(text); }
        void draw(Component c, Graphics2D a) {
            a.setFont(Theme.font(Theme.CONTROL, true)); a.setColor(c != null && !c.isEnabled() ? Theme.FAINT : on ? Theme.TEXT : Theme.MUTED);
            FontMetrics m = a.getFontMetrics(); a.drawString(text, 10, (height - m.getHeight()) / 2f + m.getAscent());
            if (on) { a.setColor(Theme.ACCENT); a.fill(new RoundRectangle2D.Double(10, height - 3, width - 20, 3, 3, 3)); }
        }
    }
    private static final class Bar extends Drawn {
        final Color top, bottom;
        Bar(Color top, Color bottom) { super(4, 22); this.top = top; this.bottom = bottom; }
        void draw(Component c, Graphics2D a) { a.clip(new RoundRectangle2D.Double(0, 0, width, height, 4, 4)); a.setColor(top); a.fillRect(0, 0, width, height / 2); a.setColor(bottom); a.fillRect(0, height / 2, width, height - height / 2); }
    }
}
