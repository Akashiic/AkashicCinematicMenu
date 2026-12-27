package br.com.redeakashic.cinematic.core;
/** Camadas da cena de Verao v2, do fundo para a frente. Caixas em px da textura cheia (2080x1206, margem 40); espelha depth/layers.properties. */
public enum SceneLayers {
    SKY("sky","jpg",0,0,2080,1204,1,.5),
    SCHOOL("school","png",520,88,1560,968,4,2),
    GRADUATES("graduates","png",672,488,592,464,7,3.5),
    GATE("gate","png",0,528,2080,676,10.5,5),
    TREE("tree","png",232,0,1848,1204,15,7),
    HAIR("hair","png",800,640,624,456,19,9),
    HERO("hero","png",896,104,1184,1100,19,9);
    /** Os borroes do painel de vidro usam 1/4 da resolucao. */
    public static final int GLASS=4;
    public final String file,blur;
    public final int x,y,width,height;
    /** Deslocamento maximo, em px da cena, com o mouse no canto. */
    public final double travelX,travelY;
    SceneLayers(String name,String type,int x,int y,int width,int height,double travelX,double travelY){
        file="depth/"+name+"."+type;blur="depth/"+name+"-blur."+type;this.x=x;this.y=y;this.width=width;this.height=height;this.travelX=travelX;this.travelY=travelY;
    }
}
