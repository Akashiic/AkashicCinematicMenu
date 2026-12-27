package br.com.redeakashic.cinematic.client;
import br.com.redeakashic.cinematic.bootstrap.MenuFrameRate;
import br.com.redeakashic.cinematic.render.*;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.Display;
/** Loads the menu under the loading screen, keeps it between menu screens and lets it go inside a world. */
public final class MenuPreload {
    private static boolean kept,failed;private static int monitorHz=-1;
    /** FMLLoadCompleteEvent: last stage before Forge ends the loading screen. The bar counts real files, not time. */
    @SuppressWarnings("deprecation") // Forge marks ProgressManager "may change"; its 1.7.10 API is final.
    static void run(final Logger log){
        long start=System.nanoTime();final int[] done={0};
        final cpw.mods.fml.common.ProgressManager.ProgressBar bar=cpw.mods.fml.common.ProgressManager.push("Menu principal",MenuAssets.STEPS);
        try{
            MenuAssets.preload(Math.max(160,Display.getWidth()),Math.max(120,Display.getHeight()),new MenuAssets.Progress(){
                @Override public void step(String name){done[0]++;bar.step(name);}
            });
            kept=true;log.info("Menu preloaded during loading in "+(System.nanoTime()-start)/1000000L+" ms");
        }catch(RuntimeException|LinkageError ex){log.warn("Menu preload unavailable; it will load when it opens.",ex);}
        finally{while(done[0]++<MenuAssets.STEPS)bar.step("");cpw.mods.fml.common.ProgressManager.pop(bar);}
    }
    /** Called by our screens once per frame. */
    static void frame(Minecraft mc){
        if(mc.field_71441_e!=null)return;
        if(monitorHz<0){ // Once: the window's own mode has no rate, and lwjgl3ify asks the window thread for the desktop one.
            try{monitorHz=Math.max(0,Display.getDesktopDisplayMode().getFrequency());}catch(RuntimeException|LinkageError ex){monitorHz=0;}
        }
        MenuFrameRate.frame(mc.field_71474_y.field_74350_i,monitorHz);
    }
    @SubscribeEvent @SuppressWarnings("try") public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||failed)return;
        Minecraft mc=Minecraft.func_71410_x();boolean wanted=mc.field_71441_e==null;if(wanted==kept)return;
        kept=wanted;
        try(RawScope scope=new RawScope(Math.max(1,mc.field_71443_c),Math.max(1,mc.field_71440_d))){MenuAssets.keep(wanted);}
        catch(RuntimeException|LinkageError ex){failed=true;System.err.println("[AkashicCinematic] Menu texture release: "+ex);}
    }
}
