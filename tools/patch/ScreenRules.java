import java.awt.Component;
import java.util.*;
import javax.swing.*;
import javax.swing.table.TableColumn;
import javax.swing.text.JTextComponent;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

/**
 * Sends Brasfoot's own calls that color, open and close screens to the mod. Every replacement takes the same values from the
 * stack and leaves the same result, so the classes keep their stack frames untouched. Calls already replaced are only counted.
 */
final class ScreenRules {
    private static final String COLOR="(Ljava/awt/Color;)V",FLAG="(Z)V",NUMBER="(I)V",ICON="(Ljavax/swing/Icon;)V";
    /** Kind of the receiver, original call, and who answers it now. */
    private static final Object[][] CALLS={
        {Component.class,"setForeground",COLOR,"Theme.setForeground"},{Component.class,"setBackground",COLOR,"Theme.setBackground"},{Component.class,"setFont","(Ljava/awt/Font;)V","Theme.setFont"},
        {JComponent.class,"setBorder","(Ljavax/swing/border/Border;)V","Theme.setBorder"},{JLabel.class,"setIcon",ICON,"Theme.setIcon"},{AbstractButton.class,"setIcon",ICON,"Theme.setIcon"},
        {AbstractButton.class,"setRolloverIcon",ICON,"Theme.ignoreIcon"},{AbstractButton.class,"setPressedIcon",ICON,"Theme.ignoreIcon"},{AbstractButton.class,"setDisabledIcon",ICON,"Theme.ignoreIcon"},
        {JTable.class,"setSelectionBackground",COLOR,"Theme.ignoreColor"},{JTable.class,"setSelectionForeground",COLOR,"Theme.ignoreColor"},{JTable.class,"setGridColor",COLOR,"Theme.ignoreColor"},{JTextComponent.class,"setDisabledTextColor",COLOR,"Theme.ignoreColor"},
        {JTable.class,"setShowGrid",FLAG,"Theme.ignoreFlag"},{JTable.class,"setShowHorizontalLines",FLAG,"Theme.ignoreFlag"},{JTable.class,"setShowVerticalLines",FLAG,"Theme.ignoreFlag"},
        {JTable.class,"setIntercellSpacing","(Ljava/awt/Dimension;)V","Theme.ignoreSpacing"},{JTable.class,"setRowHeight",NUMBER,"Theme.setRowHeight"},{JTable.class,"setAutoResizeMode",NUMBER,"Tables.setAutoResizeMode"},
        {TableColumn.class,"setPreferredWidth",NUMBER,"Tables.setPreferredWidth"},{TableColumn.class,"setWidth",NUMBER,"Tables.setPreferredWidth"},{TableColumn.class,"setMinWidth",NUMBER,"Tables.setMinWidth"},{TableColumn.class,"setMaxWidth",NUMBER,"Tables.setMaxWidth"},
        {JDialog.class,"setVisible",FLAG,"Shell.setVisible"},{JDialog.class,"dispose","()V","Shell.dispose"},{JDialog.class,"pack","()V","Shell.pack"}
    };
    private static final String[][] STATIC_CALLS={
        {"javax/swing/JOptionPane","showConfirmDialog","(Ljava/awt/Component;Ljava/lang/Object;Ljava/lang/String;I)I","Shell.showConfirmDialog"},
        {"javax/swing/JOptionPane","showMessageDialog","(Ljava/awt/Component;Ljava/lang/Object;Ljava/lang/String;I)V","Shell.showMessageDialog"},
        {"javax/swing/JColorChooser","showDialog","(Ljava/awt/Component;Ljava/lang/String;Ljava/awt/Color;)Ljava/awt/Color;","Shell.showColorDialog"},
        {"javax/swing/UIManager","setLookAndFeel","(Ljava/lang/String;)V","Theme.ignoreLookAndFeel"},{"javax/swing/UIManager","put","(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;","Theme.ignoreDefault"}
    };
    /** Here a color that is not a constant is information: a club, a position, a zone of the table or a sample to choose from. */
    private static final Set<String> DATA=new HashSet<>(Arrays.asList("a/aX","a/bb","d/ac","d/ag","d/ah","b/aG","b/aH","b/ah"));
    /** Here the club colors were painted over the whole screen, which now belongs to the theme. */
    private static final Set<String> NO_CLUB_COLORS=new HashSet<>(Arrays.asList("a/eg","components/m"));
    private static final Set<String> CLUB_COLORS=new HashSet<>(Arrays.asList("best/ah.kB","best/ah.kC","components/e.getCorF","components/e.getCorT","e/t.getCorF","e/t.getCorT"));

    private final Map<String,byte[]> entries;private final Map<String,Class<?>> kinds=new HashMap<>();private final Map<String,Integer> counts=new TreeMap<>();
    private ScreenRules(Map<String,byte[]> entries){this.entries=entries;}

    /** Returns how many calls of the whole game go to the mod, by destination. */
    static Map<String,Integer> apply(Map<String,byte[]> entries){
        ScreenRules rules=new ScreenRules(entries);
        for(String name:new ArrayList<>(entries.keySet()))if(name.matches("(a|b|best|c|components|d|e|f|forms|h)/[^/]+[.]class")&&version(entries.get(name))<=63)rules.patch(name);
        return rules.counts;
    }
    private static int version(byte[] code){return code[6]<<8|code[7]&255;}

    private void patch(String file){
        ClassReader reader=new ClassReader(entries.get(file));ClassNode node=new ClassNode();boolean changed=false;
        // Before version 50 the virtual machine does not use stack frames, and this library cannot write them back.
        reader.accept(node,version(entries.get(file))<50?ClassReader.SKIP_FRAMES:0);
        for(MethodNode m:node.methods)for(AbstractInsnNode i:m.instructions.toArray()){
            if(i.getOpcode()==Opcodes.PUTSTATIC&&((FieldInsnNode)i).owner.equals("best/S")&&((FieldInsnNode)i).name.equals("gJ")&&i.getPrevious().getOpcode()==Opcodes.ICONST_1){
                // On small monitors Brasfoot put its fixed-size screens inside scroll bars; the new ones fit by themselves.
                m.instructions.set(i.getPrevious(),new InsnNode(Opcodes.ICONST_0));changed=true;
            }
            if(!(i instanceof MethodInsnNode))continue;
            MethodInsnNode c=(MethodInsnNode)i;
            if(c.owner.equals("best/F")&&c.name.equals("fS")){m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/Icons","status","(Lbest/F;)Ljavax/swing/Icon;",false));count("Icons.status");changed=true;continue;}
            if(c.owner.startsWith("mods/")){if(c.owner.equals("mods/Theme")||c.owner.equals("mods/Icons")||c.owner.equals("mods/Tables")||c.owner.equals("mods/Shell"))count(c.owner.substring(5)+"."+c.name);continue;}
            String target=target(node.name,m,c);
            if(target==null)continue;
            String[] to=target.split("[.]");Class<?> kind=null;
            for(Object[] call:CALLS)if(call[3].equals(target)&&c.getOpcode()!=Opcodes.INVOKESTATIC)kind=(Class<?>)call[0];
            if(target.startsWith("Theme.set")&&!target.equals("Theme.setBorder")&&!target.equals("Theme.setRowHeight")||target.startsWith("Theme.ignore"))kind=Component.class;
            if(target.equals("Shell.showScreen"))kind=JFrame.class;
            String desc=c.getOpcode()==Opcodes.INVOKESTATIC?c.desc:"(L"+kind.getName().replace('.','/')+";"+c.desc.substring(1);
            m.instructions.set(i,new MethodInsnNode(Opcodes.INVOKESTATIC,"mods/"+to[0],to[1],desc,false));count(target);changed=true;
        }
        if(!changed)return;
        ClassWriter writer=new ClassWriter(reader,0);node.accept(writer);entries.put(file,writer.toByteArray());
    }
    private void count(String target){counts.merge(target,1,Integer::sum);}

    private String target(String owner,MethodNode in,MethodInsnNode c){
        if(c.getOpcode()==Opcodes.INVOKESTATIC){for(String[] call:STATIC_CALLS)if(call[0].equals(c.owner)&&call[1].equals(c.name)&&call[2].equals(c.desc))return call[3];return null;}
        if(owner.equals("best/S")&&c.owner.equals("javax/swing/JFrame")&&c.name.equals("add")&&c.desc.equals("(Ljava/awt/Component;Ljava/lang/Object;)V"))return "Shell.showScreen";
        // An override that calls its own super method would come back to itself.
        if(c.getOpcode()==Opcodes.INVOKESPECIAL&&in.name.equals(c.name))return null;
        for(Object[] call:CALLS){
            if(!call[1].equals(c.name)||!call[2].equals(c.desc)||!((Class<?>)call[0]).isAssignableFrom(kind(c.owner)))continue;
            if(!c.desc.equals(COLOR)||!c.name.endsWith("ground")||c.name.startsWith("setSelection"))return (String)call[3];
            AbstractInsnNode argument=c.getPrevious();
            if(argument instanceof MethodInsnNode&&CLUB_COLORS.contains(((MethodInsnNode)argument).owner+"."+((MethodInsnNode)argument).name))return NO_CLUB_COLORS.contains(owner)?"Theme.ignoreColor":"Theme.setData"+c.name.substring(3);
            return DATA.contains(owner)&&!constant(argument)?"Theme.setData"+c.name.substring(3):(String)call[3];
        }
        return null;
    }
    private static boolean constant(AbstractInsnNode color){
        if(color.getOpcode()==Opcodes.GETSTATIC)return true;
        if(!(color instanceof MethodInsnNode)||!((MethodInsnNode)color).owner.equals("java/awt/Color")||!((MethodInsnNode)color).name.equals("<init>"))return false;
        for(AbstractInsnNode i=color.getPrevious();i.getOpcode()!=Opcodes.NEW;i=i.getPrevious())if(i.getOpcode()==Opcodes.IALOAD||i.getOpcode()==Opcodes.AALOAD||i.getOpcode()==Opcodes.ILOAD)return false;
        return true;
    }
    /** The class of the JDK that a class of the game comes from. */
    private Class<?> kind(String name){
        Class<?> known=kinds.get(name);
        if(known!=null)return known;
        byte[] code=entries.get(name+".class");Class<?> kind=Object.class;
        if(code!=null)kind=version(code)>63?Object.class:kind(new ClassReader(code).getSuperName());
        else if(!name.startsWith("["))try{kind=Class.forName(name.replace('/','.'),false,ScreenRules.class.getClassLoader());}catch(ClassNotFoundException|LinkageError library){/* Not a component. */}
        kinds.put(name,kind);return kind;
    }
}
