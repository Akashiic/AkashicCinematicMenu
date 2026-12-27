import java.io.*;
import java.lang.reflect.Method;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import br.com.redeakashic.cinematic.bootstrap.FrameRateTransformer;
import br.com.redeakashic.cinematic.bootstrap.MenuFrameRate;
/** No args: runs the hook on a class with Angelica's signature. Optional arg: a real Angelica jar, checked structurally. */
public final class FrameRateTransformerProbe {
    private static final String NAME="com.gtnewhorizons.angelica.rendering.FpsReducer";private static int checks;
    private static void check(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
    private static byte[] run(byte[] in){return new FrameRateTransformer().transform(NAME,NAME,in);}
    private static int hooks(byte[] data){
        ClassNode c=new ClassNode();new ClassReader(data).accept(c,0);int n=0;
        for(Object o:c.methods)for(AbstractInsnNode i=((MethodNode)o).instructions.getFirst();i!=null;i=i.getNext())
            if(i instanceof MethodInsnNode&&((MethodInsnNode)i).owner.endsWith("/MenuFrameRate")){check(((MethodNode)o).name.equals("effectiveCap"),"only effectiveCap");n++;}
        return n;
    }
    /** effectiveCap(user,inMenu) = inMenu ? min(user,30) : user, as in Angelica with the default options. */
    private static byte[] model(String method){
        ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);w.visit(Opcodes.V1_6,Opcodes.ACC_PUBLIC,NAME.replace('.','/'),null,"java/lang/Object",null);
        MethodVisitor m=w.visitMethod(Opcodes.ACC_PUBLIC|Opcodes.ACC_STATIC,method,"(IZ)I",null,null);m.visitCode();Label world=new Label();
        m.visitVarInsn(Opcodes.ILOAD,1);m.visitJumpInsn(Opcodes.IFEQ,world);m.visitVarInsn(Opcodes.ILOAD,0);m.visitIntInsn(Opcodes.BIPUSH,30);
        m.visitMethodInsn(Opcodes.INVOKESTATIC,"java/lang/Math","min","(II)I",false);m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(world);m.visitVarInsn(Opcodes.ILOAD,0);m.visitInsn(Opcodes.IRETURN);m.visitMaxs(0,0);m.visitEnd();w.visitEnd();return w.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        final byte[] once=run(model("effectiveCap"));check(hooks(once)==2,"two hooks");check(hooks(run(once))==2,"second pass does not duplicate hooks");
        Class<?> c=new ClassLoader(FrameRateTransformerProbe.class.getClassLoader()){Class<?> load(){return defineClass(NAME,once,0,once.length);}}.load();
        Method cap=c.getMethod("effectiveCap",int.class,boolean.class);
        check(cap.invoke(null,120,true).equals(30),"another mod's screen keeps 30");check(cap.invoke(null,120,false).equals(120),"world");
        MenuFrameRate.frame(120,144);check(cap.invoke(null,30,true).equals(120),"our menu: player's limit");check(cap.invoke(null,45,false).equals(45),"world untouched while the menu is recent");
        MenuFrameRate.frame(260,75);check(cap.invoke(null,260,true).equals(75),"monitor rate");MenuFrameRate.frame(260,0);check(cap.invoke(null,260,true).equals(60),"unknown monitor: 60");
        MenuFrameRate.frame(20,60);check(cap.invoke(null,20,true).equals(20),"a lower player limit is respected");
        check(MenuFrameRate.vanilla(30,true)==20&&MenuFrameRate.vanilla(30,false)==30,"vanilla");
        Thread.sleep(600);check(cap.invoke(null,120,true).equals(30)&&MenuFrameRate.vanilla(30,true)==30,"back to 30 after our screens stop drawing");
        byte[] other=model("somethingElse");check(run(other)==other,"unknown layout fail-open");byte[] junk={1,2,3};check(run(junk)==junk,"malformed fail-open");
        System.setProperty("akashic.cinematic.disabled","true");byte[] in=model("effectiveCap");check(run(in)==in,"kill switch");System.clearProperty("akashic.cinematic.disabled");
        if(args.length>0)try(ZipFile z=new ZipFile(args[0]);InputStream s=z.getInputStream(z.getEntry(NAME.replace('.','/')+".class"));ByteArrayOutputStream o=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];for(int n;(n=s.read(b))!=-1;)o.write(b,0,n);check(hooks(run(o.toByteArray()))==2,"real Angelica");
        }
        System.out.println("FrameRateTransformerProbe"+(args.length>0?" (real jar)":"")+": checks="+checks+" failures=0");
    }
}
