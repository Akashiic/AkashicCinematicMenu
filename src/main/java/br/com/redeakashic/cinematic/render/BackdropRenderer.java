package br.com.redeakashic.cinematic.render;
import br.com.redeakashic.cinematic.core.*;
/** Static splash stays lightweight; the menu acquires the animated depth layers lazily. */
public final class BackdropRenderer implements AutoCloseable {
    static final String ART="backdrop.jpg",BLUR="backdrop-blur.jpg";
    private final NativeTexture art=NativeTexture.of(ART,0);private NativeTexture blurred;
    private final SceneLayer[] layers=new SceneLayer[SceneLayers.values().length];private HeroEffects effects;
    private final DepthCamera camera=new DepthCamera();private final SceneMotion motion=new SceneMotion();private boolean ready,failed,layered;
    private double u0,v0,u1=1,v1=1;private int width,height;
    public static int depthDraws,fallbacks,meshCells;
    private boolean prepare(){
        if(ready)return true;if(failed)return false;
        try{
            meshCells=0;for(SceneLayers layer:SceneLayers.values()){layers[layer.ordinal()]=new SceneLayer(layer);meshCells+=layers[layer.ordinal()].cells();}
            effects=new HeroEffects();motion.pose(0);ready=true;return true;
        }catch(RuntimeException|LinkageError e){releasePlanes();failed=true;fallbacks++;System.err.println("[AkashicCinematic] Depth assets unavailable; static approved scene retained: "+e);return false;}
    }
    public void draw(int w,int h,double a){draw(w,h,a,0,0);}
    public void draw(int w,int h,double a,double px,double py){
        if(w<1||h<1)return;layered=false;width=w;height=h;
        camera.update(w,h,px,py);double s=camera.scale();
        u0=camera.left()/DepthCamera.SOURCE_W;v0=camera.top()/DepthCamera.SOURCE_H;u1=u0+w/s/DepthCamera.SOURCE_W;v1=v0+h/s/DepthCamera.SOURCE_H;art.draw(0,0,w,h,u0,v0,u1,v1,a,0xFFFFFF);
    }
    /** depth=false desenha a arte parada; animate=false deixa so a profundidade com o mouse. */
    public void drawDepth(int w,int h,double a,double px,double py,double age,boolean animate,boolean depth){
        if(!depth||!prepare()){draw(w,h,a);return;}
        width=w;height=h;layered=true;camera.update(w,h,px,py);if(!animate)age=0;motion.pose(age);
        for(SceneLayers layer:SceneLayers.values()){
            layers[layer.ordinal()].draw(camera,animate?motion:null,a);
            if(animate&&layer==SceneLayers.SCHOOL)effects.lantern(camera,age,a);
        }
        effects.hero(camera,motion,age,a);depthDraws++;
    }
    public void glass(double x,double y,double w,double h,double a){
        if(layered){for(SceneLayer layer:layers)layer.glass(camera,x,y,w,h,a);return;}
        if(blurred==null)blurred=NativeTexture.of(BLUR,0);
        blurred.draw(x,y,w,h,u0+(u1-u0)*x/width,v0+(v1-v0)*y/height,u0+(u1-u0)*(x+w)/width,v0+(v1-v0)*(y+h)/height,a,0xFFFFFF);
    }
    private void releasePlanes(){
        for(int i=0;i<layers.length;i++)if(layers[i]!=null){layers[i].close();layers[i]=null;}
        if(effects!=null){effects.close();effects=null;}ready=false;
    }
    @Override public void close(){releasePlanes();art.close();if(blurred!=null){blurred.close();blurred=null;}}
}
