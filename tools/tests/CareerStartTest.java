package mods;

import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.*;
import javax.swing.*;

/** "Iniciar Jogo", "Iniciar" and "Carregar" must always open the career: the game's own screens run over the real teams, in a window that is never shown. */
public final class CareerStartTest {
    private static final class GameWindow extends JFrame{
        boolean shown;
        @Override public void setVisible(boolean visible){shown=visible;}
        /** The screen of this type, when it is what the player sees. */
        <T> T screen(Class<T> type){JComponent now=shown?Shell.screen(this):null;return type.isInstance(now)?type.cast(now):null;}
    }
    private static final GameWindow WINDOW=new GameWindow();

    /** What can be ticked before starting: state cups, club cups abroad, national teams, regional cups and the real World Cup groups. */
    private static final String[] OPTIONS={"Mi","Mj","Mh","Mk","afz"};
    private static final int NATIONAL_TEAMS=2,REAL_GROUPS=4;
    /** Teams that each format of the friendly tournament asks for. */
    private static final int[] FRIENDLY_CUP={8,4,6};private static final int NO_CUP=-1,CUP_DAY=15,SUPER_MUNDIAL_DAY=1500;

    private static a.hU newGame(){
        Ui.call(new a.gq(),"mi");a.hU settings=WINDOW.screen(a.hU.class);
        Fixtures.check(settings!=null,"\"Novo jogo\" opens the settings");return settings;
    }
    private static void start(boolean[] chosen,int cup)throws Exception{
        String options=IntStream.range(0,chosen.length).mapToObj(i->OPTIONS[i]+"="+chosen[i]).collect(Collectors.joining(", "," with ",", friendly tournament="+cup));
        a.hU settings=newGame();
        for(int i=0;i<chosen.length;i++){JCheckBox box=(JCheckBox)TransferNegotiation.field(settings,OPTIONS[i]);if(box.isSelected()!=chosen[i])box.doClick(0);}
        ((JButton)TransferNegotiation.field(settings,"Bw")).doClick(0);
        a.bV coach=WINDOW.screen(a.bV.class);Fixtures.check(coach!=null,"\"Iniciar Jogo\" goes on to the coach"+options);
        // Same steps as its own "Iniciar Jogo" (a.bV.oq), with the question about a friendly tournament already answered.
        ((JTextField)TransferNegotiation.field(coach,"uf")).setText("Teste");c.a.SR.i(true);coach.or();if(c.a.SR.isJogaRegionais())best.p.dh();if(cup==NO_CUP)coach.AB();else friendlyCup(cup);
        // A season may begin on a day without a match for the coach, and then it opens on the other matches or on their results.
        Fixtures.check(WINDOW.screen(a.eg.class)!=null||WINDOW.screen(a.dV.class)!=null||WINDOW.screen(a.hk.class)!=null,"The career opens"+options);
        if(chosen[NATIONAL_TEAMS])worldCup(chosen[REAL_GROUPS]);
    }

    private static void worldCup(boolean real){
        List<Object> teams=new ArrayList<>();int[] places=new int[6];
        for(Object group:c.a.SR.aY().yd().yQ()){Fixtures.check(((best.G)group).gR().size()==4,"World Cup groups have four teams");teams.addAll(((best.G)group).gR());}
        for(Object team:teams)places[c.a.SR.s(((best.ah)team).getPais()).gg()]++;
        Fixtures.check(teams.size()==48&&new HashSet<>(teams).size()==48,"48 different teams play the World Cup, real groups="+real);
        Fixtures.check(Arrays.equals(places,new int[]{16,6,10,9,6,1}),"Each continent has its places, real groups="+real+": "+Arrays.toString(places));
        for(int host:new int[]{131,38,68})Fixtures.check(teams.contains(c.a.SR.s(host).jo()),"The hosts of 2026 play the World Cup, real groups="+real);
    }

    private static void friendlyCup(int format)throws Exception{
        best.S.aY(10);a.jH screen=WINDOW.screen(a.jH.class);((JComboBox<?>)TransferNegotiation.field(screen,"afG")).setSelectedIndex(format);
        @SuppressWarnings("unchecked")List<Object> teams=(List<Object>)TransferNegotiation.field(screen,"afC");
        for(Object club:c.a.SR.P())if(teams.size()<FRIENDLY_CUP[format]&&!teams.contains(club))teams.add(club);
        // The teams went straight to the list, so the screen has not turned its button on yet.
        JButton begin=(JButton)TransferNegotiation.field(screen,"Bw");begin.setEnabled(true);begin.doClick(0);
    }
    private static long days(int kind){return ((List<?>)c.a.SR.R()).stream().filter(day->((best.a)day).b()==kind).count();}
    /** Once the Super Mundial has matches this year, the friendly tournament leaves its days alone. */
    private static void superMundial()throws Exception{
        newGame();best.p.dg();long reserved=days(SUPER_MUNDIAL_DAY);
        for(Object day:c.a.SR.R())if(((best.a)day).b()==SUPER_MUNDIAL_DAY){((best.a)day).a(new best.I());break;}
        CareerStart.friendlyCup(c.a.SR.yn(),new ArrayList<Object>(c.a.SR.P().subList(0,8)),0,"Torneio","Cidade",false);
        Fixtures.check(reserved==7&&days(SUPER_MUNDIAL_DAY)==reserved&&days(CUP_DAY)==5,"The friendly tournament keeps off the days of the Super Mundial");
    }

    private static void openSaved(String when){Fixtures.check(c.a.c("teste",false)&&WINDOW.screen(a.eg.class)!=null,"\"Carregar\" opens the career "+when);}

    private static void scenario()throws Exception{
        new best.M(true);best.n.cU();Theme.install();
        java.lang.reflect.Field window=best.S.class.getDeclaredField("cC");window.setAccessible(true);window.set(null,WINDOW);
        // Everything ticked, nothing ticked and, from each of them, one option changed at a time.
        for(boolean all:new boolean[]{false,true})for(int changed=-1;changed<OPTIONS.length;changed++){
            boolean[] chosen=new boolean[OPTIONS.length];for(int i=0;i<chosen.length;i++)chosen[i]=all!=(i==changed);start(chosen,NO_CUP);
        }
        superMundial();for(int format=0;format<FRIENDLY_CUP.length;format++)start(new boolean[]{true,true,true,true,true},format);
        c.a.ae("teste");
        newGame();WINDOW.setVisible(false);openSaved("after \"Novo jogo\" and \"Voltar ao início\"");
        WINDOW.dispose();WINDOW.setVisible(false);best.n.a((JFrame)null);openSaved("as soon as Brasfoot starts");
    }

    public static void main(String[]args)throws Exception{
        // "Novo jogo" writes the options to the game folder, so the test plays in a copy of it, without the pictures.
        Path game=Paths.get(System.getProperty("user.dir")),copy=Files.createTempDirectory("brasfoot-career-start-");
        final Throwable[] error={null};
        try{
            for(String folder:new String[]{"teams","selecoes","conf_estadual","conf_ligas_nacionais"})for(Path file:files(game.resolve(folder)))if(!file.toString().endsWith(".png"))Files.copy(file,copy.resolve(game.relativize(file).toString()));
            Files.createDirectory(copy.resolve("sav"));System.setProperty("user.dir",copy.toString());
            // Brasfoot prints the whole calendar each time it builds a season.
            java.io.PrintStream out=System.out;System.setOut(new java.io.PrintStream(java.io.OutputStream.nullOutputStream()));
            SwingUtilities.invokeAndWait(()->{try{scenario();}catch(Throwable t){error[0]=t;}});System.setOut(out);
        }finally{List<Path> files=files(copy);Collections.reverse(files);for(Path file:files)Files.delete(file);}
        if(error[0]!=null){error[0].printStackTrace();System.exit(1);}
        System.out.println("Começo de carreira: todas as opções, todos os torneios amistosos e as duas formas de carregar abrem a carreira.");System.exit(0);
    }
    private static List<Path> files(Path folder)throws java.io.IOException{try(Stream<Path> files=Files.walk(folder)){return files.collect(Collectors.toList());}}
    private CareerStartTest(){}
}
