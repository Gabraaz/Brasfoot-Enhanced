package mods;

import best.aq;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.*;
import javax.swing.*;
import javax.swing.table.*;

/**
 * The lineup of a club as a pitch and a list of who is out of it. Brasfoot keeps the players in numbered places: 1 is the goal,
 * up to 25 the pitch, up to 36 the bench and the rest whoever was left out. Every change goes through its own rules for swapping two places.
 */
final class LineupBoard {
    static final int GOAL = 1, PITCH = 25, BENCH = 36;
    private static final double[] ACROSS = { .11, .29, .5, .71, .89 }, DOWN = { .07, .212, .354, .496, .638, .78, .918 };
    /** Column and line of each place; the wings stay between two lines. */
    private static final double[][] PLACES = new double[PITCH + 1][];
    static {
        place(1, 2, 6);
        for (int line = 0; line < 6; line++) for (int i = 0; i < 3; i++) place(3 + (line / 2) * 8 + (line % 2) * 3 + i, 1 + i, 5 - line);
        for (int band = 0; band < 3; band++) { place(2 + band * 8, 0, 4.4 - 2 * band); place(9 + band * 8, 4, 4.4 - 2 * band); }
    }
    private static void place(int n, int column, double line) { int i = (int) line; PLACES[n] = new double[] { ACROSS[column], DOWN[i] + (i == line ? 0 : (DOWN[i + 1] - DOWN[i]) * (line - i)) }; }
    private static final Image KEEPER = new ImageIcon(LineupBoard.class.getResource("/aicons/camisag.png")).getImage();

    final Pitch pitch = new Pitch();
    final Squad squad = new Squad();
    private final JComponent screen;
    private final boolean match;
    private final List<Runnable> listeners = new ArrayList<>();
    private int selected, held, over;
    private boolean pending;

    /** Works over the lineup before a match (a.bz) or over the substitutions during it (a.cD). */
    LineupBoard(JComponent screen, boolean match) {
        this.screen = screen; this.match = match;
        // Brasfoot redraws these pictures after every change, wherever it came from.
        for (String picture : match ? new String[] { "Az" } : new String[] { "Az", "AB" })
            Ui.<JLabel>field(screen, picture).addPropertyChangeListener("icon", e -> { if (e.getNewValue() != null) refreshLater(); });
        Hand hand = new Hand();
        for (JComponent c : new JComponent[] { pitch, squad }) { c.addMouseListener(hand); c.addMouseMotionListener(hand); }
    }

    // ------------------------------------------------------------------ what Brasfoot knows

    private List<components.ao> slots() { return Ui.field(screen, match && side() == 2 ? "Dc" : "AE"); }
    private int side() { return Ui.<Integer>field(screen, "Di"); }
    best.I game() { return match ? Ui.<components.v>field(screen, "Db").tR() : Ui.<best.I>field(screen, "bv"); }
    best.ah club() { return Ui.field(screen, "zu"); }
    boolean editable() { return !match || Ui.<Boolean>field(screen, "Dj"); }
    private boolean shown(int n) { List<components.ao> all = slots(); return n > 0 && n < all.size() && all.get(n).vf() != null; }
    best.F player(int n) { List<components.ao> all = slots(); return n > 0 && n < all.size() ? all.get(n).x() : null; }
    private Image shirt(int n) { best.F f = player(n); return n == GOAL || f.getPosicao() == 0 ? KEEPER : Ui.<ImageIcon>field(screen, match && side() == 2 ? "Dd" : "AL").getImage(); }
    /** Whether the player is out of his position there, by the same rule that made Brasfoot write the name in yellow. */
    boolean improvised(int n) { best.F f = player(n); return f != null && n <= PITCH && aq.sE[n][0] != f.getPosicao() && !(wing(n) && (f.getPosicao() == 1 || f.getPosicao() == 3)); }
    private static boolean wing(int n) { return n == 10 || n == 17; }
    private static String role(int n) { return aq.rI[wing(n) ? 3 : aq.sE[n][0]]; }
    static boolean canBeFalseNine(int n) { return n >= 14 && n != 17 && n <= PITCH; }

    /** What the swap of Brasfoot accepts, known in advance to show where a player may go. */
    private boolean allowed(int from, int to) {
        if (from == to || to < 1 || !editable() || !shown(from)) return false;
        if (!shown(to)) return from > GOAL && from <= PITCH && to <= PITCH;
        if (match && (from > PITCH || to > PITCH)) return (from <= PITCH) != (to <= PITCH) && player(from) != null && player(to) != null && game().aR(side() - 1) > 0;
        return player(from) != null || player(to) != null;
    }
    private void swap(int from, int to) { if (allowed(from, to)) Ui.call(screen, "H", from, to); redraw(); }
    /** Lets Brasfoot update its own pictures, which also brings this board up to date. */
    void redraw() { Ui.call(screen, "cS", -1); if (!match) Ui.call(screen, "cT", -1); }

    /** A double click takes whoever is out to an empty shirt, if possible of his position, and whoever plays to an empty place of the bench. */
    private void send(int from) {
        best.F f = player(from);
        if (f == null || match) return;
        int place = 0;
        if (from > PITCH) {
            boolean keeper = f.getPosicao() == 0;
            for (int n = GOAL; n <= PITCH; n++) if (shown(n) && player(n) == null && (n == GOAL) == keeper && (place == 0 || aq.sE[n][0] == f.getPosicao() && aq.sE[place][0] != f.getPosicao())) place = n;
        }
        if (from <= PITCH || from > BENCH) for (int n = PITCH + 1; n <= BENCH && place == 0; n++) if (shown(n) && player(n) == null) place = n;
        if (place > 0) { selected = 0; swap(from, place); }
    }

    // ------------------------------------------------------------------ for the page around it

    void onChange(Runnable listener) { listeners.add(listener); }
    private void refreshLater() { if (!pending) { pending = true; SwingUtilities.invokeLater(this::refresh); } }
    void refresh() {
        pending = false;
        if (!shown(selected)) selected = 0;
        squad.fill(); pitch.repaint();
        for (Runnable listener : listeners) listener.run();
    }
    int playing() { int count = 0; for (int n = GOAL; n <= PITCH; n++) if (player(n) != null) count++; return count; }
    /** "4-3-3" */
    String formation() {
        int[] lines = new int[3]; for (int n = GOAL + 1; n <= PITCH; n++) if (player(n) != null) lines[n <= 9 ? 0 : n <= 17 ? 1 : 2]++;
        return lines[0] + "-" + lines[1] + "-" + lines[2];
    }
    String summary() {
        int force = 0, count = playing(), wrong = 0; for (int n = GOAL; n <= PITCH; n++) { if (player(n) != null) force += player(n).fi(); if (improvised(n)) wrong++; }
        return formation() + ", " + count + (match ? " em campo" : count == 11 ? " titulares" : " de 11 titulares") + (count == 0 || c.a.SR.isHabilidadeIndividual() ? "" : ", força média " + Math.round(force / (float) count)) + (wrong == 0 ? "" : ", " + wrong + " fora de posição");
    }

    // ------------------------------------------------------------------ mouse

    /** Drag and drop, as Brasfoot does, or one click on each of the two places. The right button opens its menu. */
    private final class Hand extends MouseAdapter {
        private Point start; private int from; private JLabel ghost;
        private int place(MouseEvent e, int moving) {
            Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), pitch);
            if (pitch.contains(p)) return pitch.at(p, moving);
            p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), squad);
            return squad.getVisibleRect().contains(p) ? squad.at(p) : 0;
        }
        @Override public void mousePressed(MouseEvent e) {
            drop(); from = 0;
            if (!editable()) return;
            if (SwingUtilities.isRightMouseButton(e)) { menu(e, place(e, 0)); return; }
            if (!SwingUtilities.isLeftMouseButton(e)) return;
            start = e.getPoint(); from = place(e, selected);
        }
        @Override public void mouseDragged(MouseEvent e) {
            if (!shown(from) || held == 0 && start.distance(e.getPoint()) < 5) return;
            if (held == 0) { held = from; selected = 0; lift(); }
            over = place(e, held);
            JLayeredPane window = pitch.getRootPane().getLayeredPane(); Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), window);
            ghost.setLocation(p.x - ghost.getWidth() / 2, p.y - ghost.getHeight() / 2);
            if (e.getComponent() == squad) squad.scrollRectToVisible(new Rectangle(0, e.getY() - 20, 1, 40));
            repaint();
        }
        @Override public void mouseReleased(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || from == 0) return;
            int source = from, target = held > 0 ? place(e, held) : 0; boolean dragged = held > 0;
            drop(); from = 0;
            if (dragged) swap(source, target); else click(source, e.getClickCount());
            repaint();
        }
        private void click(int n, int times) {
            if (times % 2 == 0 && selected == n) send(n);
            else if (selected == n) selected = 0;
            else if (allowed(selected, n)) { int source = selected; selected = 0; swap(source, n); }
            else selected = shown(n) ? n : 0;
        }
        private void lift() {
            best.F f = player(held); int size = pitch.shirtSize();
            ghost = new JLabel(f == null ? Icons.of("shirt", size, Theme.TEXT) : Ui.fit(new ImageIcon(shirt(held)), size)); ghost.setSize(ghost.getPreferredSize());
            pitch.getRootPane().getLayeredPane().add(ghost, JLayeredPane.DRAG_LAYER);
        }
        private void drop() {
            if (ghost != null) { Container window = ghost.getParent(); if (window != null) { window.remove(ghost); window.repaint(); } ghost = null; }
            held = over = 0;
        }
        private void repaint() { pitch.repaint(); squad.repaint(); }
    }
    private void menu(MouseEvent e, int n) {
        if (n < 1 || n > PITCH || player(n) == null) return;
        JMenuItem nine = Ui.field(screen, "AZ");
        nine.setEnabled(canBeFalseNine(n)); nine.setText(canBeFalseNine(n) && player(n) == club().lr() ? "Não usar falso 9" : "Falso 9");
        // The items act on the place, or the player, that Brasfoot noted when its menu opened.
        note("AU", n); if (match) note("Dh", player(n));
        Ui.<JPopupMenu>field(screen, "AW").show(e.getComponent(), e.getX(), e.getY());
    }
    private void note(String field, Object value) {
        try { java.lang.reflect.Field f = screen.getClass().getDeclaredField(field); f.setAccessible(true); f.set(screen, value); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    // ------------------------------------------------------------------ one player

    /** Injury and cards: before a match those that matter for it, and during one those it already had. */
    private Icon status(best.F f) {
        if (!match) return Icons.status(f);
        int yellow = 0; for (Object event : game().hE()) { best.A a = (best.A) event; if (a.isDone() && a.b() == 2 && a.eo() == f) yellow++; }
        return yellow > 0 ? Icons.cards(yellow, 0, 18) : f.fP() ? Icons.of("bandage", 16, Theme.DANGER) : null;
    }
    private String hint(int n) {
        best.F f = player(n); if (f == null) return null;
        boolean skills = c.a.SR.isHabilidadeIndividual(); double grade = f.F();
        StringBuilder s = new StringBuilder("<html><b>").append(f.getNome()).append("</b>");
        line(s, "Posição original", aq.rH[f.getPosicao()]); line(s, "Lado original", aq.rL[f.getLado()].toLowerCase(Locale.ROOT)); line(s, "Idade", f.getIdade());
        if (!skills) line(s, "Força", f.fi());
        line(s, "Energia", f.fp() + "%"); line(s, "Características", aq.qN[f.getCr1()] + "/" + aq.qN[f.getCr2()]);
        if (skills) for (int i = 0; i < SKILLS.length; i++) line(s, SKILL_NAMES[i], skill(f, i));
        if (!match) line(s, "Nota média", grade < 2 ? "-" : String.format("%.2f", grade));
        if (improvised(n)) s.append("<br>Improvisado como ").append(aq.rH[aq.sE[n][0]]);
        return s.append("</html>").toString();
    }
    private static void line(StringBuilder s, String name, Object value) { s.append("<br>").append(name).append(": ").append(value); }
    private static final String[] SKILLS = { "Gol", "Des", "Arm", "Fin", "Vel", "Téc", "Pas" }, SKILL_NAMES = { "Gol", "Desarme", "Armação", "Finalização", "Velocidade", "Técnica", "Passe" };
    private static int skill(best.F f, int i) { return new int[] { f.gK(), f.gN(), f.gO(), f.gP(), f.gJ(), f.gL(), f.gM() }[i]; }

    // ------------------------------------------------------------------ the pitch

    final class Pitch extends JComponent {
        private Image measured; private Color ink;
        Pitch() { setToolTipText(""); setPreferredSize(new Dimension(440, 560)); setMinimumSize(new Dimension(360, 400)); }
        int shirtSize() { return Math.max(34, Math.min(58, getHeight() * 64 / 1000)); }
        private int x(int n) { return (int) Math.round(PLACES[n][0] * getWidth()); }
        private int y(int n) { return (int) Math.round(PLACES[n][1] * getHeight()); }
        private int cell() { return Math.min(132, getWidth() * 18 / 100 - 2); }
        /** Names may be longer where there is nobody beside them. */
        private int room(int n) {
            for (int other = GOAL; other <= PITCH; other++) if (other != n && shown(other) && Math.abs(PLACES[other][1] - PLACES[n][1]) < .1 && Math.abs(PLACES[other][0] - PLACES[n][0]) < .3) return cell();
            return Math.min(Math.min(132, cell() * 7 / 5), 2 * Math.min(x(n), getWidth() - x(n)) - 4);
        }
        /** The place under the mouse. Free places count only for a player of the pitch. */
        private int at(Point p, int moving) {
            int found = 0; double near = Double.MAX_VALUE;
            for (int n = GOAL; n <= PITCH; n++) {
                if (!shown(n) && !allowed(moving, n) || Math.abs(p.x - x(n)) > cell() / 2 || Math.abs(p.y - y(n)) > getHeight() * .071) continue;
                double d = p.distance(x(n), y(n)); if (d < near) { near = d; found = n; }
            }
            return found;
        }
        @Override public String getToolTipText(MouseEvent e) { return hint(at(e.getPoint(), 0)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = Icons.smooth(g); a.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            Game.pitch(a, getWidth(), getHeight());
            int source = held > 0 ? held : selected;
            for (int n = GOAL; n <= PITCH; n++) if (!shown(n) && allowed(source, n)) free(a, n);
            for (int n = GOAL; n <= PITCH; n++) if (shown(n)) draw(g, a, n, source);
            a.dispose();
        }
        private void free(Graphics2D a, int n) {
            int s = shirtSize() * 3 / 5; a.setColor(over == n ? Theme.ACCENT : Theme.tint(Theme.TEXT, 120)); Stroke before = a.getStroke();
            a.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] { 4, 4 }, 0)); a.drawOval(x(n) - s / 2, y(n) - s / 2, s, s); a.setStroke(before);
        }
        private void draw(Graphics g, Graphics2D a, int n, int source) {
            best.F f = player(n); int s = shirtSize(), x = x(n), top = y(n) - (s + 34) / 2, cell = room(n); boolean lifted = held == n;
            if (n == source || over == n && allowed(source, n)) {
                a.setColor(Theme.tint(Theme.ACCENT, 46)); a.fill(new RoundRectangle2D.Double(x - cell / 2d, top - 4, cell, s + 42, 12, 12));
                a.setColor(Theme.ACCENT); a.draw(new RoundRectangle2D.Double(x - cell / 2d, top - 4, cell, s + 42, 12, 12));
            }
            if (f == null || lifted) {
                Icons.of("shirt", s, Theme.tint(Theme.TEXT, 150)).paintIcon(this, a, x - s / 2, top);
                if (!lifted) plate(g, a, x, top + s, cell, "Vazio", Theme.MUTED, n, null);
                return;
            }
            Image shirt = shirt(n); a.drawImage(shirt, x - s / 2, top, s, s, null);
            if (f.fn() > 0) {
                g.setFont(Theme.font(s >= 48 ? Theme.HEADING : Theme.BODY, true)); g.setColor(over(shirt)); String number = String.valueOf(f.fn()); FontMetrics m = g.getFontMetrics();
                Ui.write(this, g, number, x - m.stringWidth(number) / 2, top + s / 2 + m.getAscent() / 2 - 2);
            }
            plate(g, a, x, top + s, cell, f.getNome(), Theme.TEXT, n, f);
            Icon status = status(f); if (status != null) status.paintIcon(this, a, x + s / 2 - 4, top);
            int y = top; best.ah club = club();
            if (club.kd() == f) y = badge(g, a, "C", x - s / 2, y);
            if (club.ke() == f) y = badge(g, a, "F", x - s / 2, y);
            if (club.lq() == f) y = badge(g, a, "E", x - s / 2, y);
            if (club.lr() == f && canBeFalseNine(n)) badge(g, a, "9", x - s / 2, y);
        }
        private void plate(Graphics g, Graphics2D a, int x, int y, int cell, String name, Color tone, int n, best.F f) {
            g.setFont(Theme.font(cell() >= 110 ? Theme.BODY : Theme.CAPTION, true)); FontMetrics m = g.getFontMetrics(); name = brief(m, name, cell - 8);
            String where = improvised(n) ? role(n) + " (" + aq.rI[f.getPosicao()] + ")" : role(n), force = f == null || c.a.SR.isHabilidadeIndividual() ? "" : String.valueOf(f.fi()), energy = f == null ? "" : f.fp() + "%";
            Font small = Theme.font(Theme.CAPTION, false); FontMetrics line = g.getFontMetrics(small); int gap = 6, wide = line.stringWidth(where); for (String part : new String[] { force, energy }) if (!part.isEmpty()) wide += gap + line.stringWidth(part);
            int w = Math.min(cell, Math.max(m.stringWidth(name), wide) + 12), at = x - wide / 2, base = y + 29;
            a.setColor(Theme.tint(Theme.BG, 190)); a.fill(new RoundRectangle2D.Double(x - w / 2d, y + 1, w, 33, 8, 8));
            g.setColor(tone); Ui.write(this, g, name, x - m.stringWidth(name) / 2, y + 14);
            g.setFont(small); g.setColor(improvised(n) ? Theme.WARNING : Theme.MUTED); Ui.write(this, g, where, at, base); at += line.stringWidth(where) + gap;
            if (!force.isEmpty()) { g.setColor(Theme.TEXT); Ui.write(this, g, force, at, base); at += line.stringWidth(force) + gap; }
            if (!energy.isEmpty()) { g.setColor(Ui.level(f.fp())); Ui.write(this, g, energy, at, base); }
        }
        /** "J. Calleri" when there is no room for "Jonathan Calleri". */
        private String brief(FontMetrics m, String name, int width) {
            int last = name.lastIndexOf(' '); return Ui.shorten(m, last < 0 || m.stringWidth(name) <= width ? name : name.charAt(0) + ". " + name.substring(last + 1), width);
        }
        /** The letters are the ones beside the names of the jobs in the page. */
        private int badge(Graphics g, Graphics2D a, String letter, int x, int y) {
            a.setColor(Theme.BG); a.fillOval(x - 12, y, 17, 17); a.setColor(Theme.ACCENT); a.drawOval(x - 12, y, 17, 17);
            g.setFont(Theme.font(Theme.CAPTION, true)); g.setColor(Theme.ACCENT); Ui.write(this, g, letter, x - 3 - g.getFontMetrics().stringWidth(letter) / 2, y + 13); return y + 18;
        }
        /** A number that can be read over the color of the shirt. */
        private Color over(Image shirt) {
            if (shirt == KEEPER) return Theme.TEXT;
            if (shirt != measured) {
                BufferedImage dot = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB); int w = shirt.getWidth(null), h = shirt.getHeight(null);
                Graphics2D a = dot.createGraphics(); a.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); a.drawImage(shirt.getScaledInstance(w, h, Image.SCALE_DEFAULT), 0, 0, 1, 1, w * 2 / 5, h * 2 / 5, w * 3 / 5, h * 3 / 5, null); a.dispose();
                measured = shirt; ink = Theme.over(new Color(dot.getRGB(0, 0)), Theme.TEXT);
            }
            return ink;
        }
    }

    // ------------------------------------------------------------------ bench and who was left out

    final class Squad extends JTable {
        private final List<Integer> rows = new ArrayList<>();
        private final List<String> names = new ArrayList<>(Arrays.asList("Pos", "Nome", "Lado", "Idade", "Estilo"));
        Squad() {
            if (c.a.SR.isHabilidadeIndividual()) names.addAll(Arrays.asList(SKILLS)); else names.add("Força");
            names.add("Energia"); names.add("Nota");
            setModel(new AbstractTableModel() {
                public int getRowCount() { return rows.size(); }
                public int getColumnCount() { return names.size(); }
                public String getColumnName(int column) { return names.get(column); }
                public Object getValueAt(int row, int column) { return null; }
            });
            setRowSelectionAllowed(false); setFocusable(false); getTableHeader().setReorderingAllowed(false); getTableHeader().setResizingAllowed(false); Tables.rows(this, Tables.COMPACT); getAccessibleContext().setAccessibleName("Reservas");
            Cell cell = new Cell(); boolean skills = c.a.SR.isHabilidadeIndividual();
            Tables.Layout layout = Tables.layout(this).fixed("Pos", "Pos", 44, "Posição original").with(cell).grow("Nome", "Nome", 150, null).with(cell).fixed("Lado", "Lado", 48, "Lado original").with(cell)
                .fixed("Idade", "Idade", 50, null).with(cell).above(560).fixed("Estilo", "Estilo", 84, "Características").with(cell).above(skills ? 760 : 620);
            if (skills) for (int i = 0; i < SKILLS.length; i++) layout.fixed(SKILLS[i], SKILLS[i], 42, SKILL_NAMES[i]).with(cell).above(640); else layout.fixed("Força", "Força", 54, null).with(cell);
            layout.fixed("Energia", "Energia", 112, null).with(cell);
            if (match) layout.hide("Nota"); else layout.fixed("Nota", "Nota", 54, "Nota média").with(cell).above(skills ? 840 : 480);
            layout.apply();
        }
        private void fill() {
            rows.clear(); int size = slots().size();
            if (!match) rows.add(-PITCH);
            for (int n = PITCH + 1; n <= BENCH; n++) if (shown(n)) rows.add(n);
            if (!match) { rows.add(-BENCH); for (int n = BENCH + 1; n < size; n++) if (player(n) != null) rows.add(n); }
            ((AbstractTableModel) getModel()).fireTableDataChanged();
        }
        /** Higher rows while all of them fit. */
        @Override public void doLayout() {
            int height = getParent() != null && rows.size() * Tables.ROW <= getParent().getHeight() ? Tables.ROW : Tables.COMPACT;
            if (height != getRowHeight()) Tables.rows(this, height);
            super.doLayout();
        }
        private int at(Point p) { int row = rowAtPoint(p); return row < 0 ? 0 : Math.max(0, rows.get(row)); }
        @Override public String getToolTipText(MouseEvent e) { return hint(at(e.getPoint())); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            for (int row = 0; row < rows.size(); row++) {
                int n = rows.get(row); Rectangle r = getCellRect(row, 0, true); r.width = getWidth();
                if (n < 0) {
                    boolean bench = n == -PITCH; int count = 0; for (int other : rows) if (bench ? other > PITCH && other <= BENCH && player(other) != null : other > BENCH) count++;
                    g.setColor(Theme.RAISED); g.fillRect(0, r.y, r.width, r.height); g.setFont(Theme.font(Theme.BODY, true)); g.setColor(Theme.TEXT); FontMetrics m = g.getFontMetrics();
                    Ui.write(this, g, bench ? "Banco de reservas, " + count + " de " + (BENCH - PITCH) : "Jogadores disponíveis, " + count, 14, r.y + (r.height - m.getHeight()) / 2 + m.getAscent());
                } else if (over == n && allowed(held, n)) { g.setColor(Theme.ACCENT); g.drawRect(0, r.y, r.width - 1, r.height - 1); }
            }
        }
        private final class Cell extends JComponent implements TableCellRenderer, Tables.Custom {
            private final JProgressBar bar = new JProgressBar(0, 100);
            private int row; private String name;
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean chosen, boolean focused, int row, int column) { this.row = row; name = names.get(table.convertColumnIndexToModel(column)); return this; }
            @Override protected void paintComponent(Graphics g) {
                int n = rows.get(row), w = getWidth(), h = getHeight(); best.F f = player(n); boolean title = name.equals("Nome");
                g.setColor(Tables.rowColor(Squad.this, row, n > 0 && (n == selected || n == held))); g.fillRect(0, 0, w, h);
                if (n < 0 || f == null && !title) return;
                if (name.equals("Energia")) { bar.setValue(f.fp()); Ui.meter(Squad.this, g, bar, 10, 0, w - 20, h); return; }
                Icon status = f == null || !title ? null : status(f); int room = w - 20 - (status == null ? 0 : status.getIconWidth() + 8);
                g.setFont(Theme.font(Theme.BODY, title && f != null || name.equals("Força"))); g.setColor(f == null ? Theme.FAINT : name.equals("Lado") || name.equals("Idade") || name.equals("Estilo") ? Theme.MUTED : Theme.TEXT);
                FontMetrics m = g.getFontMetrics(); String s = f == null ? "Vaga livre" : title ? Ui.shorten(m, f.getNome(), room) : text(f);
                Ui.write(Squad.this, g, s, title ? 10 : (w - m.stringWidth(s)) / 2, (h - m.getHeight()) / 2 + m.getAscent());
                if (status != null) status.paintIcon(Squad.this, g, 10 + m.stringWidth(s) + 8, (h - status.getIconHeight()) / 2);
            }
            private String text(best.F f) {
                switch (name) {
                    case "Pos": return aq.rI[f.getPosicao()];
                    case "Lado": return aq.rK[f.getLado()];
                    case "Idade": return String.valueOf(f.getIdade());
                    case "Estilo": return aq.qN[f.getCr1()] + "/" + aq.qN[f.getCr2()];
                    case "Força": return String.valueOf(f.fi());
                    case "Nota": return f.F() < 2 ? "-" : String.format("%.2f", f.F());
                    default: return String.valueOf(skill(f, Arrays.asList(SKILLS).indexOf(name)));
                }
            }
        }
    }

    // ------------------------------------------------------------------ who does what

    /** The same choices of the right button, with the current one in sight. */
    JPanel jobs() {
        return Ui.grid(2, 12, 10, Ui.labeled("Capitão (C)", job(() -> club().kd(), f -> club().j(f), false)), Ui.labeled("Faltas (F)", job(() -> club().ke(), f -> club().k(f), false)),
            Ui.labeled("Escanteios (E)", job(() -> club().lq(), f -> club().n(f), false)), Ui.labeled("Falso 9 (9)", job(() -> club().lr(), f -> club().o(f), true)));
    }
    private static final class Name { final best.F player; final String text; Name(best.F player, String text) { this.player = player; this.text = text; } @Override public String toString() { return text; } }
    private JComboBox<Name> job(Supplier<best.F> holder, Consumer<best.F> choose, boolean nine) {
        JComboBox<Name> box = Ui.input(new JComboBox<>()); boolean[] filling = { false };
        onChange(() -> {
            filling[0] = true; box.removeAllItems(); best.F now = holder.get(); Name current = null;
            if (nine) box.addItem(new Name(null, "Ninguém"));
            for (int n = GOAL; n <= PITCH; n++) if (player(n) != null && (!nine || canBeFalseNine(n))) { Name name = new Name(player(n), player(n).getNome()); box.addItem(name); if (now == name.player) current = name; }
            // Brasfoot keeps the choice when the player leaves the team.
            if (current == null && (now != null || !nine)) box.insertItemAt(current = new Name(now, now == null ? "Ninguém" : now.getNome() + " (fora)"), 0);
            box.setSelectedItem(current == null ? box.getItemAt(0) : current); box.setEnabled(editable()); filling[0] = false;
        });
        box.addActionListener(e -> { Name name = (Name) box.getSelectedItem(); if (!filling[0] && name != null && name.player != holder.get()) { choose.accept(name.player); redraw(); } });
        return box;
    }
}
