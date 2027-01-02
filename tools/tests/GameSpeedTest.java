package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.Clip;
import javax.swing.*;

/** Changing screens must not wait for the disk, for a sound or for the automatic save. */
public final class GameSpeedTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    /** Runs first: at this point no game class was used yet. */
    static void warmUp()throws Exception{
        List<String> classes;try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(GameSpeedTest.class.getResourceAsStream("warm-up.txt"),"UTF-8"))){classes=in.lines().collect(java.util.stream.Collectors.toList());}
        check(classes.containsAll(Arrays.asList("best.f","a.eg","mods.Shell")),"The list covers the career and the mod");
        GameSpeed.warmUp(new JPanel());
        for(Thread t:Thread.getAllStackTraces().keySet())if(t.getName().startsWith("enhanced-warm-up"))t.join(30000);
        Field access=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");access.setAccessible(true);sun.misc.Unsafe unsafe=(sun.misc.Unsafe)access.get(null);
        for(String name:new String[]{"best.f","best.ah","best.S","a.eg","a.dV","a.bz","c.a"})
            check(unsafe.shouldBeInitialized(Class.forName(name,false,GameSpeedTest.class.getClassLoader())),"Warming up must not run "+name);
    }

    static void backgrounds(Path folder)throws Exception{
        File file=folder.resolve("img/f01.jpg").toFile();file.getParentFile().mkdirs();
        JPanel screen=new components.E(null,0);screen.setSize(80,60);
        picture(file,40,1000);Object first=paint(screen);
        check(first!=null&&first==paint(screen),"The background is decoded once, not on every repaint");
        picture(file,50,2000);check(((BufferedImage)paint(screen)).getWidth()==50,"A replaced picture shows up right away");
        Files.delete(file.toPath());paint(screen);
    }
    private static void picture(File file,int width,long time)throws Exception{ImageIO.write(new BufferedImage(width,30,BufferedImage.TYPE_INT_RGB),"jpg",file);file.setLastModified(time*1000);}
    private static Object paint(JComponent screen)throws Exception{Graphics g=new BufferedImage(80,60,BufferedImage.TYPE_INT_RGB).getGraphics();screen.paint(g);g.dispose();return TransferNegotiation.field(screen,"DH");}

    /** Leaving the results screen used to freeze for 2 s when the final whistle was still playing. */
    static void sounds()throws Exception{
        List<String> calls=Collections.synchronizedList(new ArrayList<>());CountDownLatch released=new CountDownLatch(1);Thread caller=Thread.currentThread();
        Clip clip=(Clip)Proxy.newProxyInstance(GameSpeedTest.class.getClassLoader(),new Class<?>[]{Clip.class},(proxy,method,args)->{
            calls.add(method.getName()+(Thread.currentThread()==caller?" now":" later"));
            if(method.getName().equals("close")){Thread.sleep(2000);released.countDown();}
            return null;});
        Field clips=a.dV.class.getDeclaredField("He");clips.setAccessible(true);((Clip[])clips.get(null))[0]=clip;
        long start=System.nanoTime();a.dV.qb();long wait=(System.nanoTime()-start)/1000000;
        check(wait<500,"Leaving the match waited "+wait+" ms for a sound");
        check(calls.contains("stop now"),"The sound stops at once");
        check(((Clip[])clips.get(null))[0]==null,"The next match opens its own sounds");
        check(released.await(10,TimeUnit.SECONDS)&&calls.contains("close later"),"The sound is still released");
    }

    /** The desktop must not show through between the launcher and the first screen. */
    static void firstScreen(){
        final int[] painted={0};JPanel screen=new JPanel(){protected void paintComponent(Graphics g){super.paintComponent(g);if(isShowing())painted[0]++;}};
        JFrame frame=new JFrame();frame.setUndecorated(true);frame.setOpacity(0f);
        try{
            GameSpeed.showFrame(frame,true);check(!frame.isVisible(),"An empty window waits for its first screen");
            frame.add(screen);frame.setSize(320,200);
            GameSpeed.showFrame(frame,true);check(frame.isVisible()&&painted[0]>0,"The window opens with its screen already painted");
            GameSpeed.showFrame(frame,false);check(!frame.isVisible(),"The game can still hide its window");
        }finally{frame.dispose();}
    }

    static void texts()throws Exception{
        String name="/arquivos/ok_bra.txt";byte[] original=bytes(best.M.class.getResourceAsStream(name));
        for(int i=0;i<2;i++)check(original.length>0&&Arrays.equals(original,bytes(GameSpeed.resource(best.M.class,name))),"Kept texts are the original ones");
        check(GameSpeed.resource(best.M.class,"/arquivos/none.txt")==null,"A missing text stays missing");
    }
    private static byte[] bytes(java.io.InputStream in)throws Exception{java.io.ByteArrayOutputStream all=new java.io.ByteArrayOutputStream();for(int b;(b=in.read())>=0;)all.write(b);in.close();return all.toByteArray();}

    /** Only an automatic save that takes a while is announced; one that was asked for always is. */
    static void automaticSave(){
        JPanel saving=new a.hz(new JDialog(),"Salvando jogo...",false);View quick=new View(saving),asked=new View(saving);
        GameSpeed.autoSaving=true;
        try{GameSpeed.beforeShow(quick);}finally{GameSpeed.autoSaving=false;}
        GameSpeed.beforeShow(asked);
        check(quick.delay==GameSpeed.NOTICE_DELAY&&asked.delay==0,"Notices of "+quick.delay+" and "+asked.delay+" ms");
    }

    public static void main(String[]args)throws Exception{
        Path folder=Files.createTempDirectory("brasfoot-speed-");System.setProperty("user.dir",folder.toString());Files.createDirectory(folder.resolve("sav"));
        Thread limit=new Thread(()->{try{Thread.sleep(60000);}catch(InterruptedException e){return;}System.err.println("Game speed: a check is stuck waiting.");Runtime.getRuntime().halt(1);});limit.setDaemon(true);limit.start();
        warmUp();
        final Throwable[] error={null};
        SwingUtilities.invokeAndWait(()->{try{Fixtures.startGame("velocidade");backgrounds(folder);sounds();firstScreen();texts();automaticSave();}catch(Throwable t){error[0]=t;}});
        if(error[0]!=null){error[0].printStackTrace();System.exit(1);}
        System.out.println("Velocidade: disco, sons, salvamento automático e preparação não seguram a troca de tela.");System.exit(0);
    }
    private GameSpeedTest(){}
}
