package mods;

import com.formdev.flatlaf.ui.FlatTableUI;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.ComponentUI;
import javax.swing.table.*;

/** One look for every table. Brasfoot's cell renderers only choose the text and the icon; rows, padding, selection and bars come from here. */
public final class Tables {
    public static final int ROW = 34, COMPACT = 28;
    private static final String LAYOUT = "mods.columns", KEEP = "mods.rowHeight";
    /** Columns placed by {@link Layout}: the widths Brasfoot sets on them afterwards are discarded. */
    private static final Map<TableColumn, Boolean> PLACED = Collections.synchronizedMap(new WeakHashMap<>());

    private Tables() {}

    /** Rows with pictures keep their own height; all the others share one. */
    static void rowHeight(JTable table, int height) {
        Object keep = table.getClientProperty(KEEP);
        table.setRowHeight(keep instanceof Integer ? (Integer) keep : height > 44 ? height : ROW);
    }
    /** Fixes the height of the rows, whatever Brasfoot asks for later. */
    public static JTable rows(JTable table, int height) { table.putClientProperty(KEEP, height); table.setRowHeight(height); return table; }

    // Brasfoot's own column calls (see PatchTransfers).
    public static void setPreferredWidth(TableColumn c, int width) { if (!PLACED.containsKey(c)) c.setPreferredWidth(width); }
    public static void setMinWidth(TableColumn c, int width) { if (!PLACED.containsKey(c)) c.setMinWidth(width); }
    public static void setMaxWidth(TableColumn c, int width) { /* A limit would leave the table narrower than its place. */ }
    public static void setAutoResizeMode(JTable table, int mode) { table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS); }

    /** Names and widths of the columns. Survives every new model Brasfoot gives to the table. */
    public static Layout layout(JTable table) {
        Object known = table.getClientProperty(LAYOUT);
        if (known instanceof Layout) return (Layout) known;
        Layout layout = new Layout(table);
        table.putClientProperty(LAYOUT, layout);
        table.addPropertyChangeListener(e -> { if ("model".equals(e.getPropertyName()) || "columnModel".equals(e.getPropertyName())) { layout.place(); EventQueue.invokeLater(layout::settle); } });
        return layout;
    }

    /** Called with the room a table is about to get, before it is painted. */
    static void fit(JTable table, int width) { settle(table); Object layout = table.getClientProperty(LAYOUT); if (layout instanceof Layout && width > 0) ((Layout) layout).fit(width); }
    /** Called before the table is laid out and painted with a new model. */
    static void settle(JTable table) { Object layout = table.getClientProperty(LAYOUT); if (layout instanceof Layout) ((Layout) layout).settle(); }

    public static final class Layout {
        private static final class Column { int index = -1, align = -1; String from, title, hint; int width, above; boolean grows, hidden, badge, person; TableCellRenderer renderer; TableColumn away; }
        private final JTable table;
        private final java.util.List<Column> columns = new ArrayList<>();
        /** There are columns to be taken out. */
        private boolean pending;
        private Layout(JTable table) { this.table = table; }
        private Column add(Object key) {
            Column c = new Column();
            if (key instanceof Integer) c.index = (Integer) key; else c.from = (String) key;
            columns.add(c);
            return c;
        }
        /**
         * A column with a fixed width and its content in the center: numbers, letters, icons and dates. The key is the header
         * Brasfoot wrote or, when it is empty or repeated, the position in the model.
         */
        public Layout fixed(Object key, String title, int width, String hint) { Column c = add(key); c.title = title; c.width = width; c.hint = hint; c.align = SwingConstants.CENTER; return this; }
        /** A column of names, aligned to the left, that shares the free space; the width is its weight and, more or less, its minimum. */
        public Layout grow(Object key, String title, int width, String hint) { fixed(key, title, width, hint).left(); Column c = columns.get(columns.size() - 1); c.grows = true; c.person = "Nome".equals(title) || "Jogador".equals(title) || "Técnico".equals(title); return this; }
        public Layout hide(Object key) { add(key).hidden = true; return this; }
        // These change the last column added.
        /** Paints it with another renderer. */
        public Layout with(TableCellRenderer renderer) { columns.get(columns.size() - 1).renderer = renderer; return this; }
        public Layout center() { columns.get(columns.size() - 1).align = SwingConstants.CENTER; return this; }
        public Layout right() { columns.get(columns.size() - 1).align = SwingConstants.TRAILING; return this; }
        public Layout left() { columns.get(columns.size() - 1).align = SwingConstants.LEADING; return this; }
        /** Shows, around the text, the color Brasfoot gave to the cell (see {@link Theme#data}). Other columns ignore it: a whole row in one color hides the text. */
        public Layout badge() { columns.get(columns.size() - 1).badge = true; return this; }
        /** Leaves it out while the table is narrower than this. Use it on the columns that matter least. */
        public Layout above(int tableWidth) { columns.get(columns.size() - 1).above = tableWidth; return this; }
        public JTable apply() { place(); settle(); return table; }
        /** Gives every column its place. None leaves yet: right after a new model Brasfoot still uses all of them by number. */
        private void place() {
            table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
            TableColumnModel model = table.getColumnModel();
            for (Column c : columns) {
                c.away = null; TableColumn real = null;
                for (int i = 0; i < model.getColumnCount() && real == null; i++) {
                    TableColumn x = model.getColumn(i);
                    if (c.index >= 0 ? x.getModelIndex() == c.index : x.getModelIndex() < table.getModel().getColumnCount() && c.from.equals(table.getModel().getColumnName(x.getModelIndex()))) real = x;
                }
                if (real == null) continue;
                if (c.hidden) { c.away = real; continue; }
                PLACED.put(real, true);
                if (c.title != null) real.setHeaderValue(c.title);
                real.setMinWidth(c.grows ? Math.min(60, c.width) : c.width); real.setMaxWidth(c.grows ? 10000 : c.width); real.setPreferredWidth(c.width);
                real.setCellRenderer(c.renderer != null ? c.renderer : new Native(real.getCellRenderer()));
            }
            pending = true;
            if (table.getTableHeader() == null) for (Column c : columns) if (!c.hidden && c.title != null && !c.title.isEmpty()) { header(table); break; }
        }
        private void settle() {
            if (!pending) return;
            pending = false; for (Column c : columns) if (c.hidden && c.away != null) { table.getColumnModel().removeColumn(c.away); c.away = null; }
            if (table.getWidth() > 0) fit(table.getWidth());
        }
        private void fit(int width) {
            TableColumnModel model = table.getColumnModel();
            for (Column c : columns) if (c.above > 0) {
                if (width < c.above && c.away == null) {
                    for (int i = 0; i < model.getColumnCount() && c.away == null; i++) if (of(model.getColumn(i).getModelIndex()) == c) c.away = model.getColumn(i);
                    if (c.away != null) model.removeColumn(c.away);
                } else if (width >= c.above && c.away != null) {
                    int place = 0; for (int i = 0; i < model.getColumnCount(); i++) if (model.getColumn(i).getModelIndex() < c.away.getModelIndex()) place = i + 1;
                    model.addColumn(c.away); model.moveColumn(model.getColumnCount() - 1, place); c.away = null;
                }
            }
        }
        private Column of(int modelColumn) {
            for (Column c : columns) if (c.index == modelColumn || c.from != null && modelColumn < table.getModel().getColumnCount() && c.from.equals(table.getModel().getColumnName(modelColumn))) return c;
            return null;
        }
    }

    /** Brasfoot's renderers choose the text by the position of the column, which changes as soon as another one is hidden: they always get the original. */
    private static final class Native implements TableCellRenderer {
        private final TableCellRenderer own;
        Native(TableCellRenderer own) { this.own = own instanceof Native ? ((Native) own).own : own; }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            int original = table.convertColumnIndexToModel(column);
            return (own != null ? own : table.getDefaultRenderer(table.getModel().getColumnClass(original))).getTableCellRendererComponent(table, value, selected, focused, row, original);
        }
    }

    /** Brasfoot leaves many of its tables without a header. */
    private static void header(JTable table) {
        JTableHeader header = new JTableHeader(table.getColumnModel()); header.setReorderingAllowed(false); header.setDefaultRenderer(new Header(header.getDefaultRenderer()));
        table.setTableHeader(header);
        if (table.getParent() instanceof JViewport && table.getParent().getParent() instanceof JScrollPane) ((JScrollPane) table.getParent().getParent()).setColumnHeaderView(header);
    }

    /** Registered as the TableUI of the whole game. */
    public static final class Look extends FlatTableUI {
        private int hover = -1;
        private MouseAdapter mouse;
        public static ComponentUI createUI(JComponent c) { return new Look(); }
        @Override public void installUI(JComponent c) {
            super.installUI(c);
            table.remove(rendererPane);
            rendererPane = new Cells(this);
            table.add(rendererPane);
            JTableHeader header = table.getTableHeader();
            if (header != null && !(header.getDefaultRenderer() instanceof Header)) header.setDefaultRenderer(new Header(header.getDefaultRenderer()));
        }
        @Override protected void installListeners() {
            super.installListeners();
            mouse = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { hover(table.rowAtPoint(e.getPoint())); reveal(e.getPoint()); }
                @Override public void mouseExited(MouseEvent e) { hover(-1); }
            };
            table.addMouseListener(mouse); table.addMouseMotionListener(mouse);
        }
        @Override protected void uninstallListeners() { table.removeMouseListener(mouse); table.removeMouseMotionListener(mouse); super.uninstallListeners(); }
        private void hover(int row) {
            if (row == hover) return;
            int old = hover; hover = row;
            for (int r : new int[] { old, row }) if (r >= 0 && r < table.getRowCount()) table.repaint(0, table.getCellRect(r, 0, true).y, table.getWidth(), table.getRowHeight(r));
        }
        /** A text that does not fit is shown in full under the mouse. */
        private void reveal(Point p) {
            int row = table.rowAtPoint(p), column = table.columnAtPoint(p);
            String text = null;
            if (row >= 0 && column >= 0) {
                Component c = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
                if (c instanceof JLabel && ((JLabel) c).getText() != null && !((JLabel) c).getText().startsWith("<html") && c.getPreferredSize().width + 12 > table.getColumnModel().getColumn(column).getWidth()) text = ((JLabel) c).getText();
            }
            if (!Objects.equals(text, table.getToolTipText())) table.setToolTipText(text == null || text.trim().isEmpty() ? null : text);
        }
    }

    /** The color of a row, for components that are not labels too. */
    public static Color rowColor(JTable table, int row, boolean selected) {
        if (selected) return Theme.SELECTED;
        Object look = table.getUI();
        if (look instanceof Look && ((Look) look).hover == row && table.isEnabled()) return Theme.RAISED;
        return row % 2 == 0 ? Theme.SURFACE : Theme.STRIPE;
    }

    private static final class Cells extends CellRendererPane {
        private final Look look;
        Cells(Look look) { this.look = look; }
        private JTable table() { return (JTable) getParent(); }
        @Override public void paintComponent(Graphics g, Component c, Container p, int x, int y, int w, int h, boolean validate) {
            JTable table = table();
            Point middle = new Point(x + w / 2, y + h / 2);
            int row = table.rowAtPoint(middle);
            boolean selected = row >= 0 && table.isRowSelected(row);
            Color base = rowColor(table, Math.max(0, row), selected);
            if (c instanceof JProgressBar) { Graphics cell = g.create(x, y, w, h); cell.setColor(base); cell.fillRect(0, 0, w, h); Ui.meter(table, cell, (JProgressBar) c, 10, 0, w - 20, h); cell.dispose(); return; }
            if (!(c instanceof JComponent) || c instanceof Custom) { super.paintComponent(g, c, p, x, y, w, h, validate); return; }
            JComponent j = (JComponent) c;
            Color back = j.getBackground(), front = j.getForeground(); Font font = j.getFont(); Border border = j.getBorder(); boolean opaque = j.isOpaque();
            j.setBackground(base);
            // A club color is only readable over its own background, which exists inside a badge.
            if (!Theme.isTone(front)) j.setForeground(Theme.TEXT);
            Layout.Column column = column(table, table.columnAtPoint(middle));
            boolean strong = font != null && (font.isBold() || font.getFamily().contains("Semibold"));
            JLabel label = j instanceof JLabel ? (JLabel) j : null; String text = label == null ? null : label.getText();
            int align = label == null ? 0 : label.getHorizontalAlignment();
            if (text != null && !text.isEmpty()) {
                // Brasfoot writes bold and spaces as HTML, which the table could neither align nor shorten.
                String clean = text.trim();
                if (clean.startsWith("<html>") && !clean.contains("<br") && !clean.contains("<font")) { strong |= clean.contains("<b>"); clean = Ui.plain(clean); }
                if (!clean.equals(text)) label.setText(clean);
            }
            if (label != null && column != null && column.align >= 0) label.setHorizontalAlignment(column.align);
            j.setOpaque(true);
            j.setFont(Theme.font(table.getFont().getSize(), strong));
            int pad = w < 48 ? 3 : 10;
            j.setBorder(BorderFactory.createEmptyBorder(0, pad, 0, pad));
            if (label != null) label.setIconTextGap(8);
            if (label != null && column != null && column.person && label.getText() != null && !label.getText().startsWith("<html>")) label.setText(Ui.brief(label.getFontMetrics(label.getFont()), label.getText(), w - 2 * pad - (label.getIcon() == null ? 0 : label.getIcon().getIconWidth() + 8)));
            if (Theme.isData(back) && label != null && label.getText() != null && !label.getText().isEmpty() && column != null && column.badge) {
                g.setColor(base); g.fillRect(x, y, w, h);
                int bw = Math.min(w - 4, label.getPreferredSize().width - 2 * pad + 16), bh = Math.min(22, h - 6), at = label.getHorizontalAlignment();
                int bx = at == SwingConstants.LEADING || at == SwingConstants.LEFT ? x + 4 : at == SwingConstants.TRAILING || at == SwingConstants.RIGHT ? x + w - bw - 4 : x + (w - bw) / 2;
                Graphics2D a = Icons.smooth(g); a.setColor(back); a.fillRoundRect(bx, y + (h - bh) / 2, bw, bh, 8, 8); a.dispose();
                label.setOpaque(false); label.setForeground(Theme.over(back, front)); label.setFont(Theme.font(table.getFont().getSize(), true)); label.setHorizontalAlignment(SwingConstants.CENTER); label.setBorder(null);
                super.paintComponent(g, c, p, bx, y, bw, h, validate);
            } else super.paintComponent(g, c, p, x, y, w, h, validate);
            j.setBackground(back); j.setForeground(front); j.setFont(font); j.setBorder(border); j.setOpaque(opaque);
            if (label != null) { label.setText(text); label.setHorizontalAlignment(align); }
        }
    }
    /** Whether the column has names of people, which are written short when the room is small. */
    static boolean people(JTable table, int column) { Layout.Column c = column(table, column); return c != null && c.person; }
    private static Layout.Column column(JTable table, int column) {
        Object layout = table.getClientProperty(LAYOUT);
        return layout instanceof Layout && column >= 0 && column < table.getColumnCount() ? ((Layout) layout).of(table.convertColumnIndexToModel(column)) : null;
    }
    /** A cell that paints itself completely. */
    public interface Custom {}

    /** The header follows the alignment of the column and explains its abbreviations. */
    private static final class Header implements TableCellRenderer {
        private final TableCellRenderer base;
        Header(TableCellRenderer base) { this.base = base; }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            Component c = base.getTableCellRendererComponent(table, value, false, false, row, column);
            if (!(c instanceof JLabel) || table == null) return c;
            JLabel label = (JLabel) c;
            int align = SwingConstants.LEADING;
            if (table.getRowCount() > 0 && column < table.getColumnCount()) {
                Component cell = table.prepareRenderer(table.getCellRenderer(0, column), 0, column);
                if (cell instanceof JLabel) align = ((JLabel) cell).getHorizontalAlignment();
            }
            Layout.Column mine = column(table, column);
            if (mine != null && mine.align >= 0) align = mine.align;
            label.setHorizontalAlignment(align);
            label.setFont(Theme.font(Theme.CAPTION, true)); label.setForeground(Theme.MUTED);
            int pad = column < table.getColumnCount() && table.getColumnModel().getColumn(column).getWidth() < 48 ? 3 : 10;
            label.setBorder(BorderFactory.createEmptyBorder(0, pad, 0, pad));
            label.setToolTipText(mine == null ? null : mine.hint);
            return label;
        }
    }
}
