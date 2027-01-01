import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

/** Builds a separate executable; never edits the input executable. */
public final class PatchTransfers {
    public static void main(String[] args) throws Exception {
        Path input=Path.of(args[0]), classes=Path.of(args[1]), output=Path.of(args[2]);
        if(input.toAbsolutePath().equals(output.toAbsolutePath()))throw new IllegalArgumentException("Use uma saída separada");
        byte[] bytes=Files.readAllBytes(input);int offset=-1;
        for(int i=0;i<bytes.length-4;i++)if(bytes[i]==80&&bytes[i+1]==75&&bytes[i+2]==3&&bytes[i+3]==4){offset=i;break;}
        if(offset<0)throw new IOException("JAR ausente");
        Map<String,byte[]> entries=new LinkedHashMap<>();
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes,offset,bytes.length-offset))){
            ZipEntry e;while((e=zip.getNextEntry())!=null)entries.put(e.getName(),zip.readAllBytes());
        }
        int hooks=0;
        int storePatches=0;
        for(String name:new String[]{"a/iA","a/cz","a/jm","a/eg","a/gq","best/n","best/F","best/ah","mods/SponsorshipLauncher$Store"}) {
            ClassNode node=new ClassNode();new ClassReader(entries.get(name+".class")).accept(node,0);
            if(name.equals("best/F")) {
                node.fields.removeIf(f->f.name.equals("enhancedNegotiations"));
            } else if(name.equals("best/ah")) {
                node.fields.removeIf(f->f.name.equals("enhancedSponsorshipContract"));
            } else if(name.equals("mods/SponsorshipLauncher$Store")) {
                for(MethodNode m:node.methods) {
                    String target=m.name.equals("contractFor")?"contractFor":m.name.equals("save")?"save":m.name.equals("settleNewSeasons")?"settleNewSeasons":null;
                    if(target==null)continue;
                    m.instructions.clear();m.tryCatchBlocks.clear();if(m.localVariables!=null)m.localVariables.clear();
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));
                    if(target.equals("save"))m.instructions.add(new VarInsnNode(Opcodes.ALOAD,1));
                    String desc=target.equals("contractFor")?"(Ljava/lang/Object;)Ljava/lang/Object;":target.equals("save")?"(Ljava/lang/Object;Ljava/lang/Object;)V":"(Ljava/lang/Object;)V";
                    m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/SponsorshipState",target,desc,false));
                    if(target.equals("contractFor"))m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST,"mods/SponsorshipLauncher$Contract"));
                    m.instructions.add(new InsnNode(target.equals("contractFor")?Opcodes.ARETURN:Opcodes.RETURN));storePatches++;
                }
            } else for(MethodNode m:node.methods) {
                // Rebuilds replace previous hooks rather than stacking another invocation.
                for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.startsWith("mods/")){
                    AbstractInsnNode previous=i.getPrevious();
                    if(previous.getOpcode()==Opcodes.GETSTATIC||previous.getOpcode()==Opcodes.ALOAD&&((VarInsnNode)previous).var==0){m.instructions.remove(previous);m.instructions.remove(i);}
                }
                if(name.equals("a/iA")&&(m.name.equals("oM")||m.name.equals("sA"))&&m.desc.equals("()V")) {
                    m.instructions.clear();m.tryCatchBlocks.clear();if(m.localVariables!=null)m.localVariables.clear();
                    m.instructions.add(call("TransferNegotiation.openMarket",new VarInsnNode(Opcodes.ALOAD,0)));m.instructions.add(new InsnNode(Opcodes.RETURN));hooks++;
                } else {
                    String hook=name.equals("a/iA")&&(m.name.equals("sG")||m.name.equals("<init>"))?"TransferNegotiation.refreshMarket":
                        name.equals("a/cz")&&m.name.equals("<init>")?"TransferNegotiation.installOffer":
                        name.equals("a/jm")&&m.name.equals("<init>")?"TransferNegotiation.installIncoming":
                        // These screens get the mod interface before they are ever painted.
                        name.equals("a/gq")&&m.name.equals("<init>")||name.equals("best/n")&&m.name.equals("cW")?"ModUi.prepareFrame":
                        name.equals("a/eg")&&m.name.equals("<init>")?"SponsorshipLauncher.prepareMainScreen":
                        name.equals("a/eg")&&m.name.equals("qA")&&m.desc.equals("()V")?"MainDashboard.refreshRoster":
                        name.equals("a/eg")&&m.name.equals("qu")&&m.desc.equals("()V")?"MainDashboard.refreshColors":null;
                    if(hook!=null){for(AbstractInsnNode i:m.instructions.toArray())if(i.getOpcode()==Opcodes.RETURN)m.instructions.insertBefore(i,call(hook,name.equals("best/n")?editor():new VarInsnNode(Opcodes.ALOAD,0)));hooks++;}
                }
            }
            ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS|ClassWriter.COMPUTE_FRAMES);node.accept(writer);entries.put(name+".class",writer.toByteArray());
        }
        if(hooks!=11)throw new IllegalStateException("Estrutura inesperada: "+hooks+" hooks (esperado 11)");
        if(storePatches!=3)throw new IllegalStateException("Estrutura inesperada do patrocínio: "+storePatches+" métodos");
        // Same arguments and results as the original calls, so these classes keep their stack frames untouched.
        int speedPatches=0;
        for(String name:new String[]{"components/E","components/F","components/N","components/c","a/cD","a/dz","a/dV","best/f","best/S","best/U","best/M","d/av"}) {
            ClassReader reader=new ClassReader(entries.get(name+".class"));ClassNode node=new ClassNode();reader.accept(node,0);
            for(MethodNode m:node.methods)for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
                MethodInsnNode c=(MethodInsnNode)i;
                if(c.owner.equals("mods/GameSpeed"))speedPatches++;
                else if((name.equals("best/U")||name.equals("d/av"))&&c.owner.equals("java/io/ObjectInputStream")&&c.name.equals("<init>")&&!isBuffered(i.getPrevious())){m.instructions.insertBefore(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","buffered","(Ljava/io/InputStream;)Ljava/io/InputStream;",false));speedPatches++;}
                else if(m.name.equals("paintComponent")&&c.owner.equals("javax/imageio/ImageIO")&&c.name.equals("read")&&c.desc.equals("(Ljava/io/File;)Ljava/awt/image/BufferedImage;")){c.owner="mods/GameSpeed";c.name="readImage";speedPatches++;}
                else if(name.equals("best/f")&&m.name.equals("ap")&&c.owner.equals("a/eg")&&c.name.equals("ru")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","autoSave","(Ljava/lang/Object;)V",false));speedPatches++;}
                else if(name.equals("best/S")&&(m.name.equals("<init>")||m.name.equals("aZ"))&&c.owner.equals("javax/swing/JFrame")&&c.name.equals("setVisible")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","showFrame","(Ljavax/swing/JFrame;Z)V",false));speedPatches++;}
                else if(name.equals("best/M")&&m.name.equals("<init>")&&c.owner.equals("java/lang/Class")&&c.name.equals("getResourceAsStream")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","resource","(Ljava/lang/Class;Ljava/lang/String;)Ljava/io/InputStream;",false));speedPatches++;}
                else if(name.equals("a/dV")&&m.name.equals("qb")&&c.owner.equals("javax/sound/sampled/Clip")&&c.name.equals("close")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","closeClip","(Ljavax/sound/sampled/Clip;)V",false));speedPatches++;}
            }
            ClassWriter writer=new ClassWriter(reader,0);node.accept(writer);entries.put(name+".class",writer.toByteArray());
        }
        if(speedPatches!=22)throw new IllegalStateException("Estrutura inesperada: "+speedPatches+" esperas (esperado 22)");
        int careerPatches=0;
        for(String name:new String[]{"c/a","f/q","a/jH","best/f"}) {
            ClassReader reader=new ClassReader(entries.get(name+".class"));ClassNode node=new ClassNode();reader.accept(node,0);
            for(MethodNode m:node.methods)for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
                MethodInsnNode c=(MethodInsnNode)i;AbstractInsnNode previous=i.getPrevious(),next=i.getNext();
                if(c.owner.equals("mods/CareerStart"))careerPatches++;
                // c.a.c opens a saved career, but skipped everything when the game already had a window: that condition goes away.
                else if(name.equals("c/a")&&c.owner.equals("best/n")&&c.name.equals("db")){if(next.getOpcode()!=Opcodes.IFNONNULL)throw new IllegalStateException("Estrutura inesperada: janela da carreira salva");m.instructions.remove(next);m.instructions.remove(i);}
                else if(name.equals("c/a")&&c.owner.equals("best/S")&&c.name.equals("<init>")){m.instructions.remove(previous.getPrevious());m.instructions.remove(previous);m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","mainWindow","()V",false));careerPatches++;}
                // f.q.ya prepares the World Cup: only the draw of the first season returns right after it.
                else if(c.owner.equals("f/q")&&c.name.equals("Bu")&&next.getOpcode()==Opcodes.RETURN){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","firstWorldCup","(Lf/q;)V",false));careerPatches++;}
                // a.jH and best.f create the friendly tournament that opens a season.
                else if(c.owner.equals("f/L")&&c.name.equals("a")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","friendlyCup","(Lf/L;"+c.desc.substring(1),false));careerPatches++;}
            }
            ClassWriter writer=new ClassWriter(reader,0);node.accept(writer);entries.put(name+".class",writer.toByteArray());
        }
        if(careerPatches!=4)throw new IllegalStateException("Estrutura inesperada: "+careerPatches+" inícios de carreira (esperado 4)");
        try(var paths=Files.walk(classes.resolve("mods"))){for(Path file:paths.filter(p->p.toString().endsWith(".class")&&!p.getFileName().toString().contains("Test")).toList())
            entries.put(classes.relativize(file).toString().replace('\\','/'),Files.readAllBytes(file));}
        // GameSpeed.warmUp() reads this list while the launcher is open.
        StringBuilder list=new StringBuilder();
        for(String name:entries.keySet())if(name.matches("(a|b|best|c|components|f)/[^/]+[.]class"))list.append(name.substring(0,name.length()-6).replace('/','.')).append('\n');else if(name.matches("aicons/[^/]+[.]png"))list.append('/').append(name).append('\n');
        entries.put("mods/warm-up.txt",list.toString().getBytes("UTF-8"));
        ByteArrayOutputStream result=new ByteArrayOutputStream();result.write(bytes,0,offset);
        try(ZipOutputStream zip=new ZipOutputStream(result)){for(var e:entries.entrySet()){zip.putNextEntry(new ZipEntry(e.getKey()));zip.write(e.getValue());zip.closeEntry();}}
        Files.write(output,result.toByteArray(),StandardOpenOption.CREATE_NEW);
        System.out.println("Executável de teste: "+output);
    }
    private static boolean isBuffered(AbstractInsnNode i){return i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.equals("mods/GameSpeed");}
    private static InsnList call(String hook,AbstractInsnNode argument){String[] target=hook.split("\\.");InsnList ins=new InsnList();ins.add(argument);ins.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/"+target[0],target[1],"(Ljava/lang/Object;)V",false));return ins;}
    /** best.n.cW() is static: it opens the editor and keeps the window in the static field cG. */
    private static AbstractInsnNode editor(){return new FieldInsnNode(Opcodes.GETSTATIC,"best/n","cG","Ld/n;");}
}
