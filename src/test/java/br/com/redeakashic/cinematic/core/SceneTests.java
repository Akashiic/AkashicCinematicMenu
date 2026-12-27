package br.com.redeakashic.cinematic.core;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import javax.imageio.ImageIO;
/** Camadas da cena de Verao v2: recursos, limites do movimento, repeticao e custo da pose. Argumento: pasta native/ dos recursos. */
public final class SceneTests {
    private static int checks;private static void require(boolean b,String n){checks++;if(!b)throw new AssertionError(n);}
    public static void main(String[] args)throws Exception{
        Path root=Paths.get(args.length>0?args[0]:"src/main/resources/assets/akashiccinematic/native");
        Properties table=new Properties();try(InputStream in=Files.newInputStream(root.resolve("depth/layers.properties"))){table.load(in);}
        require(table.size()==SceneLayers.values().length,"layer table size");
        for(SceneLayers l:SceneLayers.values()){
            String[] v=table.getProperty(l.name().toLowerCase(java.util.Locale.ROOT)).split(",");double[] own={l.x,l.y,l.width,l.height,l.travelX,l.travelY};
            for(int i=0;i<6;i++)require(Double.parseDouble(v[i])==own[i],"box matches the builder: "+l);
            BufferedImage art=ImageIO.read(root.resolve(l.file).toFile()),blur=ImageIO.read(root.resolve(l.blur).toFile());
            require(art.getWidth()==l.width&&art.getHeight()==l.height,"texture size "+l);require(blur.getWidth()*SceneLayers.GLASS==l.width&&blur.getHeight()*SceneLayers.GLASS==l.height,"glass size "+l);
            require(art.getColorModel().hasAlpha()==(l!=SceneLayers.SKY),"only the sky is opaque");
        }
        BufferedImage fx=ImageIO.read(root.resolve("depth/effects.png").toFile());require(fx.getWidth()==1152&&fx.getHeight()==384,"effects atlas");
        SceneMotion motion=new SceneMotion(),again=new SceneMotion();double spent=0;int vertices=0;
        for(SceneLayers l:SceneLayers.values()){
            int n=0;double[] x=new double[4000],y=new double[4000];
            for(int b=0;b<=40;b++)for(int a=0;a<=40;a++){x[n]=l.x-40+l.width*a/40.0;y[n++]=l.y-40+l.height*b/40.0;}
            x=java.util.Arrays.copyOf(x,n);y=java.util.Arrays.copyOf(y,n);SceneMotion.Mesh m=SceneMotion.mesh(l,x,y),k=SceneMotion.mesh(l,x,y);
            double most=0,moved=0;int columns=41;
            for(int f=0;f<200;f++){
                motion.pose(f*.05);long t=System.nanoTime();motion.apply(m);if(f>100)spent+=System.nanoTime()-t;
                for(int i=0;i<n;i++){
                    double d=Math.hypot(m.dx[i],m.dy[i]);require(Double.isFinite(d),"finite pose");most=Math.max(most,d);if(d>.5)moved++;
                    if(m.still[i])require(d==0,"still vertices never move");
                    // Uma celula nunca vira do avesso (dobra visivel).
                    if(i%columns>0)require(m.dx[i]-m.dx[i-1]<x[i]-x[i-1],"no horizontal fold "+l);
                    if(i>=columns)require(m.dy[i]-m.dy[i-columns]<y[i]-y[i-columns],"no vertical fold "+l);
                }
            }
            vertices+=n;require(most<46,"bounded motion "+l+" "+most);require(moved>0,"layer is alive "+l);
            if(l==SceneLayers.HERO||l==SceneLayers.HAIR){
                motion.pose(3.3);motion.apply(m);again.pose(3.3+SceneMotion.LOOP*7);again.apply(k);
                for(int i=0;i<n;i++)require(Math.abs(m.dx[i]-k.dx[i])+Math.abs(m.dy[i]-k.dy[i])<1e-3,"10 s loop");
                motion.pose(9.9999);motion.apply(m);again.pose(10.0001);again.apply(k);
                for(int i=0;i<n;i++)require(Math.abs(m.dx[i]-k.dx[i])+Math.abs(m.dy[i]-k.dy[i])<.1,"seamless loop");
            }
        }
        require(SceneMotion.blink(1.64)==1&&SceneMotion.blink(5.13)==1&&SceneMotion.blink(8.49)==1,"three blinks");require(SceneMotion.blink(3)==0&&SceneMotion.blink(0)==0,"eyes open in between");
        motion.pose(Double.NaN);require(motion.blink()==0,"invalid age is the first pose");motion.pose(-5);require(motion.blink()==0,"negative age is the first pose");
        System.out.println(String.format(java.util.Locale.ROOT,"POSE_MS_PER_FRAME %.3f (%d vertices)",spent/99/1e6,vertices));
        System.out.println("RESULT scene_checks="+checks+" failures=0");
    }
}
