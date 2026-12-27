package br.com.redeakashic.cinematic.core;
public final class CeremonialTests {
    private static int checks;private static void require(boolean b,String n){checks++;if(!b)throw new AssertionError(n);}
    public static void main(String[] args){
        int[][] sizes={{854,480},{1024,768},{1366,768},{1920,1001},{1920,1080},{2560,1440},{3440,1440},{640,1000}};
        int right=DepthCamera.SOURCE_W+DepthCamera.PAD,bottom=DepthCamera.SOURCE_H+DepthCamera.PAD;
        for(int[] size:sizes)for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++){
            DepthCamera d=new DepthCamera();d.update(size[0],size[1],x,y);
            for(SceneLayers i:SceneLayers.values()){
                // O quadro inteiro cai dentro da arte: a margem espelhada nunca aparece, em nenhuma camada.
                require(d.screenX(i,DepthCamera.PAD)<=1e-6&&d.screenX(i,right)>=size[0]-1e-6,"horizontal art coverage");
                require(d.screenY(i,DepthCamera.PAD)<=1e-6&&d.screenY(i,bottom)>=size[1]-1e-6,"vertical art coverage");
            }
        }
        DepthCamera center=new DepthCamera(),moved=new DepthCamera();center.update(1920,1080,0,0);moved.update(1920,1080,1,1);
        double before=0;for(SceneLayers i:SceneLayers.values()){
            require(center.screenX(i,500)==center.screenX(SceneLayers.SKY,500),"one neutral crop");
            double travel=moved.screenX(i,500)-center.screenX(i,500);require(i==SceneLayers.HERO?travel==before:travel>before,"actual independent depth");before=travel;
        }
        boolean invalid=false;try{moved.update(854,480,Double.NaN,0);}catch(IllegalArgumentException e){invalid=true;}require(invalid,"NaN rejected");
        for(int i=0;i<1000;i++){double t=i*.037;double glow=HeroButtonState.glow(t,.8,true);require(glow>=0&&glow<=1,"bounded luminous envelope");require(HeroButtonState.shimmer(t,false)==-2,"no reduced-motion sweep");require(HeroButtonState.glow(t,.3,false)==HeroButtonState.glow(0,.3,false),"no reduced-motion idle pulse");}
        require(HeroButtonState.press(.11,true)>.99,"press feedback maximum");require(HeroButtonState.press(.25,true)==0,"press ends");require(HeroButtonState.press(.11,false)==0,"reduced press static");
        require(HeroButtonState.glow(Double.NaN,Double.NaN,true)>=0,"invalid visual inputs finite");
        System.out.println("RESULT ceremonial_checks="+checks+" failures=0");
    }
}
