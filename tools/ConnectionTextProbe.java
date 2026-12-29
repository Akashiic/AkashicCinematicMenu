import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.HashMap;
import br.com.redeakashic.cinematic.client.ConnectionScreenTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.*;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.*;
import net.minecraftforge.client.event.GuiScreenEvent;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.*;
/**
 * Draws the real "connection lost" screen of a compiled mod JAR with Minecraft's own FontRenderer, without Angelica (OI-27).
 * No game, server or login. Arguments: output PNG. Exit 1 when the letters are solid blocks. Run by run_connection_text_probe.py.
 */
public final class ConnectionTextProbe {
    private static final int W=1270,H=720,SCALE=2;
    private static final String REASON="Internal Exception: java.net.SocketException: Connection reset";
    private static Object unsafe()throws Exception{Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);return f.get(null);}
    private static void set(Class<?> c,Object o,String name,Object v)throws Exception{Field f=c.getDeclaredField(name);f.setAccessible(true);f.set(o,v);}
    /** The annotation @Cancelable is applied by a Forge transformer that does not run here. */
    private static final class Pre extends GuiScreenEvent.DrawScreenEvent.Pre {
        Pre(GuiScreen g){super(g,-1,-1,0);}
        @Override public boolean isCancelable(){return true;}
    }
    public static void main(String[] args)throws Exception{
        Display.setDisplayMode(new DisplayMode(W,H));Display.create();
        System.out.println("RENDERER="+GL11.glGetString(GL11.GL_RENDERER)+" GL="+GL11.glGetString(GL11.GL_VERSION));
        Minecraft mc=(Minecraft)((sun.misc.Unsafe)unsafe()).allocateInstance(Minecraft.class);
        set(Minecraft.class,null,"field_71432_P",mc);
        SimpleReloadableResourceManager res=new SimpleReloadableResourceManager(new IMetadataSerializer());
        res.func_110545_a(new DefaultResourcePack(new HashMap<String,File>()));
        set(Minecraft.class,mc,"field_110451_am",res);
        mc.field_71446_o=new TextureManager(res);mc.field_71474_y=new GameSettings();mc.field_71443_c=W;mc.field_71440_d=H;
        mc.field_71466_p=new FontRenderer(mc.field_71474_y,new ResourceLocation("textures/font/ascii.png"),mc.field_71446_o,false);
        mc.field_71466_p.func_110549_a(res);
        java.lang.reflect.Constructor<Locale> locale=Locale.class.getDeclaredConstructor();locale.setAccessible(true);
        for(Field f:I18n.class.getDeclaredFields())if(f.getType()==Locale.class){f.setAccessible(true);f.set(null,locale.newInstance());}
        GuiDisconnected gui=new GuiDisconnected(null,"Conex\u00e3o perdida",new ChatComponentText(REASON));
        gui.func_146280_a(mc,W/SCALE,H/SCALE);
        Field buttons=GuiScreen.class.getDeclaredField("field_146292_n");buttons.setAccessible(true);
        ((GuiButton)((java.util.List<?>)buttons.get(gui)).get(0)).field_146126_j="Voltar ao menu principal";
        // A frame of the game starts with the texture on; the theme has to cope with its own RawScope.
        GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glEnable(GL11.GL_ALPHA_TEST);GL11.glAlphaFunc(GL11.GL_GREATER,.1f);GL11.glColor4f(1,1,1,1);
        Pre event=new Pre(gui);
        new ConnectionScreenTheme(LogManager.getLogger("probe")).draw(event);
        if(!event.isCanceled())throw new AssertionError("theme did not draw the screen");
        if(!GL11.glIsEnabled(GL11.GL_TEXTURE_2D)||GL11.glGetError()!=0)throw new AssertionError("GL state not restored");
        GL11.glFinish();ByteBuffer b=BufferUtils.createByteBuffer(W*H*4);GL11.glReadPixels(0,0,W,H,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,b);
        BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int i=((H-1-y)*W+x)*4;im.setRGB(x,y,(b.get(i)&255)<<16|(b.get(i+1)&255)<<8|b.get(i+2)&255);}
        javax.imageio.ImageIO.write(im,"png",new File(args[0]));
        // Share of lit pixels inside the reason line: about a third for letters, most of it for solid blocks.
        int tw=mc.field_71466_p.func_78256_a(REASON),x0=W/2-tw/2*SCALE,y0=(H/SCALE/2-9/2)*SCALE,lit=0,total=0;
        for(int y=y0;y<y0+8*SCALE;y++)for(int x=x0;x<x0+tw*SCALE;x++){total++;if((im.getRGB(x,y)>>8&255)>140)lit++;}
        int percent=100*lit/total;boolean blocks=percent>55;
        System.out.println("REASON_LINE lit="+percent+"% letters="+(!blocks&&percent>10));
        Display.destroy();
        System.out.println("RESULT "+(!blocks&&percent>10?"PASSOU":"FALHOU"));if(blocks||percent<=10)System.exit(1);
    }
}
