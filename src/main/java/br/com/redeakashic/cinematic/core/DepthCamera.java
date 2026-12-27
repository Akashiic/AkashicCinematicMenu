package br.com.redeakashic.cinematic.core;
/** Image-space depth. All layers share one cover crop; only their bounded offsets differ. */
public final class DepthCamera {
    /** Fonte 2000x1126 com 40 px de margem por lado (tools/build_verao_v2_layers.py). */
    public static final int SOURCE_W=2000,SOURCE_H=1126,PAD=40;
    /** Ancora do corte "cover": a direita (em 4:3 preserva a personagem; a esquerda fica sob o painel) e quase no topo (preserva o hibisco e os oculos em 21:9). */
    public static final double ANCHOR_X=.82,ANCHOR_Y=.08;
    /** Aproximacao fixa de 2%: o quadro nunca alcanca a margem, mesmo com o mouse no canto. */
    public static final double INSET_X=20,INSET_Y=11.26;
    private double left,top,scale=1,mx,my;
    public void update(int width,int height,double x,double y){
        if(width<1||height<1||!Double.isFinite(x)||!Double.isFinite(y))throw new IllegalArgumentException("camera metrics");
        double w=SOURCE_W-2*INSET_X,h=SOURCE_H-2*INSET_Y;scale=Math.max(width/w,height/h);
        left=INSET_X+(w-width/scale)*ANCHOR_X;top=INSET_Y+(h-height/scale)*ANCHOR_Y;
        mx=Math.max(-1,Math.min(1,x));my=Math.max(-1,Math.min(1,y));
    }
    /** Px de tela por px da cena. */
    public double scale(){return scale;}
    /** Canto do corte neutro, em px da cena; o tamanho dele e tela/scale(). */
    public double left(){return left;}
    public double top(){return top;}
    /** Px da textura cheia (com margem) para px de tela, na profundidade da camada. */
    public double screenX(SceneLayers layer,double x){return (x-PAD-left+layer.travelX*mx)*scale;}
    public double screenY(SceneLayers layer,double y){return (y-PAD-top+layer.travelY*my)*scale;}
}
