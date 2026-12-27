package br.com.redeakashic.cinematic.bootstrap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
/** Fail-open: routes the 30 FPS menu limit through MenuFrameRate, in Angelica's reducer. The vanilla one is in EarlyWindowTransformer. */
public final class FrameRateTransformer implements IClassTransformer {
    private static final String TARGET="com.gtnewhorizons.angelica.rendering.FpsReducer";
    static final String HOOK="br/com/redeakashic/cinematic/bootstrap/MenuFrameRate";
    @Override public byte[] transform(String name,String transformedName,byte[] input){
        if(input==null||(!TARGET.equals(name)&&!TARGET.equals(transformedName))||Boolean.getBoolean("akashic.cinematic.disabled"))return input;
        try{
            ClassNode node=new ClassNode();new ClassReader(input).accept(node,0);MethodNode target=null;int count=0;
            for(Object o:node.methods){MethodNode m=(MethodNode)o;if(m.name.equals("effectiveCap")&&m.desc.equals("(IZ)I")&&(m.access&Opcodes.ACC_STATIC)!=0){target=m;count++;}}
            if(count!=1||target==null){System.err.println("[AkashicCinematic] Angelica menu frame limit unsupported: "+count+"; original retained");return input;}
            for(AbstractInsnNode i=target.instructions.getFirst();i!=null;i=i.getNext())if(i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.equals(HOOK))return input;
            InsnList head=new InsnList();
            head.add(new VarInsnNode(Opcodes.ILOAD,0));head.add(new VarInsnNode(Opcodes.ILOAD,1));head.add(new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"userLimit","(IZ)I",false));head.add(new VarInsnNode(Opcodes.ISTORE,0));
            head.add(new VarInsnNode(Opcodes.ILOAD,1));head.add(new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"capped","(Z)Z",false));head.add(new VarInsnNode(Opcodes.ISTORE,1));
            target.instructions.insert(head);
            ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(out);
            System.out.println("[AkashicCinematic] Menu frame limit hook installed in Angelica");return out.toByteArray();
        }catch(RuntimeException|LinkageError ex){System.err.println("[AkashicCinematic] Angelica frame limit splice rejected: "+ex);return input;}
    }
    /** Minecraft.getLimitFramerate(): theWorld==null && currentScreen!=null ? 30 : limitFramerate. Wraps only the constant 30. */
    static boolean spliceVanilla(ClassNode node){
        List<AbstractInsnNode> limits=new ArrayList<AbstractInsnNode>();MethodNode target=null;
        for(Object o:node.methods){MethodNode m=(MethodNode)o;if(!m.desc.equals("()I")||!(m.name.equals("func_90020_K")||m.name.equals("getLimitFramerate")))continue;
            target=m;for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext()){
                if(i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.equals(HOOK))return false;
                if(i instanceof IntInsnNode&&i.getOpcode()==Opcodes.BIPUSH&&((IntInsnNode)i).operand==30)limits.add(i);
            }
        }
        if(target==null||limits.size()!=1){System.err.println("[AkashicCinematic] Menu frame limit anchor unsupported: "+limits.size()+"; original retained");return false;}
        InsnList wrap=new InsnList();wrap.add(new InsnNode(Opcodes.ICONST_1));wrap.add(new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"vanilla","(IZ)I",false));
        target.instructions.insert(limits.get(0),wrap);
        System.out.println("[AkashicCinematic] Menu frame limit hook installed in "+target.name);return true;
    }
}
