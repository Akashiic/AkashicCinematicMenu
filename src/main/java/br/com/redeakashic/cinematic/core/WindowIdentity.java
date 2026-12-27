package br.com.redeakashic.cinematic.core;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
/** Name and icon of the game window. The question marks belong to the name. */
public final class WindowIdentity {
    public static final String TITLE="NGZERO 26.?.?";
    private static final int[] SIZES={16,20,24,32,40,48,64,128,256};
    private WindowIdentity(){}
    public static int[] sizes(){return SIZES.clone();}
    /** One RGBA buffer per size; the system picks the sizes it needs (16/32 px, or 20-48 px on scaled screens). */
    public static ByteBuffer[] icons()throws IOException{
        ByteBuffer[] out=new ByteBuffer[SIZES.length];
        for(int i=0;i<out.length;i++)out[i]=icon(SIZES[i]);
        return out;
    }
    private static ByteBuffer icon(int size)throws IOException{
        String path="/assets/akashiccinematic/icon/icon_"+size+".png";
        try(InputStream stream=WindowIdentity.class.getResourceAsStream(path)){
            if(stream==null)throw new IOException("Missing "+path);
            BufferedImage image=ImageIO.read(stream);
            if(image==null||image.getWidth()!=size||image.getHeight()!=size)throw new IOException("Unexpected icon "+path);
            ByteBuffer rgba=ByteBuffer.allocateDirect(size*size*4);
            for(int argb:image.getRGB(0,0,size,size,null,0,size))rgba.putInt(argb<<8|argb>>>24);
            rgba.flip();return rgba;
        }
    }
}
