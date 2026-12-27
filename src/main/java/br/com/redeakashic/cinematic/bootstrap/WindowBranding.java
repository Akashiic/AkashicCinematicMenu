package br.com.redeakashic.cinematic.bootstrap;
import java.io.IOException;
import br.com.redeakashic.cinematic.core.WindowIdentity;
import org.lwjgl.opengl.Display;
/** Window title and icon, on the main thread. A failure keeps whatever the game had. */
public final class WindowBranding {
    private static boolean failed,iconDone;
    private WindowBranding(){}
    /** Safe to repeat: the icon is sent once and the title only when something else replaced it. */
    public static void apply(){
        if(failed||Boolean.getBoolean("akashic.cinematic.disabled"))return;
        try{
            if(!Display.isCreated())return;
            if(!WindowIdentity.TITLE.equals(Display.getTitle()))Display.setTitle(WindowIdentity.TITLE);
            if(!iconDone){iconDone=true;Display.setIcon(WindowIdentity.icons());System.out.println("[AkashicCinematic] Window title and icon applied");}
        }catch(IOException|RuntimeException|LinkageError ex){failed=true;System.err.println("[AkashicCinematic] Window title/icon unavailable; keeping the original: "+ex);}
    }
}
