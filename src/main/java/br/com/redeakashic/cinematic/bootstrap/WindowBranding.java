package br.com.redeakashic.cinematic.bootstrap;
import java.io.IOException;
import br.com.redeakashic.cinematic.core.WindowIdentity;
import org.lwjgl.opengl.Display;
/**
 * Window title and icon, handed over BEFORE the window exists, exactly like Minecraft does: LWJGL applies them while creating it.
 * Never call Display.setIcon on an open window. Under lwjgl3ify the window belongs to another thread, which waits without
 * handling messages; on Windows SDL_SetWindowIcon then never returns (0.7.0-alpha.13 to alpha.15 froze on a black screen).
 */
public final class WindowBranding {
    private WindowBranding(){}
    /** Called by Minecraft.startGame right before Forge creates the window, after the vanilla title and icon. */
    public static void beforeWindow(){
        if(Boolean.getBoolean("akashic.cinematic.disabled"))return;
        try{
            if(Display.isCreated()){System.err.println("[AkashicCinematic] Window already open; keeping its title and icon");return;}
            Display.setTitle(WindowIdentity.TITLE);Display.setIcon(WindowIdentity.icons());
            System.out.println("[AkashicCinematic] Window title and icon ready before the window opens");
        }catch(IOException|RuntimeException|LinkageError ex){System.err.println("[AkashicCinematic] Window title/icon unavailable; keeping the original: "+ex);}
    }
}
