package mods;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.Method;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.Clip;
import javax.swing.*;

/** Removes the waits Brasfoot itself adds to a screen change. PatchTransfers redirects the original calls to here. */
public final class GameSpeed {
    /** An automatic save shorter than this is not announced. */
    static final int NOTICE_DELAY=600;
    /** Every text of the theme uses one of these sizes. */
    private static final int[] SIZES={Theme.CAPTION,Theme.BODY,Theme.CONTROL,Theme.HEADING,18,Theme.SECTION,Theme.TITLE,Theme.NUMBER};
    private static final String[] PICTURES_AHEAD={"vestiario","fundo","tecnico","penalti","campeao"};
    private static final String LETTERS="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 áàâãéêíóôõúçÁÀÂÃÉÊÍÓÔÕÚÇ.,:;!?-+*/()%$&'\"<>·";
    private static final class Picture{final long time,size;final BufferedImage image;Picture(long time,long size,BufferedImage image){this.time=time;this.size=size;this.image=image;}}
    private static final Map<String,Picture> PICTURES=new ConcurrentHashMap<>();
    private static final Map<String,byte[]> TEXTS=new ConcurrentHashMap<>();
    private static final ScheduledExecutorService SOUND=Executors.newSingleThreadScheduledExecutor(task->daemon(task,"enhanced-sound"));
    static boolean autoSaving;
    private static boolean warm;
    private GameSpeed(){}
    private static Thread daemon(Runnable task,String name){Thread t=new Thread(task,name);t.setDaemon(true);return t;}

    /** Brasfoot decodes its backgrounds from disk on every single repaint; one copy is kept until the file changes. */
    public static BufferedImage readImage(File file)throws IOException{
        long time=file.lastModified(),size=file.length();Picture known=PICTURES.get(file.getPath());
        if(known!=null&&known.time==time&&known.size==size)return known.image;
        BufferedImage image=ImageIO.read(file);
        if(image!=null)PICTURES.put(file.getPath(),new Picture(time,size,image));
        return image;
    }

    /** Brasfoot reads its 800+ team files a few bytes at a time, which is most of the wait for a new career and for the editor. */
    public static InputStream buffered(InputStream file){return new BufferedInputStream(file,1<<16);}

    /** Brasfoot reopens two of its texts for every player name it makes up; their bytes are kept instead. */
    public static InputStream resource(Class<?> owner,String name){
        byte[] text=TEXTS.get(name);
        if(text==null)try(InputStream in=owner.getResourceAsStream(name)){
            if(in==null)return null;
            ByteArrayOutputStream all=new ByteArrayOutputStream();byte[] part=new byte[8192];
            for(int n;(n=in.read(part))>0;)all.write(part,0,n);
            TEXTS.put(name,text=all.toByteArray());
        }catch(IOException unreadable){return owner.getResourceAsStream(name);}
        return new ByteArrayInputStream(text);
    }

    /**
     * Closing a clip in its last moments deadlocks with the thread that plays it until a 2 s timeout inside Java.
     * The sound stops right here; its resources are released later, when that thread is idle again.
     */
    public static void closeClip(Clip clip){
        clip.stop();
        SOUND.schedule(clip::close,100,TimeUnit.MILLISECONDS);
    }

    /**
     * Brasfoot opens its window empty, closes the launcher and only then paints, letting the desktop show through in between.
     * Here an empty window waits for its first screen and opens with it already painted.
     */
    public static void showFrame(JFrame frame,boolean visible){
        if(visible&&!frame.isVisible()){
            if(frame.getContentPane().getComponentCount()==0)return;
            frame.validate();
            // The first paint of a screen is by far the slowest one, so it happens off screen.
            Graphics2D rehearsal=new BufferedImage(Math.max(1,frame.getWidth()),Math.max(1,frame.getHeight()),BufferedImage.TYPE_INT_RGB).createGraphics();
            try{frame.getRootPane().paint(rehearsal);}finally{rehearsal.dispose();}
            frame.setVisible(true);frame.getRootPane().repaint();paintNow(frame);
        }else frame.setVisible(visible);
    }
    /** Paints what is pending without waiting for the current action to finish. */
    private static void paintNow(Component any){RepaintManager screen=RepaintManager.currentManager(any);screen.validateInvalidComponents();screen.paintDirtyRegions();}

    /** Replaces the automatic save after each round: the main screen is painted first and only then the game is saved. */
    public static void autoSave(Object mainScreen){
        paintNow((Component)mainScreen);
        autoSaving=true;
        try{((a.eg)mainScreen).ru();}finally{autoSaving=false;}
    }

    /** The notice "Salvando jogo..." keeps blocking the game as always, but is only drawn when saving really takes a while. */
    static void beforeShow(View view){if(autoSaving&&view.screen!=null&&view.screen.getClass().getName().equals("a.hz"))view.delay(NOTICE_DELAY);}

    /**
     * While the launcher waits for a click, brings into memory what the first screens would load after it. Classes are only
     * linked and nothing from the game is executed, so any failure here just means loading that item on demand, as before.
     */
    static void warmUp(JComponent anyVisible){
        if(warm)return;warm=true;
        background("enhanced-warm-up-screens",()->{
            for(int size:SIZES)for(boolean strong:new boolean[]{false,true})attempt(()->anyVisible.getFontMetrics(Theme.font(size,strong)).stringWidth(LETTERS));
            for(String name:PICTURES_AHEAD)attempt(()->Ui.picture(name));
            if(anyVisible.getWidth()>0)attempt(()->Ui.backdrop(anyVisible.getWidth(),anyVisible.getHeight()));
        });
        background("enhanced-warm-up-classes",()->{
            List<Class<?>> saved=new ArrayList<>();
            for(String name:warmUpList())attempt(()->{
                Class<?> type=Class.forName(name,false,GameSpeed.class.getClassLoader());type.getDeclaredConstructors();
                return name.matches("(best|f)[.].*")&&!Component.class.isAssignableFrom(type)&&saved.add(type);
            });
            // Kryo generates an accessor per class of the save file: the slowest part of opening a career.
            attempt(()->{
                Class<?> kryo=Class.forName("com.esotericsoftware.kryo.Kryo");Object reader=kryo.getDeclaredConstructor().newInstance();
                Method fields=kryo.getMethod("getSerializer",Class.class),creator=Class.forName("com.esotericsoftware.reflectasm.ConstructorAccess").getMethod("get",Class.class);
                kryo.getMethod("setRegistrationRequired",boolean.class).invoke(reader,false);
                for(Class<?> type:saved)attempt(()->{fields.invoke(reader,type);return creator.invoke(null,type);});
                return null;
            });
        });
    }
    private static void background(String name,Runnable task){Thread t=daemon(task,name);t.setPriority(Thread.MIN_PRIORITY);t.start();}
    private static void attempt(Callable<?> step){try{step.call();}catch(Throwable unavailable){/* The game loads it when needed. */}}
    /** Written by PatchTransfers: the classes of the game and of the mod. */
    private static List<String> warmUpList(){
        List<String> names=new ArrayList<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(GameSpeed.class.getResourceAsStream("warm-up.txt"),"UTF-8"))){for(String line;(line=in.readLine())!=null;)names.add(line);}
        catch(Exception missing){/* Nothing to prepare. */}
        return names;
    }
}
