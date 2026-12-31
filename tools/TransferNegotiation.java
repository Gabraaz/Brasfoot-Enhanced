package mods;

import best.F;
import best.ah;
import java.lang.reflect.Field;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import java.util.Random;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static mods.NegotiationRules.*;

/** Adapter for verified career fields; mod state is stored externally per save. */
public final class TransferNegotiation {
    private static final int DIALOG_WIDTH=820,DIALOG_HEIGHT=690;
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

    public static void refreshMarket(Object market) {
        F p=(F)field(market,"yK"); ah buyer=(ah)field(market,"ul");
        JButton button=(JButton)field(market,"FN");
        button.setText(p!=null && Boolean.TRUE.equals(p.ft())?"Comprar":"Fazer Proposta");
        button.setEnabled(p!=null && p.fg()!=null && p.fg()!=buyer);
        ((JButton)field(market,"MK")).setVisible(false);
    }

    public static void openMarket(Object market) {
        F p=(F)field(market,"yK"); ah buyer=(ah)field(market,"ul");
        if(p==null || p.fg()==buyer) return;
        if(!Boolean.TRUE.equals(p.ft()) && !c.a.vL()) {
            JOptionPane.showMessageDialog((Component)market,"Ofertas fora da lista de venda exigem a versão registrada."); return;
        }
        best.l.l(false);
        JDialog dialog=new JDialog(SwingUtilities.getWindowAncestor((Component)market),"Negociação",Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(new Panel(dialog,p,buyer,false,0,null));
        size(dialog); dialog.setVisible(true);
        try {java.lang.reflect.Method m=market.getClass().getDeclaredMethod("sH");m.setAccessible(true);m.invoke(market);}
        catch(ReflectiveOperationException e) {throw new IllegalStateException(e);}
        refreshMarket(market);
    }

    public static void installOffer(Object host) {
        if(Boolean.TRUE.equals(field(host,"CZ"))) return;
        install(host,(F)field(host,"CY"),(ah)field(host,"ul"),false,0);
    }
    public static void installIncoming(Object host) {
        if(Boolean.TRUE.equals(field(host,"Nx"))) return;
        install(host,(F)field(host,"uz"),(ah)field(host,"Nu"),true,(Integer)field(host,"Nw"));
    }
    static void install(Object host,F p,ah buyer,boolean incoming,int amount) {
        JDialog dialog=(JDialog)field(host,"ub"); JPanel container=(JPanel)host;
        container.removeAll();container.setLayout(new BorderLayout());
        container.add(new Panel(dialog,p,buyer,incoming,amount,incoming?host:null));
        ModUi.fitBeforeShow(dialog,DIALOG_WIDTH,DIALOG_HEIGHT);
    }
    static void size(JDialog d) {
        ModUi.fitDialog(d,DIALOG_WIDTH,DIALOG_HEIGHT);
    }
    static String cash(int n) {return best.C.c(n);}

    static final class Panel extends JPanel {
        final JDialog dialog; final F player; final ah buyer,seller; final boolean incoming; final Object host;
        final Context ctx; final long[] record; final double variation; final int minimum,floor,maximum;
        final JTextArea message=ModUi.paragraph(""); final JLabel interest=ModUi.label("",13,ModUi.TEXT);
        final JLabel stage=ModUi.label("ACORDO ENTRE CLUBES",11,ModUi.ACCENT);
        final JProgressBar interestBar=new JProgressBar(0,100);
        final JSpinner offer,wage; final JComboBox<String> term=new JComboBox<>(new String[]{"6 meses","1 ano","2 anos","3 anos"});
        final JButton send=ModUi.button("Enviar proposta","primary"), accept=ModUi.button("Aceitar","secondary"), close=ModUi.button("Encerrar negociação","quiet");
        int rounds,salaryRounds,agreed,counter,lastOffer,lastDemand,currentBuyerOffer; boolean started,finished,contract;
        Panel(JDialog d,F p,ah b,boolean received,int initial,Object h) {
            dialog=d;player=p;buyer=b;seller=p.fg();incoming=received;host=h;ctx=context(p,b);
            record=state(p,seller,buyer);
            variation=new Random(record[1]).nextDouble()*.06-.03;
            minimum=sellerMinimum(ctx,variation);
            floor=sellerFloor(ctx,minimum);
            maximum=Math.max(buyerMaximum(ctx,variation),(int)Math.min(Math.max(0,b.kb()),initial));
            offer=new JSpinner(new SpinnerNumberModel(Math.max(1,received?initial:ctx.listed?ctx.asking:ctx.market),1,Integer.MAX_VALUE-1000,1000));
            wage=new JSpinner(new SpinnerNumberModel(Math.min(100000000,ctx.salary),1,100000000,1000));
            term.setSelectedIndex(1);wage.setEnabled(false);term.setEnabled(false);ModUi.styleInput(offer);ModUi.styleInput(wage);ModUi.styleInput(term);
            setOpaque(true);setBackground(ModUi.BG);setLayout(new BorderLayout(0,18));setBorder(BorderFactory.createEmptyBorder(22,24,18,24));
            JPanel header=ModUi.header(incoming?"PROPOSTA RECEBIDA":"MERCADO DE TRANSFERÊNCIAS",player.getNome(),
                (incoming?buyer:seller).getNome()+"  ·  Valor de mercado "+cash(ctx.market));
            JPanel metrics=ModUi.panel(new GridLayout(1,3,12,0));
            metrics.add(metric("PREÇO DE MERCADO",cash(ctx.market)));
            metrics.add(metric("SALÁRIO ATUAL",cash(ctx.salary)));
            metrics.add(metric("CONTRATO",Math.max(0,ctx.contractDays)+" dias"));
            JPanel north=ModUi.panel(new BorderLayout(0,14));north.add(header,BorderLayout.NORTH);north.add(metrics,BorderLayout.CENTER);add(north,BorderLayout.NORTH);
            JPanel center=ModUi.panel(new BorderLayout(0,14));
            JPanel form=ModUi.card(new BorderLayout(0,12),16);JPanel formTitle=ModUi.panel(new BorderLayout());stage.setFont(ModUi.font(11,true));formTitle.add(stage,BorderLayout.WEST);formTitle.add(ModUi.muted("Máximo de "+MAX_ROUNDS+" rodadas"),BorderLayout.EAST);form.add(formTitle,BorderLayout.NORTH);
            JPanel fields=ModUi.panel(new GridLayout(0,2,12,10));
            fields.add(ModUi.muted(incoming?"SUA CONTRAPROPOSTA":"VALOR DA PROPOSTA"));fields.add(offer);
            fields.add(ModUi.muted("SALÁRIO PROPOSTO"));fields.add(wage);fields.add(ModUi.muted("DURAÇÃO DO CONTRATO"));fields.add(term);form.add(fields,BorderLayout.CENTER);
            JPanel interestPanel=ModUi.panel(new BorderLayout(10,5));interestBar.setStringPainted(true);interestBar.setPreferredSize(new Dimension(150,18));interestPanel.add(interest,BorderLayout.WEST);interestPanel.add(interestBar,BorderLayout.CENTER);form.add(interestPanel,BorderLayout.SOUTH);center.add(form,BorderLayout.NORTH);
            JPanel feedback=ModUi.card(new BorderLayout(0,7),15);feedback.add(ModUi.muted("ANDAMENTO DA NEGOCIAÇÃO"),BorderLayout.NORTH);message.setRows(4);message.setForeground(ModUi.TEXT);feedback.add(message,BorderLayout.CENTER);center.add(feedback,BorderLayout.CENTER);JScrollPane contentScroll=ModUi.scroll(center);contentScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);add(contentScroll,BorderLayout.CENTER);
            JPanel buttons=ModUi.panel(new FlowLayout(FlowLayout.RIGHT,8,0));buttons.add(close);buttons.add(accept);buttons.add(send);add(buttons,BorderLayout.SOUTH);
            counter=incoming?initial:ctx.listed?ctx.asking:0;currentBuyerOffer=incoming?initial:0;accept.setVisible(counter>0);
            send.setText(incoming?"Enviar contraproposta":"Enviar proposta");
            if(ctx.listed && !incoming){offer.setEnabled(false);send.setVisible(false);accept.setText("Comprar por "+cash(counter));}
            send.addActionListener(e->safely(this::submit));accept.addActionListener(e->safely(this::accept));
            close.addActionListener(e->{if(incoming&&!finished)begin();finish();dialog.dispose();});wage.addChangeListener(e->interest());
            dialog.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){finish();}public void windowClosed(WindowEvent e){finish();}});
            ModUi.bindEscape(dialog,()->{if(incoming&&!finished)begin();finish();dialog.dispose();});dialog.getRootPane().setDefaultButton(send);ModUi.styleTree(this);
            interest();
            if(record[0]>day()){message.setText("Aguarde "+(record[0]-day())+" dias do jogo para negociar novamente.");disable();}
            else message.setText(incoming?buyer.getNome()+" oferece "+cash(initial)+". Aceite, rejeite ou faça uma contraproposta.":"O acordo exige aprovação do clube e do jogador. Limite: quatro rodadas por etapa.");
        }
        JPanel metric(String caption,String value){JPanel c=ModUi.card(new BorderLayout(0,5),12);c.add(ModUi.muted(caption),BorderLayout.NORTH);JLabel v=ModUi.label(value,16,ModUi.TEXT);v.setFont(ModUi.font(16,true));c.add(v,BorderLayout.CENTER);return c;}
        void safely(Runnable action){try{action.run();}catch(Exception e){message.setText("Falha na negociação: "+e.getMessage());disable();e.printStackTrace();}}
        int value(JSpinner input){try{input.commitEdit();}catch(java.text.ParseException e){throw new IllegalArgumentException("Valor inválido.");}return ((Number)input.getValue()).intValue();}
        void interest(){double value=NegotiationRules.interest(ctx,((Number)wage.getValue()).intValue(),variation*100);interest.setText("Interesse: "+interestLabel(value));interestBar.setValue((int)value);interestBar.setString((int)value+"%");interestBar.setForeground(value>=60?ModUi.SUCCESS:value>=35?ModUi.WARNING:ModUi.DANGER);}
        @Override public void disable(){send.setEnabled(false);accept.setEnabled(false);}
        void begin(){if(!started){started=true;record[0]=day()+COOLDOWN_DAYS;saveState(player,seller,buyer,record);}}
        void finish(){if(started&&!finished){record[0]=day()+COOLDOWN_DAYS;saveState(player,seller,buyer,record);finished=true;}}
        boolean valid(){
            if(finished||(!started&&record[0]>day()))return false;
            if(player.fg()!=seller||!seller.kc().contains(player)||buyer.kc().contains(player)){reject("O jogador mudou de clube.");return false;}
            if(buyer.kc().size()>=30){reject("Limite de 30 jogadores no comprador.");return false;}return true;
        }
        void reject(String text){begin();finished=true;disable();message.setForeground(ModUi.DANGER);message.setText(text+" Nova tentativa em 14 dias do jogo.");}
        void submit(){
            if(!valid())return;if(contract){salary();return;}
            int amount=value(offer);if(!incoming&&amount>buyer.kb()){message.setText("Dinheiro insuficiente.");return;}
            begin();rounds++;
            Decision decision;
            if(incoming) decision=buyerRound(amount,lastDemand,currentBuyerOffer,maximum,rounds,variation);
            else decision=sellerRound(amount,lastOffer,counter>0?counter:minimum,floor,rounds,variation);
            if(decision==Decision.REJECT){reject("O clube encerrou a negociação sem acordo.");return;}
            if(decision==Decision.ACCEPT){agreement(amount);return;}
            if(incoming){
                currentBuyerOffer=nextBuyerOffer(amount,lastDemand,currentBuyerOffer,maximum,rounds,variation);
                lastDemand=amount;counter=currentBuyerOffer;
            }else{
                counter=nextSellerAsk(amount,lastOffer,counter>0?counter:minimum,floor,rounds,variation);
                lastOffer=amount;
            }
            accept.setVisible(true);accept.setText("Aceitar "+cash(counter));
            message.setText((incoming?buyer:seller).getNome()+" propõe "+cash(counter)+". Rodada "+rounds+"/4.");
        }
        void accept(){if(!valid()||counter<=0)return;begin();if(contract){wage.setValue(Math.min(100000000,counter));salary();}else agreement(counter);}
        void agreement(int price){
            if(price>buyer.kb()){reject("O comprador não tem saldo suficiente.");return;}
            if(Boolean.TRUE.equals(seller.jZ())&&!incoming&&JOptionPane.showConfirmDialog(dialog,seller.getNome()+": aceitar "+cash(price)+"?","Acordo entre clubes",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION){reject("O vendedor recusou.");return;}
            agreed=price;double level=NegotiationRules.interest(ctx,ctx.salary,variation*100);
            if(level<15){reject("O jogador não deseja atuar no clube interessado.");return;}
            if(incoming){int salary=salaryMinimum(ctx,level);if(NegotiationRules.interest(ctx,salary,variation*100)<35){reject("O jogador recusou o contrato oferecido pelo comprador.");return;}complete(salary,365);return;}
            contract=true;counter=0;accept.setVisible(false);send.setVisible(true);send.setText("Propor contrato");stage.setText("CONTRATO COM O JOGADOR");offer.setEnabled(false);wage.setEnabled(true);term.setEnabled(true);wage.requestFocusInWindow();
            message.setText("Clubes de acordo por "+cash(price)+". Negocie o contrato com o jogador.");
        }
        void salary(){
            int amount=value(wage);salaryRounds++;int days=new int[]{180,365,730,1095}[term.getSelectedIndex()];
            int wanted=salaryMinimum(ctx,NegotiationRules.interest(ctx,ctx.salary,variation*100));
            if(ctx.age>=34&&days>365)wanted=money(wanted*1.15);
            if(amount>=wanted&&NegotiationRules.interest(ctx,amount,variation*100)>=35){complete(amount,days);return;}
            if(salaryRounds>=MAX_ROUNDS){reject("O jogador encerrou a negociação salarial.");return;}
            counter=money(Math.max(wanted,amount*1.1));if(NegotiationRules.interest(ctx,counter,variation*100)<35)counter=money(Math.max(counter,ctx.salary*1.6));
            message.setText("O jogador pede "+cash(counter)+" pelo prazo selecionado. Rodada salarial "+salaryRounds+"/"+MAX_ROUNDS+".");accept.setText("Aceitar salário");accept.setVisible(true);
        }
        void complete(int salary,int days){
            if(!valid())return;if(agreed<=0||agreed>buyer.kb()){reject("Saldo insuficiente na conclusão.");return;}
            player.a(buyer,agreed,false,false,false);
            // Native transfer finances apply only to human clubs. Account for AI clubs once.
            if(!Boolean.TRUE.equals(buyer.jZ()))buyer.w(agreed,1);
            if(!Boolean.TRUE.equals(seller.jZ()))seller.v(agreed,1);
            player.ae(salary);player.a((long)days,true);best.l.l(true);
            if(host!=null)field(host,"Nv",true);
            finished=true;disable();close.setText("Fechar");stage.setText("NEGOCIAÇÃO CONCLUÍDA");stage.setForeground(ModUi.SUCCESS);message.setForeground(ModUi.SUCCESS);message.setText("Transferência concluída por "+cash(agreed)+". Salário: "+cash(salary)+". Contrato: "+days+" dias.");
        }
    }
}
