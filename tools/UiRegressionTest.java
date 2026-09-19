package mods;

import best.ah;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Visual and interaction-state regression checks for every UI introduced by the mod. */
public final class UiRegressionTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void layout(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container)layout((Container)child);}
    static BufferedImage render(Component c,String path)throws Exception{layout((Container)c);BufferedImage image=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.MAGENTA);g.fillRect(0,0,image.getWidth(),image.getHeight());c.paint(g);g.dispose();ImageIO.write(image,"png",new File(path));return image;}
    static void checkDarkSurface(BufferedImage image,String screen){int bright=0,total=image.getWidth()*image.getHeight();for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){Color c=new Color(image.getRGB(x,y));if(c.getRed()>235&&c.getGreen()>235&&c.getBlue()>235)bright++;}check(bright<total/50,screen+" contains an unexpected light surface ("+bright+" pixels)");}
    static JButton button(Container c,String text){for(Component child:c.getComponents()){if(child instanceof JButton&&text.equals(((JButton)child).getText()))return(JButton)child;if(child instanceof Container){JButton found=button((Container)child,text);if(found!=null)return found;}}return null;}
    static Object wrap(ah raw)throws Exception{Class<?> type=Class.forName("mods.SponsorshipLauncher$Club");Constructor<?> ctor=type.getDeclaredConstructor(Object.class);ctor.setAccessible(true);return ctor.newInstance(raw);}
    static Object contract(String brand)throws Exception{Class<?> type=Class.forName("mods.SponsorshipLauncher$Contract");Constructor<?> ctor=type.getDeclaredConstructor(String.class,long.class,int.class,int.class,int.class);ctor.setAccessible(true);return ctor.newInstance(brand,1000L,2,1,1);}
    static void sponsor()throws Exception{
        ah raw=new ah();raw.bX(139);raw.e(10000);raw.setNivel(3);raw.setReputacao(3);TransferNegotiation.field(raw,"mV","São Paulo");Object club=wrap(raw);
        Class<?> dialogType=Class.forName("mods.SponsorshipLauncher$SponsorshipDialog");Constructor<?> ctor=dialogType.getDeclaredConstructor(Frame.class,club.getClass());ctor.setAccessible(true);JDialog dialog=(JDialog)ctor.newInstance(null,club);
        try{dialog.setSize(880,780);dialog.getContentPane().setSize(880,780);SwingUtilities.updateComponentTreeUI(dialog);layout(dialog.getContentPane());check(dialog.getContentPane().isOpaque(),"Sponsor root must paint the dark window background");JButton accept=button(dialog,"Assinar patrocínio");check(accept!=null&&!accept.isEnabled(),"Sponsor action starts disabled");Field offersField=dialogType.getDeclaredField("offers");offersField.setAccessible(true);JList<?> offers=(JList<?>)offersField.get(dialog);offers.setSelectedIndex(0);check(accept.isEnabled(),"Selecting offer enables sponsor action");checkDarkSurface(render(dialog.getContentPane(),"tools/ui-analysis/sponsorship.png"),"Sponsorship screen");
            Class<?> store=Class.forName("mods.SponsorshipLauncher$Store");Method save=store.getDeclaredMethod("save",club.getClass(),contract("x").getClass());save.setAccessible(true);save.invoke(null,club,contract("Spotify"));Method refresh=dialogType.getDeclaredMethod("refresh");refresh.setAccessible(true);refresh.invoke(dialog);check(!accept.isEnabled(),"Active contract disables sponsor action");}
        finally{dialog.dispose();}
    }
    static void launcher()throws Exception{new best.M(true);JFrame frame=new a.gq();try{ModUi.installLauncher(frame);frame.setSize(680,500);frame.getContentPane().setSize(680,500);SwingUtilities.updateComponentTreeUI(frame);layout(frame.getContentPane());check(button(frame,"Novo jogo")!=null&&button(frame,"Jogo salvo")!=null&&button(frame,"Editor")!=null,"Launcher keeps all primary actions");checkDarkSurface(render(frame.getContentPane(),"tools/ui-analysis/launcher.png"),"Launcher");}finally{frame.dispose();}}
    public static void main(String[]args)throws Exception{System.setProperty("user.dir",java.nio.file.Files.createTempDirectory("brasfoot-ui-test-").toString());c.a.SR=new best.f();c.a.SR.k(1);c.a.SR.bs().setTc("ui-test");final Throwable[] error={null};SwingUtilities.invokeAndWait(()->{try{launcher();sponsor();}catch(Throwable t){error[0]=t;}});if(error[0]!=null){error[0].printStackTrace();System.exit(1);}System.out.println("UI: launcher, sponsorship states and rendered previews passed.");System.exit(0);}
    private UiRegressionTest(){}
}
