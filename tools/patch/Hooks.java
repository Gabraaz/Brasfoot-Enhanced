import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

/**
 * Calls a method of the mod at the beginning or at the end of a method of the game. The list is in the folder hooks:
 *
 *   a/eg qA()V end MainDashboard.refreshRoster
 *
 * means "when a.eg.qA() ends, call mods.MainDashboard.refreshRoster(Object)" with the screen as argument. "replace" gives the
 * whole method to the mod. In a static method the argument is the field written after the destination, or null.
 */
final class Hooks {
    private Hooks(){}
    static int apply(Map<String,byte[]> entries,Path folder)throws IOException{
        Map<String,List<String[]>> byClass=new TreeMap<>();int total=0;
        try(DirectoryStream<Path> files=Files.newDirectoryStream(folder,"*.txt")){for(Path file:files)for(String line:Files.readAllLines(file))if(!line.trim().isEmpty()&&!line.startsWith("#")){
            String[] hook=line.trim().split("\\s+");if(hook.length<4)throw new IllegalArgumentException(file.getFileName()+": "+line);
            byClass.computeIfAbsent(hook[0],k->new ArrayList<>()).add(hook);total++;
        }}
        // Classes that had a hook in an older version lose it, even when they are not in the list any more.
        for(String old:new String[]{"a/iA","a/cz","a/jm","a/eg","a/gq","best/n"})byClass.computeIfAbsent(old,k->new ArrayList<>());
        for(Map.Entry<String,List<String[]>> e:byClass.entrySet()){
            byte[] code=entries.get(e.getKey()+".class");if(code==null)throw new IllegalStateException("Classe do jogo não encontrada: "+e.getKey());
            ClassNode node=new ClassNode();new ClassReader(code).accept(node,0);
            for(MethodNode m:node.methods)remove(m);
            for(String[] hook:e.getValue()){
                MethodNode found=null;for(MethodNode m:node.methods)if((m.name+m.desc).equals(hook[1]))found=m;
                if(found==null)throw new IllegalStateException("Método do jogo não encontrado: "+hook[0]+"."+hook[1]);
                insert(node.name,found,hook);
            }
            ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS|ClassWriter.COMPUTE_FRAMES){
                // The game classes are not in the class path of this program; no method patched here merges two of them.
                @Override protected String getCommonSuperClass(String a,String b){try{return super.getCommonSuperClass(a,b);}catch(Throwable unknown){return "java/lang/Object";}}
            };
            // Written once more from scratch, so that patching a patched class gives the same bytes.
            node.accept(writer);ClassNode done=new ClassNode();new ClassReader(writer.toByteArray()).accept(done,0);
            ClassWriter clean=new ClassWriter(0);done.accept(clean);entries.put(e.getKey()+".class",clean.toByteArray());
        }
        return total;
    }
    /** Rebuilds replace the previous hooks instead of stacking another call. */
    private static void remove(MethodNode m){
        for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode){
            MethodInsnNode c=(MethodInsnNode)i;
            if(!c.owner.startsWith("mods/")||!c.desc.equals("(Ljava/lang/Object;)V")||c.owner.equals("mods/GameSpeed")||c.owner.equals("mods/CareerStart"))continue;
            m.instructions.remove(i.getPrevious());m.instructions.remove(i);
        }
    }
    private static void insert(String owner,MethodNode m,String[] hook){
        String[] to=hook[3].split("[.]");boolean isStatic=(m.access&Opcodes.ACC_STATIC)!=0;
        if(hook[2].equals("replace")){
            m.instructions.clear();m.tryCatchBlocks.clear();if(m.localVariables!=null)m.localVariables.clear();m.instructions.add(call(owner,to,hook,isStatic));
            if(!m.desc.endsWith(")V"))throw new IllegalArgumentException("Só métodos sem resultado podem ser trocados: "+hook[0]+"."+hook[1]);
            m.instructions.add(new InsnNode(Opcodes.RETURN));
        }else if(hook[2].equals("end")){for(AbstractInsnNode i:m.instructions.toArray())if(i.getOpcode()>=Opcodes.IRETURN&&i.getOpcode()<=Opcodes.RETURN)m.instructions.insertBefore(i,call(owner,to,hook,isStatic));}
        else if(hook[2].equals("begin")){if(m.name.equals("<init>"))throw new IllegalArgumentException("Um construtor só aceita end: "+hook[0]);m.instructions.insert(call(owner,to,hook,isStatic));}
        else throw new IllegalArgumentException("Lugar desconhecido: "+hook[2]);
    }
    private static InsnList call(String owner,String[] to,String[] hook,boolean isStatic){
        InsnList code=new InsnList();
        if(!isStatic)code.add(new VarInsnNode(Opcodes.ALOAD,0));else if(hook.length>4){String[] field=hook[4].split(":");code.add(new FieldInsnNode(Opcodes.GETSTATIC,owner,field[0],field[1]));}else code.add(new InsnNode(Opcodes.ACONST_NULL));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/"+to[0],to[1],"(Ljava/lang/Object;)V",false));return code;
    }
}
