package mods;

import best.ah;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Visual and interaction-state regression checks for every UI introduced by the mod. */
public final class UiRegressionTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void layout(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container)layout((Container)child);}
    static BufferedImage render(Component c,String path)throws Exception{layout((Container)c);BufferedImage image=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.MAGENTA);g.fillRect(0,0,image.getWidth(),image.getHeight());c.paint(g);g.dispose();File file=new File("tools/build/previews",path);file.getParentFile().mkdirs();ImageIO.write(image,"png",file);return image;}
    static void checkDarkSurface(BufferedImage image,String screen){int bright=0,total=image.getWidth()*image.getHeight();for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){Color c=new Color(image.getRGB(x,y));if(c.getRed()>235&&c.getGreen()>235&&c.getBlue()>235)bright++;}check(bright<total/50,screen+" contains an unexpected light surface ("+bright+" pixels)");}
    static JButton button(Container c,String text){for(Component child:c.getComponents()){if(child instanceof JButton&&text.equals(((JButton)child).getText()))return(JButton)child;if(child instanceof Container){JButton found=button((Container)child,text);if(found!=null)return found;}}return null;}
    static Object wrap(ah raw)throws Exception{Class<?> type=Class.forName("mods.SponsorshipLauncher$Club");Constructor<?> ctor=type.getDeclaredConstructor(Object.class);ctor.setAccessible(true);return ctor.newInstance(raw);}
    static Object contract(String brand)throws Exception{Class<?> type=Class.forName("mods.SponsorshipLauncher$Contract");Constructor<?> ctor=type.getDeclaredConstructor(String.class,long.class,int.class,int.class,int.class);ctor.setAccessible(true);return ctor.newInstance(brand,1000L,2,1,1);}
    static void sponsor()throws Exception{
        ah raw=new ah();raw.bX(139);raw.e(10000);raw.setNivel(3);raw.setReputacao(3);TransferNegotiation.field(raw,"mV","São Paulo");Object club=wrap(raw);
        Class<?> dialogType=Class.forName("mods.SponsorshipLauncher$SponsorshipDialog");Constructor<?> ctor=dialogType.getDeclaredConstructor(Frame.class,club.getClass());ctor.setAccessible(true);JDialog dialog=(JDialog)ctor.newInstance(null,club);
        try{dialog.setSize(880,780);dialog.getContentPane().setSize(880,780);SwingUtilities.updateComponentTreeUI(dialog);layout(dialog.getContentPane());check(dialog.getContentPane().isOpaque(),"Sponsor root must paint the dark window background");JButton accept=button(dialog,"Assinar patrocínio");check(accept!=null&&!accept.isEnabled(),"Sponsor action starts disabled");Field offersField=dialogType.getDeclaredField("offers");offersField.setAccessible(true);JList<?> offers=(JList<?>)offersField.get(dialog);offers.setSelectedIndex(0);check(accept.isEnabled(),"Selecting offer enables sponsor action");checkDarkSurface(render(dialog.getContentPane(),"sponsorship.png"),"Sponsorship screen");
            Class<?> store=Class.forName("mods.SponsorshipLauncher$Store");Method save=store.getDeclaredMethod("save",club.getClass(),contract("x").getClass());save.setAccessible(true);save.invoke(null,club,contract("Spotify"));Method refresh=dialogType.getDeclaredMethod("refresh");refresh.setAccessible(true);refresh.invoke(dialog);check(!accept.isEnabled(),"Active contract disables sponsor action");}
        finally{dialog.dispose();}
    }
    static void launcher()throws Exception{new best.M(true);JFrame frame=new a.gq();try{ModUi.installLauncher(frame);frame.setSize(680,500);frame.getContentPane().setSize(680,500);SwingUtilities.updateComponentTreeUI(frame);layout(frame.getContentPane());check(button(frame,"Novo jogo")!=null&&button(frame,"Jogo salvo")!=null&&button(frame,"Editor")!=null,"Launcher keeps all primary actions");checkDarkSurface(render(frame.getContentPane(),"launcher.png"),"Launcher");}finally{frame.dispose();}}
    static void dashboard()throws Exception{DashboardFixture screen=new DashboardFixture();final int[] clicks={0};screen.HU.addActionListener(e->clicks[0]++);check(MainDashboard.install(screen),"Main dashboard installs on the native component contract");screen.setSize(1440,900);layout(screen);check(screen.getLayout() instanceof BorderLayout,"Dashboard uses a responsive outer layout");check(screen.Ix.getWidth()>850,"Roster expands into available desktop width");check(screen.Iy.getTableHeader().getPreferredSize().height==34,"Roster keeps a visible information header");check(screen.Iy.getRowHeight()==30&&screen.Iy.getAutoResizeMode()==JTable.AUTO_RESIZE_ALL_COLUMNS,"Roster table receives modern responsive sizing");screen.HU.doClick();check(clicks[0]==1,"Relocating the lineup action preserves original listeners");checkDarkSurface(render(screen,"main-dashboard.png"),"Main dashboard");screen.setSize(1024,700);layout(screen);check(screen.Ix.getWidth()>550,"Roster remains usable at the minimum supported width");}
    /** Contrast around the number in the middle of the bar: 4.5 is the usual minimum for small text. */
    static double contrast(JProgressBar bar){bar.setSize(140,30);BufferedImage image=new BufferedImage(140,30,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();bar.paint(g);g.dispose();double low=1,high=0;for(int y=8;y<22;y++)for(int x=55;x<85;x++){double l=luminance(new Color(image.getRGB(x,y)));low=Math.min(low,l);high=Math.max(high,l);}return(high+.05)/(low+.05);}
    static double luminance(Color c){double[] v=new double[3];int[] p={c.getRed(),c.getGreen(),c.getBlue()};for(int i=0;i<3;i++){double x=p[i]/255.0;v[i]=x<=.03928?x/12.92:Math.pow((x+.055)/1.055,2.4);}return .2126*v[0]+.7152*v[1]+.0722*v[2];}
    static best.F player(String name,int energy){best.F p=new best.F();p.setNome(name);p.setIdade(25);p.ai(energy);return p;}
    /** On the real career screen every cell carries the whole player, and each column picks its own value from it. */
    static void energy()throws Exception{
        FirstFrameTest.startGame();
        int[] expected={100,63,7};String[] bars=new String[expected.length];
        for(boolean skills:new boolean[]{false,true}){
            c.a.SR.setHabilidadeIndividual(skills);
            JTable roster=(JTable)TransferNegotiation.field(FirstFrameTest.career(null,player("Ana",100),player("Bia",63),player("Caio",7)),"Iy");
            int column=roster.getColumnModel().getColumnIndex("Energia");
            for(int row=0;row<roster.getRowCount();row++){
                best.F shown=(best.F)roster.getValueAt(row,column);JProgressBar bar=(JProgressBar)roster.prepareRenderer(roster.getCellRenderer(row,column),row,column);
                for(int i=0;i<expected.length;i++)if(shown.fp()==expected[i])bars[i]=bar.getString()+"/"+bar.getValue();
            }
            for(int row=0;row<roster.getRowCount();row++)check(contrast((JProgressBar)roster.prepareRenderer(roster.getCellRenderer(row,column),row,column))>=4.5,"The energy number must be readable");
            check(java.util.Arrays.equals(bars,new String[]{"100%/100","63%/63","7%/7"}),"Energy column must show each player's energy: "+java.util.Arrays.toString(bars));
        }
        c.a.SR.setHabilidadeIndividual(false);
    }
    static final class DashboardFixture extends JPanel{
        final JPanel wf=new JPanel();final JButton HU=new JButton("Escalar Time");final JPanel If=new JPanel();final JToolBar Iv=new JToolBar();final JLabel Ef=new JLabel("23/35");final JTable Iy;final JScrollPane Ix;final JToolBar ve=new JToolBar();
        DashboardFixture(){setLayout(new FlowLayout());wf.setPreferredSize(new Dimension(324,245));wf.add(new JLabel("Santos"));JProgressBar confidence=new JProgressBar();confidence.setStringPainted(true);confidence.setValue(92);wf.add(confidence);If.setPreferredSize(new Dimension(324,220));If.add(new JLabel("Gabriel Brazão · Goleiro · 25 anos"));Iv.add(new JButton("Elenco"));Iv.add(new JButton("Prêmios"));String[] columns={"P","P","Nome","L","F","Energia","Salário","Passe","G","Car.","Idade","GC","A","NM"};Object[][] rows=new Object[22][columns.length];for(int r=0;r<rows.length;r++){rows[r]=new Object[]{"G","",r==0?"Gabriel Brazão":"Jogador "+(r+1),"D",58-r%12,player("",r%3==0?100:72-3*r),"180 mil","15M",r%4,"Ref/Col",20+r%15,r%3,r%5,r%4==0?"7,94":"--"};}Iy=new JTable(new DefaultTableModel(rows,columns));Ix=new JScrollPane(Iy);for(String label:new String[]{"Agenda","Seleção","Tabelas","Estádio","Juniores","Times","Procura","Técnicos","História","Patrocínio","Opções"})ve.add(new JButton(label));add(ve);add(wf);add(HU);add(If);add(Iv);add(Ef);add(Ix);}
    }
    public static void main(String[]args)throws Exception{System.setProperty("user.dir",java.nio.file.Files.createTempDirectory("brasfoot-ui-test-").toString());c.a.SR=new best.f();c.a.SR.k(1);c.a.SR.bs().setTc("ui-test");final Throwable[] error={null};SwingUtilities.invokeAndWait(()->{try{launcher();sponsor();dashboard();energy();}catch(Throwable t){error[0]=t;}});if(error[0]!=null){error[0].printStackTrace();System.exit(1);}System.out.println("UI: launcher, sponsorship and responsive main dashboard previews passed.");System.exit(0);}
    private UiRegressionTest(){}
}
