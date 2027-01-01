package mods;

import java.awt.*;
import java.lang.reflect.Field;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Responsive composition and visual treatment for Brasfoot's main career screen. */
public final class MainDashboard {
    private static final String MARK = "enhanced.main.dashboard", COUNT = "enhanced.main.count";
    private MainDashboard() {}

    public static boolean install(Component component) {
        if (!(component instanceof JPanel)) return false;
        JPanel screen = (JPanel) component;
        if (Boolean.TRUE.equals(screen.getClientProperty(MARK))) return true;
        try {
            JToolBar navigation = field(screen, "ve", JToolBar.class);
            JPanel club = field(screen, "wf", JPanel.class);
            JButton lineup = field(screen, "HU", JButton.class);
            JComponent player = field(screen, "If", JComponent.class);
            JToolBar shortcuts = field(screen, "Iv", JToolBar.class);
            JLabel squadSize = field(screen, "Ef", JLabel.class);
            JScrollPane rosterScroll = field(screen, "Ix", JScrollPane.class);
            JTable roster = field(screen, "Iy", JTable.class);
            if (navigation == null || club == null || lineup == null || player == null
                    || shortcuts == null || squadSize == null || rosterScroll == null || roster == null) return false;

            themeNavigation(navigation);
            themeClub(club, player, shortcuts, squadSize);
            themeRoster(roster, rosterScroll);
            screen.removeAll();
            screen.setLayout(new BorderLayout());
            screen.setOpaque(true); screen.setBackground(ModUi.BG);
            screen.add(navigation, BorderLayout.NORTH);
            JPanel body = new JPanel(new BorderLayout(16, 0));
            body.setOpaque(true); body.setBackground(ModUi.BG);
            body.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
            body.add(sidebar(club, lineup, player, shortcuts, squadSize), BorderLayout.WEST);
            body.add(rosterArea(roster, rosterScroll), BorderLayout.CENTER);
            screen.add(body, BorderLayout.CENTER);
            screen.putClientProperty(MARK, Boolean.TRUE); ModUi.markStyled(screen);
            screen.revalidate(); screen.repaint();
            return true;
        } catch (Throwable error) { return false; }
    }

    /** Hooked at the end of a.eg.qA(), which rebuilds the roster with the native metrics and colors. */
    public static void refreshRoster(Object target) {
        if (!installed(target)) return;
        try {
            JTable roster = field(target, "Iy", JTable.class);
            themeTable(roster); bindCount(roster);
        } catch (Throwable ignored) { /* Styling must never interrupt the career. */ }
    }

    /** Hooked at the end of a.eg.qu(), which repaints the native club colors. */
    public static void refreshColors(Object target) {
        if (!installed(target)) return;
        try {
            ((JComponent) target).setBackground(ModUi.BG);
            themeClub(field(target, "wf", JPanel.class), field(target, "If", JComponent.class),
                field(target, "Iv", JToolBar.class), field(target, "Ef", JLabel.class));
        } catch (Throwable ignored) { /* Styling must never interrupt the career. */ }
    }

    private static boolean installed(Object target) {
        return target instanceof JComponent && Boolean.TRUE.equals(((JComponent) target).getClientProperty(MARK));
    }

    private static void themeClub(JPanel club, JComponent player, JToolBar shortcuts, JLabel squadSize) {
        themeLegacy(club); themeLegacy(player); themeLegacy(shortcuts);
        player.setBorder(BorderFactory.createEmptyBorder());
        squadSize.setForeground(ModUi.MUTED); squadSize.setFont(ModUi.font(12, true));
    }

    private static JComponent sidebar(JPanel club, JButton lineup, JComponent player,
            JToolBar shortcuts, JLabel squadSize) {
        JPanel stack = new JPanel(); stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false); stack.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 8));
        stack.add(section("VISÃO DO CLUBE")); stack.add(Box.createVerticalStrut(7)); stack.add(wrap(club, 12));
        stack.add(Box.createVerticalStrut(10));
        ModUi.styleButton(lineup, "primary"); lineup.setFont(ModUi.font(13, true));
        lineup.setPreferredSize(new Dimension(324, 44)); lineup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        lineup.setAlignmentX(Component.LEFT_ALIGNMENT); stack.add(lineup); stack.add(Box.createVerticalStrut(14));
        stack.add(section("JOGADOR SELECIONADO")); stack.add(Box.createVerticalStrut(7));
        stack.add(wrap(player, 10)); stack.add(Box.createVerticalStrut(10));
        JPanel tools = ModUi.card(new BorderLayout(8, 0), 8); tools.setAlignmentX(Component.LEFT_ALIGNMENT);
        shortcuts.setFloatable(false); shortcuts.setOpaque(false); shortcuts.setBorder(null);
        tools.add(shortcuts, BorderLayout.CENTER);
        tools.add(squadSize, BorderLayout.EAST); tools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66)); stack.add(tools);
        JScrollPane scroll = ModUi.scroll(stack); scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getViewport().setBackground(ModUi.BG); scroll.setPreferredSize(new Dimension(348, 650));
        scroll.setMinimumSize(new Dimension(310, 300)); return scroll;
    }

    private static JPanel rosterArea(final JTable table, JScrollPane scroll) {
        JPanel area = new JPanel(new BorderLayout(0, 12)); area.setOpaque(false);
        JPanel heading = ModUi.panel(new BorderLayout(12, 0)); JPanel copy = ModUi.panel(new GridLayout(0, 1, 0, 3));
        JLabel title = ModUi.label("Elenco principal", 20, ModUi.TEXT); title.setFont(ModUi.font(20, true));
        copy.add(title); copy.add(ModUi.muted("Escalação, condição física e desempenho do plantel")); heading.add(copy, BorderLayout.WEST);
        final JLabel count = ModUi.label("", 12, ModUi.ACCENT); count.setFont(ModUi.font(12, true)); count.setHorizontalAlignment(SwingConstants.RIGHT);
        heading.add(count, BorderLayout.EAST); table.putClientProperty(COUNT, count); bindCount(table);
        area.add(heading, BorderLayout.NORTH); JPanel tableCard = ModUi.card(new BorderLayout(), 1);
        scroll.setBorder(BorderFactory.createEmptyBorder()); tableCard.add(scroll, BorderLayout.CENTER); area.add(tableCard, BorderLayout.CENTER); return area;
    }

    private static void bindCount(final JTable table){final JLabel count=(JLabel)table.getClientProperty(COUNT);updateCount(count,table);table.getModel().addTableModelListener(new TableModelListener(){public void tableChanged(TableModelEvent e){updateCount(count,table);}});}
    private static void updateCount(JLabel label, JTable table){int n=table.getRowCount();label.setText(n+(n==1?" JOGADOR":" JOGADORES"));}
    private static JPanel wrap(JComponent content,int padding){JPanel card=ModUi.card(new BorderLayout(),padding);card.setAlignmentX(Component.LEFT_ALIGNMENT);card.add(content,BorderLayout.CENTER);Dimension p=content.getPreferredSize();int h=Math.max(80,p==null?160:p.height+padding*2);card.setMaximumSize(new Dimension(Integer.MAX_VALUE,h));return card;}
    private static JLabel section(String text){JLabel l=ModUi.label(text,11,ModUi.ACCENT);l.setFont(ModUi.font(11,true));l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;}

    private static void themeNavigation(JToolBar bar){bar.setFloatable(false);bar.setOpaque(true);bar.setBackground(ModUi.BG);bar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,ModUi.BORDER),BorderFactory.createEmptyBorder(6,16,6,16)));bar.setPreferredSize(new Dimension(900,72));for(Component child:bar.getComponents()){if(child instanceof AbstractButton){AbstractButton b=(AbstractButton)child;ModUi.styleButton(b,"Patrocínio".equals(b.getText())?"accent":"quiet");b.setFont(ModUi.font(11,true));b.setPreferredSize(new Dimension(Math.max(62,b.getPreferredSize().width),58));}else if(child instanceof JToolBar.Separator)((JToolBar.Separator)child).setSeparatorSize(new Dimension(5,50));else if(child instanceof JLabel){JLabel l=(JLabel)child;l.setForeground(ModUi.TEXT);l.setFont(ModUi.font(12,true));l.setBorder(BorderFactory.createEmptyBorder(0,12,0,8));}}}

    private static void themeRoster(JTable table,JScrollPane scroll){themeTable(table);scroll.setOpaque(true);scroll.setBackground(ModUi.BG);scroll.getViewport().setOpaque(true);scroll.getViewport().setBackground(ModUi.BG);ModUi.styleScrollPane(scroll);}
    private static void themeTable(JTable table){table.setOpaque(true);table.setBackground(ModUi.SURFACE);table.setForeground(ModUi.TEXT);table.setFont(ModUi.font(13,false));table.setRowHeight(30);table.setShowGrid(true);table.setShowVerticalLines(false);table.setGridColor(ModUi.BORDER);table.setIntercellSpacing(new Dimension(0,1));table.setSelectionBackground(new Color(0x40533d));table.setSelectionForeground(ModUi.TEXT);table.setFillsViewportHeight(true);table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);table.setRowMargin(0);table.setBorder(null);JTableHeader h=table.getTableHeader();h.setOpaque(true);h.setBackground(ModUi.SURFACE_ALT);h.setForeground(ModUi.TEXT);h.setFont(ModUi.font(11,true));h.setPreferredSize(new Dimension(h.getPreferredSize().width,34));h.setDefaultRenderer(new HeaderRenderer());styleColumns(table);}
    private static void styleColumns(JTable table){if(table.getColumnModel()==null)return;for(int view=0;view<table.getColumnCount();view++){TableColumn c=table.getColumnModel().getColumn(view);String name=String.valueOf(c.getHeaderValue());int model=c.getModelIndex();TableCellRenderer delegate=c.getCellRenderer();if(delegate instanceof DashboardRenderer||delegate instanceof EnergyRenderer)continue;if(delegate==null&&model<table.getModel().getColumnCount())delegate=table.getDefaultRenderer(table.getModel().getColumnClass(model));if(delegate==null)delegate=new DefaultTableCellRenderer();c.setCellRenderer("Energia".equalsIgnoreCase(name)?new EnergyRenderer():new DashboardRenderer(delegate,name));configureWidth(c,name);}}
    private static void configureWidth(TableColumn c,String n){if("Nome".equalsIgnoreCase(n)){c.setPreferredWidth(250);c.setMinWidth(170);return;}if("Energia".equalsIgnoreCase(n)){c.setPreferredWidth(110);c.setMinWidth(90);c.setMaxWidth(145);return;}if("Salário".equalsIgnoreCase(n)||"Passe".equalsIgnoreCase(n)){c.setPreferredWidth(95);c.setMinWidth(72);return;}if("Car.".equalsIgnoreCase(n)){c.setPreferredWidth(90);c.setMinWidth(70);return;}if("Idade".equalsIgnoreCase(n)||"NM".equalsIgnoreCase(n)){c.setPreferredWidth(62);c.setMinWidth(50);c.setMaxWidth(82);return;}if(n.length()<=2){c.setPreferredWidth(44);c.setMinWidth(34);c.setMaxWidth(58);}}

    private static void themeLegacy(Component c){if(c instanceof JPanel){((JPanel)c).setOpaque(false);c.setBackground(ModUi.SURFACE);}else if(c instanceof JLabel){JLabel l=(JLabel)c;l.setOpaque(false);if(isDark(l.getForeground()))l.setForeground(ModUi.TEXT);l.setFont(ModUi.font(Math.max(11,l.getFont().getSize()),l.getFont().isBold()));}else if(c instanceof AbstractButton){ModUi.styleButton((AbstractButton)c,"secondary");c.setFont(ModUi.font(12,true));}else if(c instanceof JProgressBar){JProgressBar p=(JProgressBar)c;p.setForeground(ModUi.ACCENT);p.setBackground(ModUi.SURFACE_ALT);p.setBorderPainted(false);p.setFont(ModUi.font(11,true));}else if(c instanceof JToolBar){JToolBar b=(JToolBar)c;b.setOpaque(false);b.setBackground(ModUi.SURFACE);b.setBorder(null);}if(c instanceof Container)for(Component child:((Container)c).getComponents())themeLegacy(child);}
    private static boolean isDark(Color c){return c==null||c.getRed()+c.getGreen()+c.getBlue()<400;}

    private static final class HeaderRenderer extends DefaultTableCellRenderer{HeaderRenderer(){setHorizontalAlignment(SwingConstants.CENTER);}public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(t,String.valueOf(v).toUpperCase(),s,f,r,c);setOpaque(true);setBackground(ModUi.SURFACE_ALT);setForeground(ModUi.TEXT);setFont(ModUi.font(11,true));setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,1,ModUi.BORDER),BorderFactory.createEmptyBorder(0,7,0,7)));return this;}}
    private static final class DashboardRenderer implements TableCellRenderer{final TableCellRenderer delegate;final String name;DashboardRenderer(TableCellRenderer d,String n){delegate=d;name=n;}public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){Component x=delegate.getTableCellRendererComponent(t,v,s,f,r,c);Color bg=s?t.getSelectionBackground():(r%2==0?ModUi.SURFACE:new Color(0x242c2e));x.setBackground(bg);x.setForeground(s?ModUi.TEXT:grade(v));x.setFont(ModUi.font(12,"Nome".equalsIgnoreCase(name)));if(x instanceof JComponent){((JComponent)x).setOpaque(true);((JComponent)x).setBorder(BorderFactory.createEmptyBorder(0,8,0,8));}if(x instanceof JLabel&&!"Nome".equalsIgnoreCase(name))((JLabel)x).setHorizontalAlignment(SwingConstants.CENTER);return x;}Color grade(Object v){if(!"NM".equalsIgnoreCase(name))return ModUi.TEXT;try{double n=Double.parseDouble(String.valueOf(v).replace(',','.'));return n>=7.5?ModUi.ACCENT:n>=6.5?ModUi.WARNING:ModUi.MUTED;}catch(Exception e){return ModUi.MUTED;}}}
    /** Every cell of the native roster carries the whole player, not the value of its column. */
    private static final class EnergyRenderer extends JProgressBar implements TableCellRenderer{EnergyRenderer(){super(0,100);setStringPainted(true);setBorderPainted(false);setFont(ModUi.font(11,true));}
        /** Dark over the colored part and light over the empty one, so that the number can always be read. */
        public void updateUI(){setUI(new javax.swing.plaf.basic.BasicProgressBarUI(){protected Color getSelectionForeground(){return ModUi.BG;}protected Color getSelectionBackground(){return ModUi.TEXT;}});}
        public Component getTableCellRendererComponent(JTable t,Object v,boolean s,boolean f,int r,int c){int n=v instanceof best.F?((best.F)v).fp():0;setValue(n);setString(n+"%");setForeground(n>=80?ModUi.ACCENT:n>=50?ModUi.WARNING:ModUi.DANGER);setBackground(s?t.getSelectionBackground():(r%2==0?ModUi.SURFACE_ALT:ModUi.SURFACE));setToolTipText("Condição física: "+n+"%");return this;}}
    private static <T>T field(Object target,String name,Class<T> type)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);Object value=f.get(target);return type.isInstance(value)?type.cast(value):null;}
}
