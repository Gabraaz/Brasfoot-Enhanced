package mods;

import java.awt.*;
import java.awt.event.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.*;
import javax.swing.*;

/** A month from Monday to Sunday. The large one shows the matches inside the days; the small one is for choosing a date. */
final class AgendaMonth extends JPanel {
    /** What a page knows about a day. */
    static final class Mark {
        best.I game; boolean next, free; String hint;
        boolean empty() { return game == null && !free; }
    }
    private final boolean small;
    private final best.ah team;
    private final Function<LocalDate, Mark> marks;
    private final Consumer<LocalDate> chosen;
    private final LocalDate first = AgendaGames.date(0), last = AgendaGames.date(c.a.SR.R().size() - 1), today = AgendaGames.today();
    private final JPanel days = Ui.panel(new GridLayout(0, 7));
    private final JLabel name = Ui.size(Ui.heading(""), Theme.SECTION, true), count = Ui.muted("");
    private final JButton back = Ui.iconButton(new JButton(), "chevron-left", "Mês anterior"), forward = Ui.iconButton(new JButton(), "chevron-right", "Próximo mês");
    private YearMonth month;
    private LocalDate selected;

    AgendaMonth(boolean small, best.ah team, Function<LocalDate, Mark> marks, Consumer<LocalDate> chosen, JComponent... beside) {
        super(new BorderLayout()); this.small = small; this.team = team; this.marks = marks; this.chosen = chosen; setOpaque(false);
        back.addActionListener(e -> turn(-1)); forward.addActionListener(e -> turn(1)); month = YearMonth.from(today); selected = today;
        JPanel head;
        if (small) head = Ui.row(4, Ui.grow(Ui.size(name, Theme.HEADING, true)), back, forward);
        else { head = Ui.row(4, back, Ui.width(Ui.center(name), 190), forward, 8, count, Ui.fill()); for (JComponent b : beside) head.add(b); }
        int gap = small ? 3 : 6; ((GridLayout) days.getLayout()).setHgap(gap); ((GridLayout) days.getLayout()).setVgap(gap);
        JPanel week = Ui.panel(new GridLayout(1, 7, gap, 0)); for (String d : new String[] { "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom" }) week.add(Ui.center(Ui.size(Ui.muted(d), Theme.CAPTION, true)));
        add(Ui.col(small ? 6 : 10, head, week, Ui.grow(days)));
        int[][] keys = { { KeyEvent.VK_LEFT, -1 }, { KeyEvent.VK_RIGHT, 1 }, { KeyEvent.VK_UP, -7 }, { KeyEvent.VK_DOWN, 7 } };
        for (int[] key : keys) days.registerKeyboardAction(e -> move(key[1]), KeyStroke.getKeyStroke(key[0], 0), WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    }
    LocalDate selected() { return selected; }
    /** Selects a day and turns to its month, without telling the page. */
    void show(LocalDate day) { selected = day; month = YearMonth.from(day); refresh(); }
    private void turn(int months) { month = month.plusMonths(months); refresh(); }
    private void choose(LocalDate day) { show(day); chosen.accept(day); for (Component d : days.getComponents()) if (d instanceof Day && ((Day) d).date.equals(day)) d.requestFocusInWindow(); }
    private void move(int step) {
        for (LocalDate day = selected.plusDays(step); !day.isBefore(first) && !day.isAfter(last); day = day.plusDays(step)) if (!small || marks.apply(day).free) { choose(day); return; }
    }
    void refresh() {
        days.removeAll(); int games = 0, lead = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < lead; i++) days.add(Ui.space(0, 0));
        for (int n = 1; n <= month.lengthOfMonth(); n++) { LocalDate date = month.atDay(n); Day day = new Day(date, marks.apply(date)); if (day.mark.game != null) games++; days.add(day); }
        // The small month always has six lines, so that the page does not move when it turns.
        while (days.getComponentCount() % 7 != 0 || small && days.getComponentCount() < 42) days.add(Ui.space(0, 0));
        name.setText(AgendaGames.capital(month.getMonth().getDisplayName(java.time.format.TextStyle.FULL, AgendaGames.BRAZIL)) + " " + month.getYear());
        count.setText(games == 0 ? "Nenhum jogo neste mês" : games == 1 ? "1 jogo" : games + " jogos");
        back.setEnabled(month.isAfter(YearMonth.from(first))); forward.setEnabled(month.isBefore(YearMonth.from(last)));
        days.revalidate(); days.repaint();
    }

    private final class Day extends JButton {
        final LocalDate date; final Mark mark;
        Day(LocalDate date, Mark mark) {
            this.date = date; this.mark = mark; setContentAreaFilled(false); setBorderPainted(false); setOpaque(false); setRolloverEnabled(true);
            setPreferredSize(small ? new Dimension(36, 30) : new Dimension(110, 64)); setMinimumSize(new Dimension(20, 20));
            String what = mark.hint != null ? mark.hint : mark.game != null ? AgendaGames.sentence(mark.game) : null; setToolTipText(what == null ? null : AgendaGames.digits(date) + ": " + what);
            getAccessibleContext().setAccessibleName(AgendaGames.words(date) + (what == null ? "" : ", " + what)); setEnabled(!small || mark.free);
            if (isEnabled()) { setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); addActionListener(e -> choose(date)); }
        }
        @Override protected void paintComponent(Graphics g) { if (small) paintSmall(g); else paintLarge(g); }
        private void paintSmall(Graphics g) {
            Graphics2D ink = Icons.smooth(g); int w = getWidth(), h = getHeight(); boolean on = date.equals(selected) && mark.free;
            if (mark.free) { ink.setColor(on ? Theme.ACCENT : getModel().isRollover() ? Theme.RAISED_HOVER : Theme.SELECTED); ink.fillRoundRect(0, 0, w, h, 10, 10); }
            if (date.equals(today)) { ink.setColor(Theme.EDGE); ink.drawRoundRect(0, 0, w - 1, h - 1, 10, 10); }
            if (isFocusOwner()) { ink.setColor(Theme.TEXT); ink.drawRoundRect(1, 1, w - 3, h - 3, 10, 10); }
            if (mark.game != null) { ink.setColor(Theme.INFO); ink.fillOval(w / 2 - 2, h - 7, 4, 4); }
            ink.dispose(); String n = String.valueOf(date.getDayOfMonth()); g.setFont(Theme.font(Theme.BODY, mark.free)); FontMetrics m = g.getFontMetrics();
            g.setColor(on ? Theme.ON_ACCENT : mark.free ? Theme.TEXT : Theme.FAINT); Ui.write(this, g, n, (w - m.stringWidth(n)) / 2, (h - m.getHeight()) / 2 + m.getAscent() - (mark.game != null ? 2 : 0));
        }
        private void paintLarge(Graphics g) {
            Graphics2D ink = Icons.smooth(g); int w = getWidth(), h = getHeight(); boolean on = date.equals(selected), played = mark.game != null && mark.game.e();
            ink.setColor(on ? Theme.SELECTED : getModel().isRollover() ? Theme.RAISED_HOVER : mark.game != null ? Theme.RAISED : Theme.STRIPE); ink.fillRoundRect(0, 0, w, h, 12, 12);
            if (on || mark.next || isFocusOwner()) { ink.setColor(on || mark.next ? Theme.ACCENT : Theme.TEXT); ink.setStroke(new BasicStroke(mark.next ? 2f : 1f)); ink.drawRoundRect(1, 1, w - 3, h - 3, 12, 12); }
            boolean now = date.equals(today); if (now) { ink.setColor(Theme.ACCENT); ink.fillRoundRect(6, 6, 24, 20, 10, 10); }
            ink.dispose(); String n = String.valueOf(date.getDayOfMonth()); g.setFont(Theme.font(Theme.BODY, true)); int nw = g.getFontMetrics().stringWidth(n);
            AgendaGames.text(this, g, n, Theme.BODY, true, now ? Theme.ON_ACCENT : mark.empty() ? Theme.MUTED : Theme.TEXT, now ? 18 - nw / 2 : 10, 21, w);
            if (mark.game == null) return;
            // Months with six lines in a low window: the result takes the corner and only the name stays below.
            boolean low = h < 72;
            String where = AgendaGames.home(mark.game, team) ? "Casa" : "Fora"; if (mark.next && w > 150) where = "Próximo, " + where.toLowerCase(Locale.ROOT); g.setFont(Theme.font(Theme.CAPTION, false));
            if (low && played) AgendaGames.result(this, g, mark.game, team, w - 8 - getFontMetrics(Theme.font(Theme.CAPTION, true)).stringWidth("V  " + AgendaGames.score(mark.game)) - 14, 6);
            else AgendaGames.text(this, g, where, Theme.CAPTION, mark.next, mark.next ? Theme.ACCENT : Theme.MUTED, w - 10 - getFontMetrics(Theme.font(Theme.CAPTION, mark.next)).stringWidth(where), 21, w);
            boolean narrow = w < 140; int room = h - 30 - 8, crest = Math.min(narrow ? 28 : 44, room), left = narrow ? 7 : 10, x = left + crest + (narrow ? 6 : 9), width = w - x - 4; best.ah rival = AgendaGames.rival(mark.game, team);
            Game.crest(rival, crest).paintIcon(this, g, left, 30 + (room - crest) / 2);
            boolean three = room >= 58; int lines = low ? 18 : three && played ? 58 : 38, y = 30 + Math.max(0, (room - lines) / 2);
            AgendaGames.text(this, g, rival.getNome(), narrow ? Theme.CAPTION : Theme.BODY, true, Theme.TEXT, x, y + 13, width);
            if (low) return;
            if (played) AgendaGames.result(this, g, mark.game, team, x, y + 18);
            if (!played || three) AgendaGames.text(this, g, mark.game.hy().getNome(), Theme.CAPTION, false, Theme.MUTED, x, y + (played ? 53 : 31), width);
        }
    }
}
