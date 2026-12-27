package br.com.redeakashic.cinematic.render;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
/**
 * Per-context owner. The splash thread always creates and deletes its own textures. The client thread, once keep(true) was
 * called on it, reuses one copy per file, so opening the menu again (back from Options, for instance) decodes nothing.
 */
final class NativeTexture implements AutoCloseable {
    private int id;
    static int live;
    final int width,height;
    /** covered[celula]: ha algum texel visivel nela; so calculado quando a textura vira malha (step > 0). */
    final boolean[] covered;final int columns,rows;
    private static final Map<String,NativeTexture> kept=new HashMap<String,NativeTexture>();
    private static volatile Thread keeper;private static boolean keeping;
    private boolean shared;private int users;
    /** Client thread only, with a GL context current. false drops every kept texture that no screen is using. */
    static void keep(boolean value){
        if(keeper==null)keeper=Thread.currentThread();if(keeper!=Thread.currentThread())return;
        keeping=value;if(value)return;
        for(Iterator<NativeTexture> it=kept.values().iterator();it.hasNext();){NativeTexture t=it.next();if(t.users<=0){t.delete();it.remove();}}
    }
    static NativeTexture of(String path,int step){
        if(keeper!=Thread.currentThread())return new NativeTexture(path,step);
        String key=path+"#"+step;NativeTexture t=kept.get(key);
        if(t==null){t=new NativeTexture(path,step);t.shared=true;kept.put(key,t);}
        t.users++;return t;
    }
    static int keptCount(){return kept.size();}
    NativeTexture(String path,int step){
        Quads.flush();
        // Memory cache: ImageIO.read(InputStream) would first copy each file to a temporary file on disk.
        try(InputStream stream=NativeLayout.open(path)){
            BufferedImage image=ImageIO.read(new MemoryCacheImageInputStream(stream));
            if(image==null)throw new IOException("Unreadable PNG/JPEG "+path);
            width=image.getWidth();height=image.getHeight();
            int max=GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
            if(width>Math.min(4096,max)||height>Math.min(4096,max)||width<1||height<1)throw new IOException("Texture dimensions unsupported");
            ByteBuffer buf=BufferUtils.createByteBuffer(width*height*4);
            columns=step>0?(width+step-1)/step:0;rows=step>0?(height+step-1)/step:0;covered=step>0?new boolean[columns*rows]:null;
            int[] line=new int[width];byte[] bytes=new byte[width*4],raw=raw(image);int bands=image.getColorModel().getNumComponents();
            for(int y=0;y<height;y++){
                if(raw!=null)for(int x=0,o=0,i=y*width*bands;x<width;x++,i+=bands){ // A,B,G,R or B,G,R in memory
                    int c=bands-1;bytes[o++]=raw[i+c];bytes[o++]=raw[i+c-1];bytes[o++]=raw[i+c-2];bytes[o++]=bands==4?raw[i]:(byte)255;
                }else{
                    image.getRGB(0,y,width,1,line,0,width);
                    for(int x=0,o=0;x<width;x++){int c=line[x];bytes[o++]=(byte)(c>>16);bytes[o++]=(byte)(c>>8);bytes[o++]=(byte)c;bytes[o++]=(byte)(c>>24);}
                }
                if(step>0)for(int x=0;x<width;x++)if(bytes[x*4+3]!=0)covered[y/step*columns+x/step]=true;
                buf.put(bytes);
            }buf.flip();image.flush();id=GL11.glGenTextures();if(id==0)throw new IOException("Texture allocation returned zero");live++;GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,GL12.GL_CLAMP_TO_EDGE);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT,1);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH,0);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS,0);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS,0);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,width,height,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,buf);
        }catch(IOException|RuntimeException|LinkageError ex){delete();throw new IllegalStateException("Texture init failed: "+path,ex);}
    }
    /** Pixel bytes when the layout is the plain one ImageIO gives for these files; null falls back to getRGB. */
    static byte[] raw(BufferedImage image){
        if(image.getType()!=BufferedImage.TYPE_4BYTE_ABGR&&image.getType()!=BufferedImage.TYPE_3BYTE_BGR)return null;
        WritableRaster r=image.getRaster();
        if(r.getParent()!=null||!(r.getDataBuffer() instanceof DataBufferByte)||r.getDataBuffer().getNumBanks()!=1)return null;
        byte[] data=((DataBufferByte)r.getDataBuffer()).getData();
        return data.length==image.getWidth()*image.getHeight()*image.getColorModel().getNumComponents()?data:null;
    }
    void enable(){
        if(id==0)throw new IllegalStateException("Texture disposed");
        GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
    }
    /** Opens (or continues) quads with this texture; end with Quads.end(). */
    void begin(double alpha,int rgb){
        Quads.textured(this);
        GL11.glColor4d(((rgb>>16)&255)/255.0,((rgb>>8)&255)/255.0,(rgb&255)/255.0,Math.max(0,Math.min(1,alpha)));
    }
    void draw(double x,double y,double w,double h,double alpha){draw(x,y,w,h,0,0,1,1,alpha,0xFFFFFF);}
    void draw(double x,double y,double w,double h,double u0,double v0,double u1,double v1,double alpha,int rgb){
        begin(alpha,rgb);
        GL11.glTexCoord2d(u0,v0);GL11.glVertex2d(x,y);GL11.glTexCoord2d(u1,v0);GL11.glVertex2d(x+w,y);
        GL11.glTexCoord2d(u1,v1);GL11.glVertex2d(x+w,y+h);GL11.glTexCoord2d(u0,v1);GL11.glVertex2d(x,y+h);Quads.end();
    }
    private void delete(){if(id!=0){Quads.flush();GL11.glDeleteTextures(id);id=0;live--;}}
    @Override public void close(){
        if(!shared){delete();return;}
        if(users>0)users--;if(users==0&&!keeping&&id!=0){delete();kept.values().remove(this);}
    }
}
