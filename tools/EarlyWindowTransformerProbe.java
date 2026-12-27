import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import br.com.redeakashic.cinematic.bootstrap.EarlyWindowTransformer;
/** args: jar, "forge" (createDisplay exists) or "vanilla" (it does not: the title/icon splice must fail open). */
public final class EarlyWindowTransformerProbe {
    private static final String NAME="net.minecraft.client.Minecraft",MOD="br/com/redeakashic/cinematic/bootstrap/";
    private static int checks;
    private static void check(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
    /** Method calls of the class, in order, as method|owner.name. */
    private static List<String> calls(byte[] data)throws Exception{
        ClassNode c=new ClassNode();new ClassReader(data).accept(c,0);List<String> out=new ArrayList<>();
        for(Object o:c.methods){MethodNode m=(MethodNode)o;
            for(AbstractInsnNode n=m.instructions.getFirst();n!=null;n=n.getNext())if(n instanceof MethodInsnNode)out.add(m.name+"|"+((MethodInsnNode)n).owner+"."+((MethodInsnNode)n).name);}
        return out;
    }
    private static int find(List<String> calls,String suffix){int at=-1;for(int i=0;i<calls.size();i++)if(calls.get(i).endsWith("|"+suffix)){check(at<0,"only one "+suffix);at=i;}return at;}
    private static byte[] run(byte[] in){return new EarlyWindowTransformer().transform(NAME,NAME,in);}
    public static void main(String[] args)throws Exception{
        boolean forge=args[1].equals("forge");byte[] in;
        try(ZipFile z=new ZipFile(args[0]);InputStream s=z.getInputStream(z.getEntry("net/minecraft/client/Minecraft.class"));ByteArrayOutputStream o=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];for(int n;(n=s.read(b))!=-1;)o.write(b,0,n);in=o.toByteArray();
        }
        byte[] once=run(in);List<String> c=calls(once);
        int brand=find(c,MOD+"WindowBranding.beforeWindow"),ready=find(c,MOD+"EarlyWindowHooks.graphicsReady");
        check(ready>0&&(c.get(ready-1).endsWith("OpenGlHelper.func_77474_a")||c.get(ready-1).endsWith("OpenGlHelper.initializeTextures")),"graphicsReady right after OpenGlHelper");
        int limit=find(c,MOD+"MenuFrameRate.vanilla");
        check(limit>=0&&(c.get(limit).startsWith("func_90020_K|")||c.get(limit).startsWith("getLimitFramerate|")),"30 FPS menu limit routed through MenuFrameRate");
        if(forge){
            check(brand>0&&c.get(brand+1).endsWith("|net/minecraftforge/client/ForgeHooksClient.createDisplay"),"title/icon right before the window is created");
            check(brand<ready,"title/icon before graphicsReady");
            String method=c.get(brand).substring(0,c.get(brand).indexOf('|')+1);int title=-1,icon=-1;
            for(int i=0;i<c.size();i++)if(c.get(i).startsWith(method)){if(c.get(i).endsWith("opengl/Display.setTitle"))title=i;if(c.get(i).endsWith("opengl/Display.setIcon"))icon=i;}
            check(title>=0&&title<brand,"after the vanilla title");check(icon>=0&&icon<brand,"after the vanilla icon");
        }else check(brand<0,"no Forge anchor: title/icon untouched");
        check(calls(run(once)).equals(c),"second pass does not duplicate hooks");
        System.setProperty("akashic.cinematic.disableSplash","true");List<String> noSplash=calls(run(in));System.clearProperty("akashic.cinematic.disableSplash");
        check(find(noSplash,MOD+"EarlyWindowHooks.graphicsReady")<0&&(find(noSplash,MOD+"WindowBranding.beforeWindow")>=0)==forge,"disableSplash keeps only title/icon");
        System.setProperty("akashic.cinematic.disabled","true");check(run(in)==in,"kill switch");System.clearProperty("akashic.cinematic.disabled");
        byte[] junk={1,2,3};check(run(junk)==junk,"malformed fail-open");
        System.out.println("EarlyWindowTransformerProbe "+args[1]+": checks="+checks+" failures=0");
    }
}
