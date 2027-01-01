package mods;

import java.awt.*;
import java.lang.reflect.*;
import java.util.ArrayList;
import javax.swing.*;

/** The native look must never reach the screen: real game windows are built and checked before being shown. */
public final class FirstFrameTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Object call(Object owner,String name)throws Exception{Method m=owner.getClass().getDeclaredMethod(name);m.setAccessible(true);return m.invoke(owner);}

    /** Repeats what best.h2.main does between building and showing the launcher. */
    static void launcher(){
        JFrame frame=new a.gq();
        try{
            check(Boolean.TRUE.equals(frame.getRootPane().getClientProperty("enhanced.launcher")),"Launcher leaves its constructor already redesigned");
            boolean offered=((JLabel)TransferNegotiation.field(frame,"afu")).isVisible();
            check(offered==(UiRegressionTest.button(frame,"Registrar jogo")!=null),"Registration is offered only when Brasfoot offers it");
            frame.pack();frame.setSize(532,300);
            Rectangle usable=ModUi.usable(frame);
            check(frame.getWidth()==Math.min(680,usable.width)&&frame.getHeight()==Math.min(500,usable.height),"Native resize must not shrink the launcher");
        }finally{frame.dispose();}
    }

    /** The real career screen over a made-up club. */
    static JPanel career(JFrame frame,best.F... squad)throws Exception{
        best.ah club=new best.ah(),rival=new best.ah();best.al league=new best.al("Paulista");best.I match=new best.I();
        for(best.ah team:new best.ah[]{club,rival}){team.N(new ArrayList());team.h(league);TransferNegotiation.field(team,"mV","Clube");}
        for(best.F player:squad){player.n(club);club.kc().add(player);}
        league.z(club);match.s(club);match.t(rival);TransferNegotiation.field(match,"fx",new f.A());best.f.a(club,match);
        return new a.eg(frame);
    }

    static void careerScreen()throws Exception{
        JPanel screen=career(null);
        check(Boolean.TRUE.equals(screen.getClientProperty("enhanced.main.dashboard")),"Career screen leaves its constructor already redesigned");
        check(UiRegressionTest.button((Container)TransferNegotiation.field(screen,"ve"),"Patrocínio")!=null,"Sponsorship button is there from the first frame");
        JTable roster=(JTable)TransferNegotiation.field(screen,"Iy");int row=roster.getRowHeight();Color selection=roster.getSelectionBackground();
        call(screen,"qA");
        check(roster.getRowHeight()==row&&roster.getSelectionBackground().equals(selection),"Rebuilding the roster keeps the new table");
        JProgressBar confidence=progress((Container)TransferNegotiation.field(screen,"wf"));Color bar=confidence.getForeground();
        call(screen,"qu");
        check(confidence.getForeground().equals(bar)&&screen.getBackground().equals(ModUi.BG),"Changing the club colors keeps the new palette");
    }
    static JProgressBar progress(Container c){for(Component x:c.getComponents()){if(x instanceof JProgressBar)return(JProgressBar)x;if(x instanceof Container){JProgressBar found=progress((Container)x);if(found!=null)return found;}}return null;}

    /** addNotify is the step right before a dialog becomes visible. */
    static void dialog(){
        String[] items={"Qualquer"};JComboBox<String> combo=new JComboBox<>(items);JTable table=new JTable(2,2);
        JDialog dialog=new JDialog();
        try{
            JPanel content=new JPanel();content.add(combo);content.add(table);dialog.add(content);
            ModUi.fitBeforeShow(dialog,820,690);dialog.setSize(403,440);dialog.addNotify();
            check(table.getBackground().equals(ModUi.SURFACE),"Dialog is styled while still off screen");
            check(combo.getPreferredSize().height==new JComboBox<>(items).getPreferredSize().height,"Styling must not push the native layout around a combo box");
            Rectangle usable=ModUi.usable(dialog);
            check(dialog.getWidth()==Math.min(820,usable.width)&&dialog.getHeight()==Math.min(690,usable.height),"Negotiation opens at its final size");
        }finally{dialog.dispose();}
    }

    static void startGame(){new best.M(true);c.a.SR=new best.f();c.a.SR.k(1);c.a.SR.l(0);c.a.SR.R().add(new best.a());c.a.SR.bs().setTc("first-frame-test");c.a.SR.d("first-frame-test");ModUi.install();}
    static void scenario()throws Exception{
        startGame();launcher();careerScreen();dialog();
        Class.forName("best.n");
        System.out.println("First frame: launcher, career screen and dialogs start in the new look.");
    }
    public static void main(String[]args)throws Exception{
        System.setProperty("user.dir",java.nio.file.Files.createTempDirectory("brasfoot-first-frame-").toString());
        final Throwable[] error={null};SwingUtilities.invokeAndWait(()->{try{scenario();}catch(Throwable t){error[0]=t;}});
        if(error[0]!=null){error[0].printStackTrace();System.exit(1);}System.exit(0);
    }
    private FirstFrameTest(){}
}
