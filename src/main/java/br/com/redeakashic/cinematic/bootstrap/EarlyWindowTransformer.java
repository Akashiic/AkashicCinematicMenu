package br.com.redeakashic.cinematic.bootstrap;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
/**
 * Independent, fail-open splices in Minecraft: title/icon right before Forge creates the window, and the first frame
 * once graphics are ready, before FML creates the progress renderer. The menu frame limit is in FrameRateTransformer.
 */
public final class EarlyWindowTransformer implements IClassTransformer {
    private static final String TARGET="net.minecraft.client.Minecraft";
    private static final String HOOK="br/com/redeakashic/cinematic/bootstrap/EarlyWindowHooks";
    private static final String BRANDING="br/com/redeakashic/cinematic/bootstrap/WindowBranding";
    @Override public byte[] transform(String name,String transformedName,byte[] input){
        if(input==null||(!TARGET.equals(name)&&!TARGET.equals(transformedName)))return input;
        if(Boolean.getBoolean("akashic.cinematic.disabled"))return input;
        try{
            ClassNode node=new ClassNode();new ClassReader(input).accept(node,0);
            boolean changed=spliceBranding(node);changed|=FrameRateTransformer.spliceVanilla(node);
            if(!Boolean.getBoolean("akashic.cinematic.disableSplash"))changed|=spliceGraphicsReady(node);
            if(!changed)return input;
            ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(out);
            return out.toByteArray();
        }catch(RuntimeException|LinkageError ex){System.err.println("[AkashicCinematic] Early-window splice rejected: "+ex);return input;}
    }
    private static boolean spliceBranding(ClassNode node){
        MethodNode target=null;MethodInsnNode anchor=null;int count=0;
        for(Object object:node.methods){MethodNode m=(MethodNode)object;
            for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())if(i instanceof MethodInsnNode){MethodInsnNode call=(MethodInsnNode)i;
                if(call.owner.equals(BRANDING))return false;
                if(call.getOpcode()==Opcodes.INVOKESTATIC&&call.owner.equals("net/minecraftforge/client/ForgeHooksClient")&&call.name.equals("createDisplay")&&call.desc.equals("()V")){count++;target=m;anchor=call;}
            }
        }
        if(count!=1||target==null){System.err.println("[AkashicCinematic] Window-creation anchor unsupported: "+count+"; original title and icon retained");return false;}
        target.instructions.insertBefore(anchor,new MethodInsnNode(Opcodes.INVOKESTATIC,BRANDING,"beforeWindow","()V",false));
        System.out.println("[AkashicCinematic] Window title/icon hook installed before createDisplay in "+target.name);
        return true;
    }
    private static boolean spliceGraphicsReady(ClassNode node){
        MethodNode target=null;MethodInsnNode anchor=null;int count=0;
        for(Object object:node.methods){MethodNode m=(MethodNode)object;
            if(!m.desc.equals("()V"))continue;
            for(AbstractInsnNode i=m.instructions.getFirst();i!=null;i=i.getNext())if(i instanceof MethodInsnNode){MethodInsnNode call=(MethodInsnNode)i;
                if(call.owner.equals(HOOK))return false;
                if(call.getOpcode()==Opcodes.INVOKESTATIC&&call.owner.equals("net/minecraft/client/renderer/OpenGlHelper")&&call.desc.equals("()V")&&(call.name.equals("func_77474_a")||call.name.equals("initializeTextures"))){count++;target=m;anchor=call;}
            }
        }
        if(count!=1||target==null){System.err.println("[AkashicCinematic] Early-window anchor unsupported: "+count+"; original retained");return false;}
        target.instructions.insert(anchor,new MethodInsnNode(Opcodes.INVOKESTATIC,HOOK,"graphicsReady","()V",false));
        System.out.println("[AkashicCinematic] Graphics-ready hook installed after OpenGlHelper in "+target.name);
        return true;
    }
}
