package mods;

import best.F;
import best.ah;
import java.lang.reflect.Field;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import java.util.Random;
import static mods.NegotiationRules.*;

/** What a negotiation reads from the career and what it remembers, in a file of the mod for each save. The window is in {@link NegotiationScreens}. */
public final class TransferNegotiation {
    private TransferNegotiation() {}

    static Object field(Object owner, String name) {
        try {
            Field f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Estrutura incompatível: " + name, e);
        }
    }

    static void field(Object owner, String name, Object value) {
        try {
            Field f = owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(owner, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Estrutura incompatível: " + name, e);
        }
    }

    static File stateFile() { return new File(new File(System.getProperty("user.dir"),"mods"),"negociacoes.properties"); }
    static String careerKey() {
        String key=c.a.SR==null||c.a.SR.bs()==null?null:c.a.SR.bs().getTc();
        return key==null||key.trim().isEmpty()?"carreira-padrao":key.trim();
    }
    static String stateKey(F player,ah seller,ah buyer) {
        int first=(Integer)field(player,"ei"),second=(Integer)field(player,"ej");
        String identity=first>=0||second>=0?first+":"+second:player.getNome()+":"+player.getIdade()+":"+player.getPais();
        return careerKey()+"#"+seller.lk()+"#"+buyer.lk()+"#"+identity;
    }
    static synchronized long[] state(F player,ah seller,ah buyer) {
        Properties p=loadState();String key=stateKey(player,seller,buyer),value=p.getProperty(key);
        if(value!=null)try{String[] parts=value.split("\\|",-1);return new long[]{Long.parseLong(parts[0]),Long.parseLong(parts[1])};}catch(RuntimeException ignored){}
        long[] created={0,new Random().nextLong()};p.setProperty(key,created[0]+"|"+created[1]);writeState(p);return created;
    }
    static synchronized void saveState(F player,ah seller,ah buyer,long[] state) {
        Properties p=loadState();p.setProperty(stateKey(player,seller,buyer),state[0]+"|"+state[1]);writeState(p);
    }
    static Properties loadState(){Properties p=new Properties();File f=stateFile();if(!f.isFile())return p;try(InputStream in=new FileInputStream(f)){p.load(in);}catch(IOException ignored){}return p;}
    static void writeState(Properties p){
        File f=stateFile(),parent=f.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IllegalStateException("Não foi possível criar a pasta mods");
        Path temp=new File(parent,"negociacoes.tmp").toPath();
        try(OutputStream out=Files.newOutputStream(temp)){p.store(out,"Brasfoot Enhanced negotiations");}
        catch(IOException e){throw new IllegalStateException("Não foi possível salvar a negociação",e);}
        try{Files.move(temp,f.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException e){try{Files.move(temp,f.toPath(),StandardCopyOption.REPLACE_EXISTING);}catch(IOException x){throw new IllegalStateException("Não foi possível salvar a negociação",x);}}
        catch(IOException e){throw new IllegalStateException("Não foi possível salvar a negociação",e);}
    }

    static long day() {
        return c.a.SR.bb().getTimeInMillis() / 86400000L;
    }

    static double averageQuality(ah club) {
        double sum = 0;
        for (Object item : club.kc()) sum += ((F) item).fi();
        return sum / Math.max(1, club.kc().size());
    }

    static int appearances(F player) {
        int count = 0;
        if (player.gr() != null) for (Object item : player.gr()) {
            best.k record = (best.k) item;
            if (record.H() == c.a.SR.H()) count += record.w();
        }
        return count;
    }

    static Context context(F p, ah buyer) {
        ah seller = p.fg(); Context x = new Context();
        x.market = Math.max(1,p.fk()); x.asking = Math.max(1,p.fl());
        x.listed = Boolean.TRUE.equals(p.ft()); x.age = p.getIdade(); x.quality = p.fi();
        x.salary = Math.max(1,p.fj()); x.contractDays = p.fR();
        x.sellerCash = seller.kb(); x.buyerCash = buyer.kb();
        x.sellerReputation = clamp(seller.getReputacao()*20,0,100);
        x.buyerReputation = clamp(buyer.getReputacao()*20,0,100);
        x.sellerQuality = averageQuality(seller); x.buyerQuality = averageQuality(buyer);
        int mostGames=0, better=0; double wages=0;
        for(Object item:seller.kc()) {
            F peer=(F)item; mostGames=Math.max(mostGames,appearances(peer)); wages+=peer.fj();
            if(peer.getPosicao()==p.getPosicao()) {x.depth++; if(peer.fi()>p.fi()) better++;}
        }
        x.usage=mostGames==0?.5:clamp((double)appearances(p)/mostGames,0,1);
        x.importance=clamp(.8-.22*better+.2*(x.usage-.5),0,1);
        double avgWage=wages/Math.max(1,seller.kc().size());
        x.happiness=clamp(.55+.35*(x.usage-.5)+.12*clamp(x.salary/Math.max(1,avgWage)-1,-1,1)
            -(x.contractDays<=90?.12:0)-(x.listed?.10:0),0,1);
        x.potential=clamp((28-x.age)/12.0,0,1)*clamp(x.quality/60.0,0,1);
        x.abroad=seller.getPais()!=buyer.getPais();
        x.competition=clamp((seller.getDivisao()-buyer.getDivisao())*.3,-1,1);
        x.career=x.age>=32?.25:x.age<=23?clamp((x.quality-x.buyerQuality)/30,-1,1):0;
        return x;
    }

    /** Called by Brasfoot when the buttons of the screen of the clubs are pressed (see market.txt). */
    public static void openMarket(Object market) {
        F p=(F)field(market,"yK"); ah buyer=(ah)field(market,"ul");
        if(p==null || p.fg()==null || p.fg()==buyer) return;
        if(!Boolean.TRUE.equals(p.ft()) && !c.a.vL()) { Shell.tell("Versão registrada","Propostas por jogadores que não estão à venda precisam da versão registrada do Brasfoot."); return; }
        best.l.l(false);
        NegotiationScreens.open(p,buyer);
        Ui.call(market,"sH");
    }
}
