package br.com.redeakashic.cinematic.render;
import br.com.redeakashic.cinematic.core.SceneLayers;
import org.lwjgl.opengl.GL11;
/**
 * Decodes and uploads what the menu needs while the loading screen is still running, instead of all at once on the first
 * menu frame. Runs on the client thread, in the shared context Forge gives it for the vanilla textures; no new thread.
 */
public final class MenuAssets {
    public interface Progress{void step(String name);}
    public static final int STEPS=SceneLayers.values().length+2;
    private MenuAssets(){}
    public static void preload(int w,int h,Progress progress){
        int texture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D),alignment=GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT),
            length=GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH),pixels=GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS),rows=GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);
        try{
            NativeTexture.keep(true);
            for(SceneLayers layer:SceneLayers.values()){progress.step(layer.name());load(layer.file,SceneLayer.step(layer));load(layer.blur,0);}
            progress.step("EFFECTS");load(HeroEffects.FILE,0);load(BackdropRenderer.ART,0);load(BackdropRenderer.BLUR,0);
            progress.step("TEXT");NativeVisuals.prepareFonts(w,h);
        }finally{
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT,alignment);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH,length);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS,pixels);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS,rows);
            GL11.glFinish(); // The menu draws from another context: the uploads must be complete there.
        }
    }
    private static void load(String path,int step){NativeTexture.of(path,step).close();}
    /** Keeps the decoded menu between screens; false releases what no screen is using. Client thread, GL context current. */
    public static void keep(boolean value){NativeTexture.keep(value);}
}
