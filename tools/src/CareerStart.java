package mods;

import java.util.ArrayList;

/** Fixes the clicks that left Brasfoot stuck on the same screen instead of opening a career. PatchTransfers plugs them in. */
public final class CareerStart {
    private static final int[] HOSTS={131,38,68}; // Mexico, Canada and USA
    /** World Cup places of each continent, in Brasfoot's order: Europe, South America, Africa, Asia, North America and Oceania. */
    private static final int[] PLACES={16,6,10,9,6,1};
    /** Kinds of day in Brasfoot's calendar. */
    private static final int IDLE=0,FRIENDLY_CUP=15,SUPER_MUNDIAL=1500;
    private static final int FRIENDLY_CUP_DAYS=5;
    private CareerStart(){}

    /**
     * A saved career only opened when Brasfoot had no window yet. Whoever had been to "Novo jogo" and back already had
     * one, and "Carregar" did nothing. Now the career opens in the window that is there.
     */
    public static void mainWindow(){if(best.n.db()==null)new best.S(false);}

    /**
     * Without the real groups of 2026, the World Cup is drawn among the teams that came from the qualifiers. Nobody has
     * played them in the first season, so the hosts and the places of each continent define who takes part.
     */
    @SuppressWarnings({"unchecked","rawtypes"})
    public static void firstWorldCup(f.q cup){
        ArrayList qualified=(ArrayList)TransferNegotiation.field(cup,"YM"),teams=new ArrayList();
        for(int host:HOSTS)qualified.add(c.a.SR.s(host));
        for(int continent=0;continent<PLACES.length;continent++){
            int places=PLACES[continent];
            for(Object country:qualified)if(((best.Z)country).gg()==continent)places--;
            // "false" picks the chances Brasfoot uses when many places are open; the other ones let Bhutan or Sri Lanka in.
            best.Z.a(false,continent,places,qualified,false,null);
        }
        for(Object country:qualified)teams.add(((best.Z)country).jo());
        // Only the teams on this list may invite the coach.
        c.a.afQ.L(teams);
        // The draw moves on to the next host of the list, where 2026 comes second.
        TransferNegotiation.field(cup,"YH",1);
        cup.Bu();
    }

    /**
     * The friendly tournament that opens the season needs up to five days, but the Super Mundial reserves them every year
     * and is played in one out of four. Here the tournament gets them back or, in the Super Mundial's year, idle days.
     */
    @SuppressWarnings("rawtypes")
    public static void friendlyCup(f.L cup,ArrayList teams,int format,String name,String city,boolean draw){
        ArrayList days=c.a.SR.R();boolean superMundial=false;
        for(Object day:days)if(((best.a)day).b()==SUPER_MUNDIAL&&!((best.a)day).h().isEmpty())superMundial=true;
        for(int kind:superMundial?new int[]{IDLE}:new int[]{SUPER_MUNDIAL,IDLE})for(int i=c.a.SR.J();i<days.size();i++){
            best.a day=(best.a)days.get(i);
            if(day.b()==kind&&best.a.a(FRIENDLY_CUP,false).size()<FRIENDLY_CUP_DAYS)day.a(FRIENDLY_CUP);
        }
        cup.a(teams,format,name,city,draw);
    }
}
