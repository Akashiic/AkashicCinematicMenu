package br.com.redeakashic.cinematic.render;
import br.com.redeakashic.cinematic.core.*;
import org.lwjgl.opengl.GL11;
/** Piscada, brilho dos olhos e dos oculos, gotas de suor e a luz do lampiao: recortes de um atlas pequeno, presos ao movimento da cena. */
final class HeroEffects implements AutoCloseable {
    private static final int W=1152,H=384,CELL_W=288,CELL_H=160,EYES_X=1383,EYES_Y=291,STEP=16,STAGES=7;
    private static final double[] SHUT={.23,.36,.5,.63,.76,.89,1};
    /** Centro das gotas, dos olhos e dos pontos de brilho, em px da arte (1672). */
    private static final double[][] DROPS={{1357,405},{1326,213},{1347,235}},EYES={{1219.75,335.5},{1326.5,294.5}},LENSES={{1173,134,26},{1276,107,31}},SPARKS={{1377,188,3.1},{1340,667,1.2},{1450,705,2.2}};
    private final NativeTexture atlas=new NativeTexture("depth/effects.png");
    private final SceneMotion.Mesh lids,drops,eyes,lenses,sparks;private final double[] lx,ly;
    HeroEffects(){
        if(atlas.width!=W||atlas.height!=H){atlas.close();throw new IllegalStateException("Effects atlas dimensions");}
        int columns=CELL_W/STEP,rows=CELL_H/STEP;lx=new double[(columns+1)*(rows+1)];ly=new double[lx.length];
        for(int r=0;r<=rows;r++)for(int c=0;c<=columns;c++){lx[r*(columns+1)+c]=EYES_X+c*STEP;ly[r*(columns+1)+c]=EYES_Y+r*STEP;}
        lids=SceneMotion.mesh(SceneLayers.HERO,lx,ly);drops=points(DROPS);eyes=points(EYES);lenses=points(LENSES);sparks=points(SPARKS);
    }
    private static SceneMotion.Mesh points(double[][] p){
        double[] x=new double[p.length],y=new double[p.length];for(int i=0;i<p.length;i++){x[i]=p[i][0]*SceneMotion.ART;y[i]=p[i][1]*SceneMotion.ART;}
        return SceneMotion.mesh(SceneLayers.HERO,x,y);
    }
    void lantern(DepthCamera camera,double age,double alpha){
        double pulse=.20+.05*Math.sin(age*2.1)+.03*Math.sin(age*5.3);
        sprite(camera,SceneLayers.SCHOOL,1190,492,150,150,0,128,0xFFC65A,pulse*alpha);
    }
    void hero(DepthCamera camera,SceneMotion motion,double age,double alpha){
        double shut=motion.blink(),a=(age%SceneMotion.LOOP)/SceneMotion.LOOP*Math.PI*2,k=SceneMotion.ART;
        if(shut>.12){int stage=0;while(stage<STAGES-1&&shut>(SHUT[stage]+SHUT[stage+1])/2)stage++;motion.apply(lids);lids(camera,stage,alpha*Math.min(1,shut/.2));}
        motion.apply(eyes);double open=Math.max(0,Math.min(1,(.43-shut)/.38)),light=.61+.22*Math.cos(2*a)+.17*Math.sin(5*a);
        for(int i=0;i<EYES.length;i++){
            double x=EYES[i][0]*k+eyes.dx[i],y=EYES[i][1]*k+eyes.dy[i];
            sprite(camera,SceneLayers.HERO,x,y,118,98,0,128,0xFFC070,.17*light*open*alpha);
            sprite(camera,SceneLayers.HERO,x+6.5*Math.cos(2*a)*k,y+(-6.5+1.75*Math.sin(3*a))*k,26,26,0,192,0xFFFEF5,light*open*alpha);
        }
        motion.apply(lenses);double shine=.5+.26*Math.sin(2*a)+.24*Math.sin(5*a);
        for(int i=0;i<LENSES.length;i++)sprite(camera,SceneLayers.HERO,(LENSES[i][0]+LENSES[i][2]*Math.sin(2*a))*k+lenses.dx[i],LENSES[i][1]*k+lenses.dy[i],22,112,.55,128,0xFFF3D8,.30*shine*alpha);
        motion.apply(sparks);
        for(int i=0;i<SPARKS.length;i++){double p=Math.max(0,Math.sin(age*.9+SPARKS[i][2]*2.1));p=Math.pow(p,14);if(p>.02)sprite(camera,SceneLayers.HERO,SPARKS[i][0]*k+sparks.dx[i],SPARKS[i][1]*k+sparks.dy[i],30+34*p,30+34*p,.35*p,192,0xFFF6D0,p*alpha);}
        motion.apply(drops);
        for(int i=0;i<DROPS.length;i++){
            boolean cheek=i==0;double f=age*(cheek?.2:.3)+.08+(DROPS[i][0]-1347)*.059;f-=Math.floor(f);
            double slide=(cheek?9.7:3.8)*(smooth(.08,.88,f)-.4),seen=smooth(0,.14,f)*smooth(1,.89,f);
            double x=Math.round(DROPS[i][0]*k)+drops.dx[i]+(cheek?-.22:.32)*slide*k,y=Math.round(DROPS[i][1]*k)+drops.dy[i]+slide*k,s=camera.scale();
            atlas.draw(screenX(camera,SceneLayers.HERO,x-12),screenY(camera,SceneLayers.HERO,y-20),24*s,40*s,(8+i*32)/(double)W,328/(double)H,(32+i*32)/(double)W,368/(double)H,seen*alpha,0xFFFFFF);
        }
    }
    private void lids(DepthCamera camera,int stage,double alpha){
        int columns=CELL_W/STEP,rows=CELL_H/STEP;double u=stage%4*CELL_W-EYES_X,v=stage/4*CELL_H-EYES_Y;
        atlas.bind(alpha,0xFFFFFF);GL11.glBegin(GL11.GL_QUADS);
        for(int r=0;r<rows;r++)for(int c=0;c<columns;c++){int i=r*(columns+1)+c;lid(camera,i,u,v,stage);lid(camera,i+1,u,v,stage);lid(camera,i+columns+2,u,v,stage);lid(camera,i+columns+1,u,v,stage);}
        GL11.glEnd();
    }
    private void lid(DepthCamera camera,int i,double u,double v,int stage){
        // Nunca amostra a celula vizinha do atlas.
        double tx=Math.max(stage%4*CELL_W+1,Math.min((stage%4+1)*CELL_W-1,lx[i]-lids.dx[i]+u)),ty=Math.max(stage/4*CELL_H+1,Math.min((stage/4+1)*CELL_H-1,ly[i]-lids.dy[i]+v));
        GL11.glTexCoord2d(tx/W,ty/H);GL11.glVertex2d(screenX(camera,SceneLayers.HERO,lx[i]),screenY(camera,SceneLayers.HERO,ly[i]));
    }
    /** Brilho (cellX 128) ou estrela (192) centrado num ponto da cena, girado de "turn". */
    private void sprite(DepthCamera camera,SceneLayers layer,double x,double y,double w,double h,double turn,int cellX,int rgb,double alpha){
        if(alpha<=.004)return;
        double cx=screenX(camera,layer,x),cy=screenY(camera,layer,y),s=camera.scale()/2,c=Math.cos(turn),d=Math.sin(turn);
        atlas.bind(alpha,rgb);GL11.glBegin(GL11.GL_QUADS);
        for(int i=0;i<4;i++){double ex=(i==1||i==2?1:-1)*w*s,ey=(i>=2?1:-1)*h*s;GL11.glTexCoord2d((cellX+(i==1||i==2?63.5:.5))/W,(320+(i>=2?63.5:.5))/H);GL11.glVertex2d(cx+ex*c-ey*d,cy+ex*d+ey*c);}
        GL11.glEnd();
    }
    private static double screenX(DepthCamera camera,SceneLayers layer,double x){return camera.screenX(layer,x+DepthCamera.PAD);}
    private static double screenY(DepthCamera camera,SceneLayers layer,double y){return camera.screenY(layer,y+DepthCamera.PAD);}
    private static double smooth(double a,double b,double x){double t=Math.max(0,Math.min(1,(x-a)/(b-a)));return t*t*(3-2*t);}
    @Override public void close(){atlas.close();}
}
