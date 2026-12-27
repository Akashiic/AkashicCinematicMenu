package br.com.redeakashic.cinematic.bootstrap;
/**
 * Minecraft 1.7.10 (and Angelica, by default) hold every screen outside a world at 30 FPS, right after a loading screen that
 * runs at up to 100. While one of our screens is being drawn, the limit becomes the player's own, up to the monitor rate.
 * Angelica's idle/unfocused reductions still apply. No settings are changed.
 */
public final class MenuFrameRate {
    private static final long ACTIVE_NANOS=500_000_000L;
    private static volatile long lastFrame;private static volatile int target;
    private MenuFrameRate(){}
    /** Called by our screens each frame, outside a world. hz=0 when the monitor rate is unknown. */
    public static void frame(int userLimit,int hz){
        int limit=Math.min(userLimit<=0?Integer.MAX_VALUE:userLimit,hz>=50&&hz<=500?hz:60);
        target=limit;lastFrame=System.nanoTime();
    }
    private static boolean active(){return target>0&&System.nanoTime()-lastFrame<ACTIVE_NANOS;}
    /** Angelica FpsReducer.effectiveCap: first argument. */
    public static int userLimit(int original,boolean inMenu){return inMenu&&active()?target:original;}
    /** Angelica FpsReducer.effectiveCap: second argument (true applies the 30 FPS menu cap). */
    public static boolean capped(boolean inMenu){return inMenu&&!active();}
    /** Minecraft.getLimitFramerate result. In a world the value is the player's limit and is never raised here. */
    public static int vanilla(int original,boolean inMenu){return inMenu&&active()?target:original;}
}
