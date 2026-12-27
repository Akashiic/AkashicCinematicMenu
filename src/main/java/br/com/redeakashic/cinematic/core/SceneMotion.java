package br.com.redeakashic.cinematic.core;
/**
 * Movimento da cena de Verao v2. A garota segue o rig em C++ do dono (rig.h e motion do pacote Akashic-Verao-v2:
 * respiracao, leque, giro do rosto, vento nas mechas, piscada), em ciclo de 10 s; o cenario ganha vento e festa.
 *
 * Cada vertice guarda so pesos; o quadro calcula uma base pequena de ondas e soma. Sem estado entre quadros: a mesma
 * idade da sempre a mesma pose, e janelas inativas nao acumulam simulacao.
 */
public final class SceneMotion {
    /** Px da cena por px da arte original (1672 de largura), sistema em que o rig foi escrito. */
    public static final double ART=2000/1672.0;
    public static final double LOOP=10;
    private static final double TAU=Math.PI*2;
    // Base: constante, respiracao, giro, leque, piscada, sen/cos dos harmonicos do ciclo e ventos do cenario.
    private static final int ONE=0,BREATH=1,TURN=2,FAN=3,BLINK=4,S2=5,S4=6,C4=7,S5=8,C5=9,S6=10,C6=11,S8=12,C8=13,S9=14,WIND=15,WINDS=6,BASIS=WIND+WINDS*2;
    private static final double[] WIND_PERIOD={7.4,4.6,2.9,1.9,2.4,31};
    private static final int NODES=40,SAMPLES=300;
    private final double[] basis=new double[BASIS];
    private double time;

    /** Pesos de uma malha: dx/dy de cada vertice em px da cena. */
    public static final class Mesh {
        private final int count;private final float[] wx,wy;
        // Mechas: q = quanto o vertice balanca, d = distancia da raiz, k = mistura das duas mechas, phase = onda curta. near/far: peso e distancia das mechas que puxam a manga e o cabelo da direita.
        private final float[] q,d,k,phase;private final float[] near,far;
        public final double[] dx,dy;public final boolean[] still;
        private Mesh(int count,boolean braid){this.count=count;wx=new float[count*BASIS];wy=new float[count*BASIS];dx=new double[count];dy=new double[count];still=new boolean[count];
            q=braid?new float[count]:null;d=braid?new float[count]:null;k=braid?new float[count]:null;phase=braid?new float[count]:null;near=new float[count*2];far=new float[count*2];}
    }

    /** x/y em px da cena (sem margem), um par por vertice. */
    public static Mesh mesh(SceneLayers layer,double[] x,double[] y){
        Mesh m=new Mesh(x.length,layer==SceneLayers.HAIR);
        for(int i=0;i<x.length;i++){
            switch(layer){
                case HERO:hero(m,i,x[i]/ART,y[i]/ART);break;
                case HAIR:hair(m,i,x[i]/ART,y[i]/ART);break;
                case SKY:sky(m,i,x[i],y[i]);break;
                case SCHOOL:school(m,i,x[i],y[i]);break;
                case GRADUATES:graduates(m,i,x[i],y[i]);break;
                case GATE:gate(m,i,x[i],y[i]);break;
                default:tree(m,i,x[i],y[i]);
            }
            boolean still=m.q==null||m.q[i]<1e-4f;still&=Math.abs(m.near[i*2])+Math.abs(m.far[i*2])<1e-4f;
            for(int b=0;b<BASIS&&still;b++)still=Math.abs(m.wx[i*BASIS+b])<.02f&&Math.abs(m.wy[i*BASIS+b])<.02f;
            m.still[i]=still;
        }
        return m;
    }

    /** Prepara a pose de um instante; depois apply() move cada malha. */
    public void pose(double age){
        time=Double.isFinite(age)?Math.max(0,age):0;
        double t=time%LOOP,a=t*TAU/LOOP;
        basis[ONE]=1;
        basis[BREATH]=.86*Math.sin(3*a-.32+.27*Math.sin(a))+.14*Math.sin(6*a+.15);
        basis[TURN]=.006*Math.sin(2*a+.2)+.0035*Math.sin(3*a);
        basis[FAN]=Math.sin(5*a+.42*Math.sin(2*a))+.4*Math.sin(3*a);
        basis[BLINK]=blink(t);
        basis[S2]=Math.sin(2*a);basis[S4]=Math.sin(4*a);basis[C4]=Math.cos(4*a);basis[S5]=Math.sin(5*a);basis[C5]=Math.cos(5*a);
        basis[S6]=Math.sin(6*a);basis[C6]=Math.cos(6*a);basis[S8]=Math.sin(8*a);basis[C8]=Math.cos(8*a);basis[S9]=Math.sin(9*a);
        for(int i=0;i<WINDS;i++){double p=time*TAU/WIND_PERIOD[i];basis[WIND+i*2]=Math.sin(p);basis[WIND+i*2+1]=Math.cos(p);}
    }
    public void apply(Mesh m){
        double t=time%LOOP;
        for(int i=0;i<m.count;i++){
            if(m.still[i])continue;
            double x=0,y=0;int o=i*BASIS;
            for(int b=0;b<BASIS;b++){x+=m.wx[o+b]*basis[b];y+=m.wy[o+b]*basis[b];}
            if(m.near[i*2]!=0)y+=m.near[i*2]*strand(0,t,m.near[i*2+1]);
            if(m.far[i*2]!=0)y+=m.far[i*2]*strand(2,t,m.far[i*2+1]);
            if(m.q!=null&&m.q[i]!=0){
                double d=m.d[i],wave=mix(strand(0,t,d),strand(1,t,d),m.k[i]),ripple=Math.sin(TAU*5*t/LOOP+m.phase[i]);
                x+=m.q[i]*(-.74*wave-3*d+2.9*ripple*d)*ART;y+=m.q[i]*(-wave+2.8*ripple*d)*ART;
            }
            m.dx[i]=x;m.dy[i]=y;
        }
    }
    /** Quanto os olhos estao fechados (0 a 1) no instante da ultima pose. */
    public double blink(){return basis[BLINK];}
    public static double blink(double second){
        double t=second%LOOP,b=0;double[][] beats={{1.64,.107,.049,.175},{5.13,.113,.085,.206},{8.49,.096,.042,.157}};
        for(double[] h:beats){double d=t-h[0];b=Math.max(b,ss(-h[1],0,d)*ss(h[2]+h[3],h[2],d));}
        return b;
    }

    // ---- garota ----
    private static void hero(Mesh m,int i,double x,double y){
        double neck=ss(600,390,y)*ss(972,1104,x)*ss(1640,1480,x),chest=ss(360,610,y)*ss(960,630,y)*ss(914,1100,x)*ss(1660,1510,x);
        double fan=ss(382,437,y)*ss(737,557,y)*ss(976,1089,x)*ss(1322,1185,x),field=ss(931,1139,x)*ss(1740,1536,x)*ss(-26,39,y),edge=ss(1673,1630,x);
        double flutter=ss(606,748,x)*ss(1080,721,x)*ss(692,780,y)*ss(967,872,y);
        double side=gauss(x-1618,y-477,145,176),bang=gauss(x-1183,y-230,79,54),curl=gauss(x-1415,y-495,42,70),ribbon=gauss(x-1620,y-317,94,113),wisp=gauss(x-1071,y-379,59,98),smile=gauss(x-1268,y-398,85,30);
        double e=edge*ART;
        ax(m,i,S2,1.65*field*e);ax(m,i,BREATH,(.64*field+(x-1270)*.009*chest)*e);ax(m,i,TURN,-(y-444)*neck*e);ax(m,i,FAN,-(y-622)*.013*fan*e);
        wave(m.wx,i,S5,flutter*2.6*e,.01*x);wave(m.wx,i,S4,side*3*e,y*.012);ax(m,i,ONE,-1.3*side*e);wave(m.wx,i,S4,2.7*bang*e,x*.014);wave(m.wx,i,S5,3.1*curl*e,y*.018);
        ay(m,i,BREATH,(-3.3*field-2.3*chest)*ART);ay(m,i,TURN,(x-1300)*neck*ART);ay(m,i,FAN,(x-1115)*.013*fan*ART);ay(m,i,BLINK,-1.3*smile*ART);
        wave(m.wy,i,S8,flutter*1.45*ART,x*.02);wave(m.wy,i,S5,1.5*bang*ART,x*.018);wave(m.wy,i,S6,4.8*ribbon*ART,x*.019);ay(m,i,S9,2.3*ribbon*ART);wave(m.wy,i,S5,3.6*wisp*ART,x*.024);
        m.near[i*2]=(float)(flutter*.34*ART);m.near[i*2+1]=(float)((1100-x)/460);m.far[i*2]=(float)(side*.59*ART);m.far[i*2+1]=(float)((x-1390)/274);
        if(Math.abs(m.near[i*2])<1e-3)m.near[i*2]=0;if(Math.abs(m.far[i*2])<1e-3)m.far[i*2]=0;
    }
    private static void hair(Mesh m,int i,double x,double y){
        double q=ss(1080,948,x)*ss(520,600,y);q*=1-.92*ss(675,747,x)*ss(689,793,y+(x-800)*.34);
        m.q[i]=(float)q;m.d[i]=(float)((1090-x+(y-580)*.46)/552);m.k[i]=(float)ss(603,780,y);m.phase[i]=(float)(.016*x-.013*y);
    }
    // ---- cenario (px da cena) ----
    private static void sky(Mesh m,int i,double x,double y){
        // So as nuvens derivam; o sol, a serra e o mar ficam onde estao.
        double clouds=ss(250,380,x)*ss(470,330,y);wind(m.wx,i,5,9*clouds,0);
    }
    private static void school(Mesh m,int i,double x,double y){
        palm(m,i,x,y,592,440,150,0);palm(m,i,x,y,752,292,130,1.7);
        double left=ss(1010,1030,x)*ss(1076,1050,x),right=ss(1276,1300,x)*ss(1352,1338,x),hang=(left+right)*ss(425,560,y)*ss(600,565,y);
        wind(m.wx,i,2,3.4*hang,-y*.03+x*.004);wind(m.wy,i,1,1.2*hang,x*.05);
        double swag=ss(1040,1080,x)*ss(1310,1270,x)*ss(388,415,y)*ss(490,455,y);wind(m.wy,i,1,1.5*swag,x*.02);
        rustle(m,i,x,y,690,490,120,75,1.7);
    }
    private static void palm(Mesh m,int i,double x,double y,double cx,double base,double reach,double phase){
        double up=base-y,w=ss(reach*1.15,reach*.75,Math.abs(x-cx))*ss(-10,60,up)*ss(reach*1.75,reach*1.35,up),tip=Math.min(1,Math.hypot(x-cx,y-(base-reach*.62))/reach);
        wind(m.wx,i,1,.028*Math.max(0,up)*w,phase);wind(m.wy,i,1,-.022*(x-cx)*w,phase);
        wind(m.wy,i,2,2.6*tip*w,phase+x*.035);wind(m.wx,i,3,1.0*tip*w,phase+y*.05);
    }
    private static void rustle(Mesh m,int i,double x,double y,double cx,double cy,double rx,double ry,double force){
        double g=gauss(x-cx,y-cy,rx*.8,ry*.8);wind(m.wx,i,2,force*g,x*.021+y*.013);wind(m.wy,i,3,force*.55*g,x*.03);
    }
    /** Os capelos sobem, descem e inclinam cada um no seu tempo; a turma pula de leve com os pes no chao. */
    private static final double[][] CAPS={{761,526,38,27},{822,490,37,26},{929,475,40,28},{864,537,42,27},{969,516,27,19},{1081,512,36,24}};
    private static final double[][] FRIENDS={{705,905,60,0},{793,835,48,1.9},{876,835,50,3.6},{972,835,62,.9},{1078,885,72,2.6},{1168,835,52,4.4}};
    private static void graduates(Mesh m,int i,double x,double y){
        double airborne=0;
        for(int c=0;c<CAPS.length;c++){
            double[] h=CAPS[c];double w=ss(h[2]+21,h[2]+2,Math.abs(x-h[0]))*ss(h[3]+21,h[3]+2,Math.abs(y-h[1]));if(w<=0)continue;
            double phase=c*2.4;airborne=Math.max(airborne,w);
            wind(m.wy,i,2,6.5*w,phase);wind(m.wx,i,1,2.5*w,phase);
            wind(m.wx,i,2,-.06*(y-h[1])*w,phase+1.1);wind(m.wy,i,2,.06*(x-h[0])*w,phase+1.1);
        }
        double sum=0;for(double[] f:FRIENDS)sum+=gauss(x-f[0],0,f[2],1);
        for(double[] f:FRIENDS){
            double w=gauss(x-f[0],0,f[2],1)/Math.max(sum,.05)*(1-airborne),up=Math.max(0,f[1]-y)/330;
            wind(m.wy,i,3,3.2*Math.min(1.1,up)*w,f[3]);wind(m.wx,i,1,3.4*up*up*w,f[3]);
        }
    }
    private static void gate(Mesh m,int i,double x,double y){
        rustle(m,i,x,y,440,760,85,190,2.2);rustle(m,i,x,y,1610,770,95,180,2.4);rustle(m,i,x,y,1830,660,130,75,2.4);rustle(m,i,x,y,1650,875,75,60,1.8);rustle(m,i,x,y,1880,930,70,55,1.8);
    }
    private static void tree(Mesh m,int i,double x,double y){
        // O galho cede da ponta para o tronco; as folhas tremem por cima disso.
        double branch=ss(1560,640,x)*ss(420,260,y),leaves=ss(1700,1380,x)*ss(420,260,y);
        wind(m.wy,i,0,5.5*branch,x*.0022);wind(m.wx,i,1,3*branch,x*.003);
        wind(m.wx,i,2,1.9*leaves,x*.028+y*.02);wind(m.wy,i,3,1.5*leaves,x*.041);
    }

    // ---- apoio ----
    private static void ax(Mesh m,int i,int b,double v){m.wx[i*BASIS+b]+=(float)v;}
    private static void ay(Mesh m,int i,int b,double v){m.wy[i*BASIS+b]+=(float)v;}
    /** amplitude * sen(harmonico + fase), aberto em seno e cosseno (o cosseno e o vizinho na base). */
    private static void wave(float[] w,int i,int sine,double amplitude,double phase){w[i*BASIS+sine]+=(float)(amplitude*Math.cos(phase));w[i*BASIS+sine+1]+=(float)(amplitude*Math.sin(phase));}
    private static void wind(float[] w,int i,int which,double amplitude,double phase){if(amplitude!=0)wave(w,i,WIND+which*2,amplitude,phase);}
    static double mix(double a,double b,double f){return a+(b-a)*f;}
    static double ss(double a,double b,double x){double t=Math.max(0,Math.min(1,(x-a)/(b-a)));return t*t*(3-2*t);}
    static double gauss(double x,double y,double w,double h){return Math.exp(-(x/w)*(x/w)-(y/h)*(y/h));}
    private static double strand(int s,double t,double d){
        float[][] table=strands();double at=t/LOOP*SAMPLES,n=Math.max(0,Math.min(NODES-1.001,d*(NODES-1)));int a=(int)at%SAMPLES,b=(a+1)%SAMPLES,k=(int)n;double f=at-Math.floor(at),g=n-k;
        return mix(mix(table[s*SAMPLES+a][k],table[s*SAMPLES+a][k+1],g),mix(table[s*SAMPLES+b][k],table[s*SAMPLES+b][k+1],g),f);
    }
    /** flat[mecha*SAMPLES+amostra][no], resolvido uma vez por JVM. */
    private static float[][] flat;
    /** Corda com arrasto num vento periodico (Spring do rig): 5 s de aquecimento e um ciclo inteiro tabelado. */
    private static float[][] strands(){
        if(flat!=null)return flat;
        float[][] out=new float[3*SAMPLES][];final double dt=1/180.0;final int steps=(int)(LOOP*180),every=steps/SAMPLES;
        double[] ds=new double[4],dc=new double[4];int[] n={3,5,7,11};
        for(int s=0;s<3;s++){
            double[] z=new double[NODES],v=new double[NODES];
            // fases por no; por passo so mudam quatro senos/cossenos
            double[][] ps=new double[4][NODES],pc=new double[4][NODES];double[] amp={10+1.9*s,5,4,2.3};
            for(int i=0;i<NODES;i++){double d=i/39.0;double[] p={-3*.92*d+s*.45,-5*.92*d+1.1+s,-7*.92*d+1.5*d,-11*.92*d+s*1.3};for(int h=0;h<4;h++){ps[h][i]=Math.sin(p[h])*amp[h];pc[h][i]=Math.cos(p[h])*amp[h];}}
            for(int step=-900;step<steps;step++){
                if(step>=0&&step%every==0){float[] row=new float[NODES];for(int i=0;i<NODES;i++)row[i]=(float)z[i];out[s*SAMPLES+step/every]=row;}
                double a=TAU*(step*dt)/LOOP;for(int h=0;h<4;h++){ds[h]=Math.sin(n[h]*a);dc[h]=Math.cos(n[h]*a);}
                for(int i=1;i<NODES;i++){
                    double d=i/39.0,wind=0;for(int h=0;h<4;h++)wind+=ds[h]*pc[h][i]+dc[h]*ps[h][i];
                    v[i]+=dt*(2400*(z[Math.min(i+1,NODES-1)]+z[i-1]-2*z[i])+31*(wind*d-z[i])-7*v[i]);
                }
                for(int i=1;i<NODES;i++)z[i]+=dt*v[i];
            }
        }
        flat=out;return out;
    }
}
