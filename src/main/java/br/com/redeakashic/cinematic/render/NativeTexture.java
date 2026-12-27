package br.com.redeakashic.cinematic.render;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
/** Per-context owner. No global texture IDs shared across splash/main threads. */
final class NativeTexture implements AutoCloseable {
    private int id;
    static int live;
    final int width,height;
    /** covered[celula]: ha algum texel visivel nela; so calculado quando a textura vira malha (step > 0). */
    final boolean[] covered;final int columns,rows;
    NativeTexture(String path){this(path,0);}
    NativeTexture(String path,int step){
        try(InputStream stream=NativeLayout.open(path)){
            BufferedImage image=ImageIO.read(stream);
            if(image==null)throw new IOException("Unreadable PNG/JPEG "+path);
            width=image.getWidth();height=image.getHeight();
            int max=GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
            if(width>Math.min(4096,max)||height>Math.min(4096,max)||width<1||height<1)throw new IOException("Texture dimensions unsupported");
            ByteBuffer buf=BufferUtils.createByteBuffer(width*height*4);
            columns=step>0?(width+step-1)/step:0;rows=step>0?(height+step-1)/step:0;covered=step>0?new boolean[columns*rows]:null;
            int[] line=new int[width];byte[] bytes=new byte[width*4];
            for(int y=0;y<height;y++){
                image.getRGB(0,y,width,1,line,0,width);
                for(int x=0,o=0;x<width;x++){int c=line[x];bytes[o++]=(byte)(c>>16);bytes[o++]=(byte)(c>>8);bytes[o++]=(byte)c;bytes[o++]=(byte)(c>>24);if(step>0&&(c>>>24)!=0)covered[y/step*columns+x/step]=true;}
                buf.put(bytes);
            }buf.flip();image.flush();id=GL11.glGenTextures();if(id==0)throw new IOException("Texture allocation returned zero");live++;GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_S,GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_WRAP_T,GL12.GL_CLAMP_TO_EDGE);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT,1);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH,0);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS,0);GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS,0);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,width,height,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,buf);
        }catch(IOException|RuntimeException|LinkageError ex){close();throw new IllegalStateException("Texture init failed: "+path,ex);}
    }
    void bind(double alpha,int rgb){
        if(id==0)throw new IllegalStateException("Texture disposed");
        GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
        GL11.glColor4d(((rgb>>16)&255)/255.0,((rgb>>8)&255)/255.0,(rgb&255)/255.0,Math.max(0,Math.min(1,alpha)));
    }
    void draw(double x,double y,double w,double h,double alpha){draw(x,y,w,h,0,0,1,1,alpha,0xFFFFFF);}
    void draw(double x,double y,double w,double h,double u0,double v0,double u1,double v1,double alpha,int rgb){
        bind(alpha,rgb);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2d(u0,v0);GL11.glVertex2d(x,y);GL11.glTexCoord2d(u1,v0);GL11.glVertex2d(x+w,y);
        GL11.glTexCoord2d(u1,v1);GL11.glVertex2d(x+w,y+h);GL11.glTexCoord2d(u0,v1);GL11.glVertex2d(x,y+h);GL11.glEnd();
    }
    @Override public void close(){if(id!=0){GL11.glDeleteTextures(id);id=0;live--;}}
}
