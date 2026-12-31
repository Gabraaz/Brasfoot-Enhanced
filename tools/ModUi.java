package mods;

import java.awt.*;
import java.awt.event.*;
import java.lang.reflect.Field;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;

/** Visual language shared by every interface added by Brasfoot Enhanced. */
public final class ModUi {
    public static final Color BG=new Color(0x14191b),SURFACE=new Color(0x202729),SURFACE_ALT=new Color(0x293234);
    public static final Color TEXT=new Color(0xeef3ef),MUTED=new Color(0xa7b4ae),ACCENT=new Color(0xafe35b);
    public static final Color BORDER=new Color(0x3c4945),SUCCESS=ACCENT,WARNING=new Color(0xf4c475),DANGER=new Color(0xff928b);
    private static final String MARK="enhanced.ui.styled",FIT="enhanced.ui.fit"; private static boolean installed;
    private ModUi(){}
    public static Font font(int size,boolean bold){return new Font("Segoe UI",bold?Font.BOLD:Font.PLAIN,size);}
    public static JPanel panel(LayoutManager l){JPanel p=new JPanel(l);p.setOpaque(false);p.putClientProperty(MARK,true);return p;}
    public static JPanel card(LayoutManager l,int pad){JPanel p=new RoundPanel(l);p.setBorder(BorderFactory.createEmptyBorder(pad,pad,pad,pad));p.putClientProperty(MARK,true);return p;}
    private static final class RoundPanel extends JPanel{RoundPanel(LayoutManager l){super(l);setOpaque(false);}protected void paintComponent(Graphics g){Graphics2D a=g2(g);a.setColor(SURFACE);a.fillRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);a.setColor(BORDER);a.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);a.dispose();}}
    public static JLabel label(String s,int n,Color c){JLabel l=new JLabel(s);l.setFont(font(n,false));l.setForeground(c);l.putClientProperty(MARK,true);return l;}
    public static JLabel title(String s){JLabel l=label(s,24,TEXT);l.setFont(font(24,true));return l;}
    public static JLabel muted(String s){return label(s,12,MUTED);}
    public static JTextArea paragraph(String s){JTextArea a=new TransparentTextArea(s);a.setEditable(false);a.setFocusable(false);a.setLineWrap(true);a.setWrapStyleWord(true);a.setFont(font(13,false));a.setForeground(MUTED);a.setBorder(null);a.putClientProperty(MARK,true);return a;}
    /** Keeps descriptive copy transparent even when Brasfoot changes LookAndFeel after startup. */
    private static final class TransparentTextArea extends JTextArea{
        TransparentTextArea(String text){super(text);keepTransparent();}
        public void updateUI(){super.updateUI();keepTransparent();}
        private void keepTransparent(){setOpaque(false);setBackground(new Color(0,0,0,0));}
    }
    public static JPanel header(String eyebrow,String heading,String subtitle){JPanel p=panel(new BorderLayout(0,7)),t=panel(new GridLayout(0,1,0,4));JLabel e=label(eyebrow.toUpperCase(),11,ACCENT);e.setFont(font(11,true));t.add(e);t.add(title(heading));p.add(t,BorderLayout.NORTH);p.add(paragraph(subtitle),BorderLayout.CENTER);return p;}
    public static JButton button(String s,String variant){JButton b=new ModernButton(s);styleButton(b,variant);return b;}
    public static void styleButton(AbstractButton b,String v){b.putClientProperty(MARK,true);b.putClientProperty("enhanced.variant",v);b.setUI(new ModernButtonUI());b.setFont(font(13,true));b.setForeground("primary".equals(v)?BG:TEXT);b.setContentAreaFilled(false);b.setBorder(new RoundedBorder(9,15));b.setFocusPainted(false);b.setRolloverEnabled(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setIconTextGap(8);}
    private static Color buttonColor(AbstractButton b){if(!b.isEnabled())return SURFACE_ALT;String v=String.valueOf(b.getClientProperty("enhanced.variant"));Color c="primary".equals(v)?ACCENT:"danger".equals(v)?new Color(0x633c3b):"quiet".equals(v)?SURFACE:SURFACE_ALT;if(b.getModel().isPressed())return c.darker();return b.getModel().isRollover()?c.brighter():c;}
    /** Preserves the custom paint when Swing refreshes the application's LookAndFeel. */
    private static final class ModernButton extends JButton{
        ModernButton(String text){super(text);}
        public void updateUI(){setUI(new ModernButtonUI());}
    }
    private static final class ModernButtonUI extends BasicButtonUI{public void paint(Graphics g,JComponent c){AbstractButton b=(AbstractButton)c;Graphics2D a=g2(g);a.setColor(buttonColor(b));a.fillRoundRect(1,1,c.getWidth()-3,c.getHeight()-3,12,12);a.dispose();super.paint(g,c);}protected void paintText(Graphics g,AbstractButton b,Rectangle r,String s){g.setFont(b.getFont());String v=String.valueOf(b.getClientProperty("enhanced.variant"));g.setColor(!b.isEnabled()?MUTED:"primary".equals(v)?BG:"accent".equals(v)?ACCENT:TEXT);g.drawString(s,r.x,r.y+g.getFontMetrics().getAscent());}}
    public static final class RoundedBorder extends AbstractBorder{final int y,x;RoundedBorder(int y,int x){this.y=y;this.x=x;}public Insets getBorderInsets(Component c){return new Insets(y,x,y,x);}public Insets getBorderInsets(Component c,Insets i){i.set(y,x,y,x);return i;}public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){Graphics2D a=g2(g);a.setColor(c.hasFocus()?ACCENT:BORDER);a.setStroke(new BasicStroke(c.hasFocus()?2:1));a.drawRoundRect(x+1,y+1,w-3,h-3,12,12);a.dispose();}}
    public static void styleInput(JComponent c){c.putClientProperty(MARK,true);c.setFont(font(14,false));c.setForeground(TEXT);c.setBackground(SURFACE_ALT);c.setBorder(new RoundedBorder(8,10));if(c instanceof JTextComponent){JTextComponent t=(JTextComponent)c;t.setCaretColor(ACCENT);t.setSelectionColor(new Color(0x40533d));t.setSelectedTextColor(TEXT);t.setDisabledTextColor(MUTED);}if(c instanceof JComboBox)((JComboBox<?>)c).setRenderer(new DefaultListCellRenderer(){public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean s,boolean f){super.getListCellRendererComponent(l,v,i,s,f);setFont(font(14,false));setBorder(BorderFactory.createEmptyBorder(7,9,7,9));setBackground(s?new Color(0x40533d):SURFACE_ALT);setForeground(l.isEnabled()?TEXT:MUTED);return this;}});if(c instanceof JSpinner){JComponent e=((JSpinner)c).getEditor();if(e instanceof JSpinner.DefaultEditor){JFormattedTextField f=((JSpinner.DefaultEditor)e).getTextField();f.setFont(font(14,false));f.setForeground(TEXT);f.setBackground(SURFACE_ALT);f.setCaretColor(ACCENT);}}}
    public static JScrollPane scroll(Component c){JScrollPane s=new JScrollPane(c);s.setBorder(null);s.setOpaque(false);s.getViewport().setOpaque(false);styleScrollPane(s);return s;}
    public static void styleScrollPane(JScrollPane s){styleScrollBar(s.getVerticalScrollBar());styleScrollBar(s.getHorizontalScrollBar());s.getVerticalScrollBar().setUnitIncrement(22);}
    private static void styleScrollBar(JScrollBar bar){bar.setUI(new DarkScrollBarUI());bar.setOpaque(true);bar.setBackground(BG);bar.setPreferredSize(new Dimension(10,10));bar.setUnitIncrement(22);}
    private static final class DarkScrollBarUI extends BasicScrollBarUI{protected void configureScrollBarColors(){trackColor=BG;thumbColor=BORDER;thumbDarkShadowColor=BORDER;thumbHighlightColor=SURFACE_ALT;thumbLightShadowColor=SURFACE_ALT;}protected JButton createDecreaseButton(int o){return zeroButton();}protected JButton createIncreaseButton(int o){return zeroButton();}private JButton zeroButton(){JButton b=new JButton();b.setPreferredSize(new Dimension(0,0));b.setMinimumSize(new Dimension(0,0));b.setMaximumSize(new Dimension(0,0));return b;}protected void paintThumb(Graphics g,JComponent c,Rectangle r){if(!c.isEnabled()||r.width<=0||r.height<=0)return;Graphics2D a=g2(g);a.setColor(thumbColor);a.fillRoundRect(r.x+2,r.y+2,Math.max(3,r.width-4),Math.max(3,r.height-4),8,8);a.dispose();}}
    public static void fitDialog(JDialog d,int w,int h){Rectangle r=usable(d);d.setMinimumSize(new Dimension(Math.min(480,r.width),Math.min(360,r.height)));d.setSize(Math.min(w,r.width),Math.min(h,r.height));d.setLocation(r.x+(r.width-d.getWidth())/2,r.y+(r.height-d.getHeight())/2);d.setResizable(true);d.getContentPane().setBackground(BG);}
    public static void bindEscape(JDialog d,Runnable close){d.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),"close");d.getRootPane().getActionMap().put("close",new AbstractAction(){public void actionPerformed(ActionEvent e){close.run();}});}
    public static Rectangle usable(Component c){GraphicsConfiguration gc=c.getGraphicsConfiguration();if(gc==null)gc=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();Rectangle r=new Rectangle(gc.getBounds());Insets i=Toolkit.getDefaultToolkit().getScreenInsets(gc);r.x+=i.left;r.y+=i.top;r.width-=i.left+i.right;r.height-=i.top+i.bottom;return r;}
    public static void styleTree(Component c){if(c instanceof JComponent&&!Boolean.TRUE.equals(((JComponent)c).getClientProperty(MARK))){JComponent j=(JComponent)c;j.putClientProperty(MARK,true);if(c instanceof JButton)styleButton((JButton)c,"secondary");else if(c instanceof JTextComponent||c instanceof JSpinner||c instanceof JComboBox)styleInput(j);else if(c instanceof JLabel){c.setFont(font(13,false));c.setForeground(TEXT);}else if(c instanceof JList){c.setBackground(SURFACE);c.setForeground(TEXT);((JList<?>)c).setSelectionBackground(new Color(0x40533d));((JList<?>)c).setSelectionForeground(TEXT);}else if(c instanceof JProgressBar){c.setForeground(ACCENT);c.setBackground(SURFACE_ALT);}else if(c instanceof JPanel)c.setBackground(BG);}if(c instanceof Container)for(Component x:((Container)c).getComponents())styleTree(x);}
    public static Icon icon(final String name,final int size){return new Icon(){public int getIconWidth(){return size;}public int getIconHeight(){return size;}public void paintIcon(Component c,Graphics g,int x,int y){Graphics2D a=g2(g);a.translate(x,y);a.scale(size/24d,size/24d);a.setColor(c.isEnabled()?c.getForeground():MUTED);a.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));if("close".equals(name)){a.drawLine(6,6,18,18);a.drawLine(18,6,6,18);}else if("check".equals(name)){a.drawLine(4,12,9,17);a.drawLine(9,17,20,6);}else if("shield".equals(name))a.drawPolygon(new int[]{12,21,19,12,5,3},new int[]{2,6,15,22,15,6},6);else if("wallet".equals(name)){a.drawRoundRect(3,6,18,14,3,3);a.drawRect(14,11,7,5);}else{a.drawLine(4,12,20,12);a.drawLine(14,6,20,12);a.drawLine(14,18,20,12);}a.dispose();}};}
    private static Graphics2D g2(Graphics g){Graphics2D a=(Graphics2D)g.create();a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);return a;}
    public static void styleToolbar(JToolBar bar){bar.setFloatable(false);bar.setBackground(BG);bar.setBorder(BorderFactory.createEmptyBorder(4,6,4,6));for(Component c:bar.getComponents())if(c instanceof JButton){JButton b=(JButton)c;styleButton(b,"Patrocínio".equals(b.getText())?"accent":"quiet");b.setBorder(new RoundedBorder(5,8));b.setFont(font(12,true));b.setFocusable(true);if("Patrocínio".equals(b.getText()))b.setIcon(icon("shield",17));}}
    /**
     * Gives every window its final look while it is still off screen. Hierarchy events are synchronous; WINDOW_OPENED
     * only arrives after the native look may already have been painted, so it is just a safety net.
     */
    public static void install(){
        if(installed)return;installed=true;
        Toolkit.getDefaultToolkit().addAWTEventListener(e->{
            if(!(e.getSource() instanceof Window))return;
            Window w=(Window)e.getSource();
            if(e.getID()==WindowEvent.WINDOW_OPENED||e.getID()==HierarchyEvent.HIERARCHY_CHANGED&&w.isDisplayable()&&!isHooked(w))prepareWindow(w);
        },AWTEvent.HIERARCHY_EVENT_MASK|AWTEvent.WINDOW_EVENT_MASK);
    }
    /** Brasfoot keeps changing the launcher (a.gq) and the editor (d.n) after realizing them: prepareFrame handles both. */
    private static boolean isHooked(Window w){String name=w.getClass().getName();return name.equals("a.gq")||name.equals("d.n");}
    /** Hooked by PatchTransfers where Brasfoot finishes building the launcher and the editor. */
    public static void prepareFrame(Object frame){prepareWindow((Window)frame);}
    private static void prepareWindow(Window w){
        try{
            if(w.getClass().getName().equals("a.gq")){installLauncher((JFrame)w);GameSpeed.warmUp(((JFrame)w).getRootPane());return;}
            if(!(w instanceof RootPaneContainer))return;
            JRootPane root=((RootPaneContainer)w).getRootPane();Container content=root.getContentPane();
            // Windows fills a new window with this color until Swing paints it: a light one would flash.
            if(w instanceof JDialog||w instanceof JFrame)w.setBackground(BG);
            if(content.getComponentCount()==0)return;
            styleNative(content);
            if(content.getComponent(0) instanceof JComponent)GameSpeed.beforeShow(w,(JComponent)content.getComponent(0));
            Object fit=root.getClientProperty(FIT);
            if(fit instanceof Dimension&&w instanceof JDialog){root.putClientProperty(FIT,null);fitDialog((JDialog)w,((Dimension)fit).width,((Dimension)fit).height);}
        }catch(Throwable error){error.printStackTrace();/* Styling must never stop the game from opening a window. */}
    }
    /** Brasfoot sets its own dialog size after building the content; this one is applied last, right before the first frame. */
    public static void fitBeforeShow(JDialog d,int w,int h){
        if(d.isShowing())fitDialog(d,w,h);else d.getRootPane().putClientProperty(FIT,new Dimension(w,h));
    }
    /** Keeps the generic native styling away from a component that already has a dedicated design. */
    static void markStyled(JComponent c){c.putClientProperty(MARK,true);}
    private static void styleNative(Component c){if(c instanceof JComponent){JComponent j=(JComponent)c;if(Boolean.TRUE.equals(j.getClientProperty(MARK)))return;j.putClientProperty(MARK,true);if(c instanceof JButton){Insets inset=j.getInsets();styleButton((JButton)c,"secondary");
            // Combo boxes derive their own height and text area from the arrow button, so it keeps its compact padding.
            if(c.getParent() instanceof JComboBox)j.setBorder(BorderFactory.createEmptyBorder(inset.top,inset.left,inset.bottom,inset.right));
        }else if(c instanceof JTable){JTable t=(JTable)c;t.setBackground(SURFACE);t.setForeground(TEXT);t.setGridColor(BORDER);t.setSelectionBackground(new Color(0x40533d));t.setSelectionForeground(TEXT);JTableHeader h=t.getTableHeader();if(h!=null){h.setBackground(SURFACE_ALT);h.setForeground(TEXT);h.setFont(font(12,true));}}else if(c instanceof JTextComponent){c.setBackground(SURFACE_ALT);c.setForeground(TEXT);}else if(c instanceof JList){c.setBackground(SURFACE);c.setForeground(TEXT);}Border b=j.getBorder();if(b instanceof TitledBorder){((TitledBorder)b).setTitleColor(MUTED);((TitledBorder)b).setTitleFont(font(12,true));}}if(c instanceof Container)for(Component x:((Container)c).getComponents())styleNative(x);}
    /** Re-composes the native launcher while forwarding every original click listener. */
    public static void installLauncher(JFrame f){if(Boolean.TRUE.equals(f.getRootPane().getClientProperty("enhanced.launcher")))return;String[] names={"aft","afx","afs","afu","afw"},titles={"Novo jogo","Jogo salvo","Editor","Registrar jogo","Sair"},hints={"Comece uma nova história no futebol.","Continue uma carreira salva.","Gerencie clubes e jogadores da base.","Acesse o registro do Brasfoot.","Feche o jogo."};JLabel[] source=new JLabel[5];try{for(int i=0;i<5;i++){Field field=f.getClass().getDeclaredField(names[i]);field.setAccessible(true);source[i]=(JLabel)field.get(f);}}catch(Exception e){return;}JPanel root=new JPanel(new BorderLayout(22,18));root.setBackground(BG);root.setBorder(new CompoundBorder(new LineBorder(BORDER),BorderFactory.createEmptyBorder(24,28,22,28)));JPanel head=header("REAL BRASFOOT · 2026","Brasfoot Enhanced","Construa o próximo capítulo do seu clube.");root.add(head,BorderLayout.NORTH);JPanel menu=panel(new GridLayout(3,1,0,10));for(int i=0;i<3;i++){JPanel row=card(new BorderLayout(16,0),13);JButton action=launcherButton(source[i],titles[i],i==0?"primary":"secondary");action.setPreferredSize(new Dimension(165,42));row.add(action,BorderLayout.WEST);row.add(paragraph(hints[i]),BorderLayout.CENTER);menu.add(row);}root.add(menu,BorderLayout.CENTER);JPanel footer=panel(new BorderLayout());if(source[3].isVisible())footer.add(launcherButton(source[3],titles[3],"quiet"),BorderLayout.WEST);footer.add(launcherButton(source[4],titles[4],"quiet"),BorderLayout.EAST);root.add(footer,BorderLayout.SOUTH);f.setContentPane(root);f.setTitle("Brasfoot Enhanced");f.getRootPane().putClientProperty("enhanced.launcher",true);
        // Brasfoot still calls setSize(532,300) before showing this frame; the minimum size keeps ours from the first frame on.
        Rectangle r=usable(f);Dimension size=new Dimension(Math.min(680,r.width),Math.min(500,r.height));f.setMinimumSize(size);f.setSize(size);f.setLocation(r.x+(r.width-size.width)/2,r.y+(r.height-size.height)/2);f.validate();
        MouseAdapter drag=new MouseAdapter(){Point p;public void mousePressed(MouseEvent e){p=e.getPoint();}public void mouseDragged(MouseEvent e){if(p!=null){Point s=e.getLocationOnScreen();f.setLocation(s.x-p.x,s.y-p.y);}}};head.addMouseListener(drag);head.addMouseMotionListener(drag);}
    private static JButton launcherButton(JLabel source,String text,String variant){JButton b=button(text,variant);b.setEnabled(source.isEnabled());b.addActionListener(e->{MouseEvent event=new MouseEvent(source,MouseEvent.MOUSE_CLICKED,System.currentTimeMillis(),0,1,1,1,false,MouseEvent.BUTTON1);for(MouseListener l:source.getMouseListeners())l.mouseClicked(event);});return b;}
}
