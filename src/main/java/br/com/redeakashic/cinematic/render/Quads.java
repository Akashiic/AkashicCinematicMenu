package br.com.redeakashic.cinematic.render;
import org.lwjgl.opengl.GL11;
/**
 * Joins consecutive quads with the same texture into one glBegin/glEnd. Under Angelica every glBegin/glEnd pair is a buffer
 * upload plus a draw call, and the menu used more than 500 of them per frame (one per letter).
 * Order, colours and coordinates do not change. Outside start()/finish(), or on another thread, each quad is drawn at once.
 */
final class Quads {
    private static Thread owner;private static boolean open;private static NativeTexture texture;
    private Quads(){}
    private static boolean batching(){return owner==Thread.currentThread();}
    /** Returns true when this caller opened the batch and must call finish(). */
    static synchronized boolean start(){
        if(owner!=null)return false;
        GL11.glShadeModel(GL11.GL_SMOOTH);owner=Thread.currentThread();open=false;texture=null;return true;
    }
    static synchronized void finish(){flush();if(batching())owner=null;}
    /** Must precede any GL call other than colour, texture coordinate and vertex while batching. */
    static void flush(){if(batching()&&open){open=false;GL11.glEnd();}}
    /** Untextured quads; set the colour next. */
    static void plain(){
        if(batching()){if(open&&texture==null)return;flush();texture=null;open=true;}
        else GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glBegin(GL11.GL_QUADS);
    }
    static void textured(NativeTexture t){
        if(batching()){if(open&&texture==t)return;flush();texture=t;open=true;}
        t.enable();GL11.glBegin(GL11.GL_QUADS);
    }
    static void end(){if(!batching())GL11.glEnd();}
    /** Untextured lines, never joined. */
    static void lines(){flush();GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glBegin(GL11.GL_LINES);}
}
