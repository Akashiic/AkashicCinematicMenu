package br.com.redeakashic.cinematic.render;
import br.com.redeakashic.cinematic.core.*;
import org.lwjgl.opengl.GL11;
/** Uma camada da cena: textura recortada, malha deformavel e a versao borrada do painel de vidro. */
final class SceneLayer implements AutoCloseable {
    private final SceneLayers layer;private final NativeTexture art,blur;private final SceneMotion.Mesh mesh;
    private final double[] x,y;private final int[] cells;private int cellCount;
    /** Lado da celula em px da cena: menor onde o movimento e mais fino. */
    private static int step(SceneLayers layer){
        switch(layer){case SKY:return 80;case GRADUATES:case HAIR:return 14;case HERO:return 20;default:return 26;}
    }
    SceneLayer(SceneLayers layer){
        this.layer=layer;int step=step(layer);NativeTexture sharp=new NativeTexture(layer.file,step),soft=null;
        try{
            soft=new NativeTexture(layer.blur);
            if(sharp.width!=layer.width||sharp.height!=layer.height||soft.width*SceneLayers.GLASS!=sharp.width||soft.height*SceneLayers.GLASS!=sharp.height)throw new IllegalStateException("Layer dimensions: "+layer);
        }catch(RuntimeException|LinkageError e){sharp.close();if(soft!=null)soft.close();throw e;}
        art=sharp;blur=soft;
        int columns=art.columns,rows=art.rows,stride=columns+1;x=new double[stride*(rows+1)];y=new double[x.length];double[] sx=new double[x.length],sy=new double[x.length];
        for(int r=0;r<=rows;r++)for(int c=0;c<=columns;c++){int i=r*stride+c;x[i]=Math.min(layer.width,c*step);y[i]=Math.min(layer.height,r*step);sx[i]=layer.x+x[i]-DepthCamera.PAD;sy[i]=layer.y+y[i]-DepthCamera.PAD;}
        mesh=SceneMotion.mesh(layer,sx,sy);
        // Celulas sem nenhum texel por perto nao sao desenhadas; trechos imoveis da mesma linha viram um retangulo so.
        cells=new int[columns*rows*2];
        for(int r=0;r<rows;r++)for(int c=0,run=-1;c<columns;c++){
            int i=r*stride+c;if(!near(c,r)){run=-1;continue;}
            boolean still=mesh.still[i]&&mesh.still[i+1]&&mesh.still[i+stride]&&mesh.still[i+stride+1];
            if(still&&run>=0){cells[run+1]=i+1;continue;}
            cells[cellCount*2]=i;cells[cellCount*2+1]=i+1;run=still?cellCount*2:-1;cellCount++;
        }
    }
    private boolean near(int c,int r){
        for(int b=Math.max(0,r-1);b<=Math.min(art.rows-1,r+1);b++)for(int a=Math.max(0,c-1);a<=Math.min(art.columns-1,c+1);a++)if(art.covered[b*art.columns+a])return true;
        return false;
    }
    int cells(){return cellCount;}
    void draw(DepthCamera camera,SceneMotion motion,double alpha){
        if(motion!=null)motion.apply(mesh);else{java.util.Arrays.fill(mesh.dx,0);java.util.Arrays.fill(mesh.dy,0);}
        double ox=camera.screenX(layer,layer.x),oy=camera.screenY(layer,layer.y),s=camera.scale();int stride=art.columns+1;
        art.bind(alpha,0xFFFFFF);GL11.glBegin(GL11.GL_QUADS);
        for(int n=0;n<cellCount;n++){int a=cells[n*2],b=cells[n*2+1];vertex(a,ox,oy,s);vertex(b,ox,oy,s);vertex(b+stride,ox,oy,s);vertex(a+stride,ox,oy,s);}
        GL11.glEnd();
    }
    /** O vertice fica parado e a coordenada de textura recua: as bordas do quadro nunca abrem. */
    private void vertex(int i,double ox,double oy,double s){GL11.glTexCoord2d((x[i]-mesh.dx[i])/art.width,(y[i]-mesh.dy[i])/art.height);GL11.glVertex2d(ox+x[i]*s,oy+y[i]*s);}
    /** Trecho do borrao que cai no retangulo de tela pedido. */
    void glass(DepthCamera camera,double gx,double gy,double gw,double gh,double alpha){
        double s=camera.scale(),ox=camera.screenX(layer,layer.x),oy=camera.screenY(layer,layer.y),w=layer.width*s,h=layer.height*s;
        double x0=Math.max(gx,ox),y0=Math.max(gy,oy),x1=Math.min(gx+gw,ox+w),y1=Math.min(gy+gh,oy+h);if(x1<=x0||y1<=y0)return;
        blur.draw(x0,y0,x1-x0,y1-y0,(x0-ox)/w,(y0-oy)/h,(x1-ox)/w,(y1-oy)/h,alpha,0xFFFFFF);
    }
    @Override public void close(){art.close();blur.close();}
}
