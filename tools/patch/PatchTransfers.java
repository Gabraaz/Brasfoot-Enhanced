import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

/** Builds a separate executable; never edits the input executable. Usage: PatchTransfers INPUT CLASSES OUTPUT TOOLS_FOLDER */
public final class PatchTransfers {
    public static void main(String[] args) throws Exception {
        Path input=Path.of(args[0]), classes=Path.of(args[1]), output=Path.of(args[2]), tools=Path.of(args[3]);
        if(input.toAbsolutePath().equals(output.toAbsolutePath()))throw new IllegalArgumentException("Use uma saída separada");
        byte[] bytes=Files.readAllBytes(input);int offset=-1;
        for(int i=0;i<bytes.length-4;i++)if(bytes[i]==80&&bytes[i+1]==75&&bytes[i+2]==3&&bytes[i+3]==4){offset=i;break;}
        if(offset<0)throw new IOException("JAR ausente");
        Map<String,byte[]> entries=new LinkedHashMap<>();
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes,offset,bytes.length-offset))){
            ZipEntry e;while((e=zip.getNextEntry())!=null)entries.put(e.getName(),zip.readAllBytes());
        }
        // Everything of the previous version of the mod goes away; the current one is added below.
        entries.keySet().removeIf(name->name.startsWith("mods/")&&!name.equals("mods/")||name.startsWith("com/formdev/flatlaf/"));
        check("esperas",speed(entries),22);
        check("inícios de carreira",career(entries),4);
        ScreenRules.apply(entries);
        int hooks=Hooks.apply(entries,tools.resolve("patch/hooks"));
        // Counted in the finished classes: a method that now belongs to the mod has no calls of the game left.
        Map<String,Integer> screens=ScreenRules.apply(entries);
        check("chamadas de interface",screens.values().stream().mapToInt(Integer::intValue).sum(),INTERFACE_CALLS);
        add(entries,classes,tools);
        ByteArrayOutputStream result=new ByteArrayOutputStream();result.write(bytes,0,offset);
        try(ZipOutputStream zip=new ZipOutputStream(result)){for(var e:entries.entrySet()){// The same date always: the same sources give the same file.
            ZipEntry entry=new ZipEntry(e.getKey());entry.setTimeLocal(java.time.LocalDateTime.of(2026,1,1,0,0));zip.putNextEntry(entry);zip.write(e.getValue());zip.closeEntry();}}
        Files.write(output,result.toByteArray(),StandardOpenOption.CREATE_NEW);
        System.out.println("Executável de teste: "+output+" ("+hooks+" ganchos, "+screens+")");
    }
    /** All the calls of the game that color, open or close something. Another number means that the game or a rule changed. */
    private static final int INTERFACE_CALLS=3092;
    private static void check(String what,int found,int expected){if(found!=expected)throw new IllegalStateException("Estrutura inesperada: "+found+" "+what+" (esperado "+expected+")");}

    /** Puts the mod in the executable: its classes, pictures, icons, the FlatLaf library and their licenses. */
    private static void add(Map<String,byte[]> entries,Path classes,Path tools)throws IOException{
        put(entries,classes.resolve("mods"),"mods/",name->name.endsWith(".class")&&!name.contains("Test"));
        put(entries,tools.resolve("resources"),"mods/",name->true);
        try(ZipInputStream library=new ZipInputStream(Files.newInputStream(tools.resolve("lib/flatlaf-3.8.1.jar")))){
            ZipEntry e;while((e=library.getNextEntry())!=null)if(!e.isDirectory()&&e.getName().startsWith("com/formdev/flatlaf/")&&!e.getName().contains("/natives/"))entries.put(e.getName(),library.readAllBytes());
        }
        // "Sobre" shows the newest version of the history.
        var version=java.util.regex.Pattern.compile("(?m)^## (\\d+[.]\\d+[.]\\d+) ").matcher(Files.readString(tools.resolveSibling("CHANGELOG.md")));
        if(!version.find())throw new IllegalStateException("CHANGELOG.md sem versão");
        entries.put("mods/version.txt",version.group(1).getBytes("UTF-8"));
        // GameSpeed.warmUp() reads this list while the launcher is open.
        StringBuilder list=new StringBuilder();
        for(String name:entries.keySet())if(name.matches("(a|b|best|c|components|f|mods)/[^/]+[.]class"))list.append(name.substring(0,name.length()-6).replace('/','.')).append('\n');
        entries.put("mods/warm-up.txt",list.toString().getBytes("UTF-8"));
    }
    private static void put(Map<String,byte[]> entries,Path folder,String prefix,java.util.function.Predicate<String> wanted)throws IOException{
        try(var paths=Files.walk(folder)){for(Path file:paths.filter(Files::isRegularFile).sorted().toList()){String name=folder.relativize(file).toString().replace('\\','/');if(wanted.test(name))entries.put(prefix+name,Files.readAllBytes(file));}}
    }

    /** Removes the waits Brasfoot adds to a screen change. Same arguments and results as the original calls, so the stack frames stay untouched. */
    private static int speed(Map<String,byte[]> entries){
        int patches=0;
        for(String name:new String[]{"components/E","components/F","components/N","components/c","a/cD","a/dz","a/dV","best/f","best/S","best/U","best/M","d/av"}) {
            ClassReader reader=new ClassReader(entries.get(name+".class"));ClassNode node=new ClassNode();reader.accept(node,0);
            for(MethodNode m:node.methods)for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
                MethodInsnNode c=(MethodInsnNode)i;
                if(c.owner.equals("mods/GameSpeed"))patches++;
                else if((name.equals("best/U")||name.equals("d/av"))&&c.owner.equals("java/io/ObjectInputStream")&&c.name.equals("<init>")&&!isBuffered(i.getPrevious())){m.instructions.insertBefore(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","buffered","(Ljava/io/InputStream;)Ljava/io/InputStream;",false));patches++;}
                else if(m.name.equals("paintComponent")&&c.owner.equals("javax/imageio/ImageIO")&&c.name.equals("read")&&c.desc.equals("(Ljava/io/File;)Ljava/awt/image/BufferedImage;")){c.owner="mods/GameSpeed";c.name="readImage";patches++;}
                else if(name.equals("best/f")&&m.name.equals("ap")&&c.owner.equals("a/eg")&&c.name.equals("ru")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","autoSave","(Ljava/lang/Object;)V",false));patches++;}
                else if(name.equals("best/S")&&(m.name.equals("<init>")||m.name.equals("aZ"))&&c.owner.equals("javax/swing/JFrame")&&c.name.equals("setVisible")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","showFrame","(Ljavax/swing/JFrame;Z)V",false));patches++;}
                else if(name.equals("best/M")&&m.name.equals("<init>")&&c.owner.equals("java/lang/Class")&&c.name.equals("getResourceAsStream")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","resource","(Ljava/lang/Class;Ljava/lang/String;)Ljava/io/InputStream;",false));patches++;}
                else if(name.equals("a/dV")&&m.name.equals("qb")&&c.owner.equals("javax/sound/sampled/Clip")&&c.name.equals("close")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/GameSpeed","closeClip","(Ljavax/sound/sampled/Clip;)V",false));patches++;}
            }
            write(entries,name,reader,node);
        }
        return patches;
    }
    private static boolean isBuffered(AbstractInsnNode i){return i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.equals("mods/GameSpeed");}

    /** Repairs the start of a career (see mods.CareerStart). */
    private static int career(Map<String,byte[]> entries){
        int patches=0;
        for(String name:new String[]{"c/a","f/q","a/jH","best/f"}) {
            ClassReader reader=new ClassReader(entries.get(name+".class"));ClassNode node=new ClassNode();reader.accept(node,0);
            for(MethodNode m:node.methods)for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
                MethodInsnNode c=(MethodInsnNode)i;AbstractInsnNode previous=i.getPrevious(),next=i.getNext();
                if(c.owner.equals("mods/CareerStart"))patches++;
                // c.a.c opens a saved career, but skipped everything when the game already had a window: that condition goes away.
                else if(name.equals("c/a")&&c.owner.equals("best/n")&&c.name.equals("db")){if(next.getOpcode()!=Opcodes.IFNONNULL)throw new IllegalStateException("Estrutura inesperada: janela da carreira salva");m.instructions.remove(next);m.instructions.remove(i);}
                else if(name.equals("c/a")&&c.owner.equals("best/S")&&c.name.equals("<init>")){m.instructions.remove(previous.getPrevious());m.instructions.remove(previous);m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","mainWindow","()V",false));patches++;}
                // f.q.ya prepares the World Cup: only the draw of the first season returns right after it.
                else if(c.owner.equals("f/q")&&c.name.equals("Bu")&&next.getOpcode()==Opcodes.RETURN){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","firstWorldCup","(Lf/q;)V",false));patches++;}
                // a.jH and best.f create the friendly tournament that opens a season.
                else if(c.owner.equals("f/L")&&c.name.equals("a")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/CareerStart","friendlyCup","(Lf/L;"+c.desc.substring(1),false));patches++;}
            }
            write(entries,name,reader,node);
        }
        return patches;
    }
    private static void write(Map<String,byte[]> entries,String name,ClassReader reader,ClassNode node){ClassWriter writer=new ClassWriter(reader,0);node.accept(writer);entries.put(name+".class",writer.toByteArray());}
}
