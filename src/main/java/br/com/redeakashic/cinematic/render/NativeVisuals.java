package br.com.redeakashic.cinematic.render;
import br.com.redeakashic.cinematic.core.LoadState;
import br.com.redeakashic.cinematic.core.PixelLayout;
import org.lwjgl.opengl.GL11;
/** Pixel-native composition. Scenic art is independent of text, panels, ornaments and progress. */
public final class NativeVisuals implements AutoCloseable {
    /** Edicao de Verao: azul de beca, ouro, creme, vermelho de hibisco, rosa de buganvilia e azul do mar (tirados da arte). */
    public static final int INK=0x0A1530,SLATE=0x17305C,IVORY=0xFFF6E4,GOLD=0xF2C45A,MUTED=0xC3D0E4,ICE=0xFFFBF2,
        RED=0xD82B35,PINK=0xEC5AA8,SEA=0x35B7DC,LEAF=0x4E9A4A,DISABLED=0x7F8CA3,DISCORD=0x5865F2,DISCORD_HOT=0x7983F5;
    private static final int[] FLAGS={GOLD,RED,ICE,SEA},PETALS={PINK,0xF58CC4,PINK,GOLD};
    public final NativeLayout layout;private BackdropRenderer backdrop;private final UiTypography type=new UiTypography();
    public double playPressAge=-1;public boolean depthEnabled=true,sceneAnimation=true,heroAnimation=true;
    public static long menuFrames,startupFrames;public static int lastWidth,lastHeight;
    public NativeVisuals(String profile){layout=new NativeLayout(profile);}
    public void prepareMenu(){if(backdrop==null)backdrop=new BackdropRenderer();}
    /** Font atlases that the menu, the fade from loading and the secondary screens use at this window size. */
    static void prepareFonts(int w,int h){
        double s=new NativeLayout("responsive").at(w,h).pixels.unit;UiTypography type=new UiTypography();
        try{
            for(double size:new double[]{66,22,11,23,19,17,34,108,14,27,37})type.prepare(true,size*s);
            for(double size:new double[]{8,9,10,11,12})type.prepare(false,size*s);
        }finally{type.close();}
    }
    public void prepareBoot(){prepareMenu();}
    public static void rect(double x,double y,double w,double h,int rgb,double a){
        if(w<=0||h<=0||a<=0)return;
        Quads.plain();color(rgb,a);
        GL11.glVertex2d(x,y);GL11.glVertex2d(x+w,y);GL11.glVertex2d(x+w,y+h);GL11.glVertex2d(x,y+h);Quads.end();
    }
    public static void outline(double x,double y,double w,double h,int color,double alpha){
        rect(Math.round(x),Math.round(y),Math.ceil(w),1,color,alpha);rect(Math.round(x),Math.round(y+h-1),Math.ceil(w),1,color,alpha);
        rect(Math.round(x),Math.round(y),1,Math.ceil(h),color,alpha);rect(Math.round(x+w-1),Math.round(y),1,Math.ceil(h),color,alpha);
    }
    private static void color(int rgb,double alpha){GL11.glColor4d(((rgb>>16)&255)/255.0,((rgb>>8)&255)/255.0,(rgb&255)/255.0,Math.max(0,Math.min(1,alpha)));}
    private static void disc(double x,double y,double radius,int rgb,double alpha){ellipse(x,y,radius,radius,0,rgb,alpha);}
    /** Elipse preenchida (setores em quads), com o eixo maior rx girado de "angle". */
    private static void ellipse(double x,double y,double rx,double ry,double angle,int rgb,double alpha){
        if(rx<=0||ry<=0||alpha<=0)return;
        int n=Math.max(4,Math.min(16,(int)Math.ceil(Math.max(rx,ry)*.8)+3));double c=Math.cos(angle),d=Math.sin(angle);
        Quads.plain();color(rgb,alpha);
        for(int i=0;i<n;i++){
            GL11.glVertex2d(x,y);
            for(int k=0;k<3;k++){double t=(i*2+k)*Math.PI/n,ex=Math.cos(t)*rx,ey=Math.sin(t)*ry;GL11.glVertex2d(x+ex*c-ey*d,y+ex*d+ey*c);}
        }
        Quads.end();
    }
    /** Flor dourada de cinco petalas (a do grampo e dos olhos da personagem), com halo opcional. */
    public static void blossom(double x,double y,double radius,int rgb,double alpha,double halo){
        if(radius<=0||alpha<=0)return;
        for(int k=3;k>=1&&halo>0;k--)disc(x,y,radius*(1+k*.45),rgb,alpha*halo*(.10/k));
        for(int i=0;i<5;i++){double t=-Math.PI/2+i*2*Math.PI/5;ellipse(x+Math.cos(t)*radius*.58,y+Math.sin(t)*radius*.58,radius*.42,radius*.36,t,rgb,alpha);}
        disc(x,y,radius*.34,rgb,alpha);
        if(radius>=5)disc(x,y,radius*.17,INK,alpha*.75);
    }
    /** Hibisco vermelho com folhas e estame dourado, como o do cabelo da personagem. */
    public static void hibiscus(double x,double y,double radius,double turn,double alpha){
        if(radius<=0||alpha<=0)return;
        for(int i=0;i<3;i++){double t=turn+.5+i*2.1;ellipse(x+Math.cos(t)*radius*.95,y+Math.sin(t)*radius*.95,radius*.50,radius*.20,t,LEAF,alpha);}
        for(int i=0;i<5;i++){double t=turn+i*2*Math.PI/5;ellipse(x+Math.cos(t)*radius*.52,y+Math.sin(t)*radius*.52,radius*.50,radius*.40,t,i%2==0?RED:0xE8434A,alpha);}
        disc(x,y,radius*.26,0x8E1020,alpha);
        double t=turn-.55;
        for(int i=1;i<=4;i++)disc(x+Math.cos(t)*radius*.17*i,y+Math.sin(t)*radius*.17*i,Math.max(.8,radius*(i==4?.12:.07)),GOLD,alpha);
    }
    /** Varal de bandeirinhas: cordao dourado em curva; balanca apenas quando ha movimento permitido. */
    public static void bunting(double x0,double x1,double y,double sag,int flags,double s,double age,boolean animate,double alpha){
        if(x1<=x0||alpha<=0||flags<2)return;
        int segments=Math.max(12,(int)((x1-x0)/(3*Math.max(.5,s))));
        for(int i=0;i<segments;i++){double t=(double)i/segments;rect(x0+(x1-x0)*t,Math.round(y+sag*4*t*(1-t)),Math.max(1,(x1-x0)/segments+.5),1,GOLD,alpha*.75);}
        double half=Math.min(7*s,(x1-x0)/flags*.36),drop=half*2.1;
        for(int i=0;i<flags;i++){
            double t=(i+.5)/flags,cx=x0+(x1-x0)*t,cy=Math.round(y+sag*4*t*(1-t))+1,slope=sag*4*(1-2*t)/(x1-x0)*half;
            double sway=animate?Math.sin(age*1.4+i*.9)*half*.22:0;
            Quads.plain();color(FLAGS[i%FLAGS.length],alpha*.95);
            GL11.glVertex2d(cx-half,cy-slope);GL11.glVertex2d(cx+half,cy+slope);GL11.glVertex2d(cx+sway,cy+drop);GL11.glVertex2d(cx+sway,cy+drop);Quads.end();
        }
    }
    /** Petalas de buganvilia e confete dourado; deterministico (sem estado, sem threads), usa apenas a idade do quadro. */
    public static void petals(double x0,double width,double height,int count,double s,double age,double alpha){
        for(int i=0;i<count;i++){
            double seed=(i*.61803398875)%1,speed=.016+.018*((i*.7548776662)%1),size=s*(2.6+(i%3)*1.1);
            double y=((i*.381966+age*speed)%1)*height,x=x0+((seed+age*speed*.35)%1)*width+Math.sin(age*.8+i*1.3)*10*s;
            // O segundo eixo encolhe e volta: a petala parece girar no ar.
            ellipse(x,y,size,size*(.25+.40*Math.abs(Math.sin(age*1.1+i*1.7))),age*.5+i*2.4,PETALS[i%PETALS.length],alpha*(.62+.12*(i%3)));
        }
    }
    /** Cantoneiras douradas com flor, por cima do contorno de um painel. */
    public static void corners(double x,double y,double w,double h,double s,boolean top,double alpha){
        double arm=26*s,gap=4*s,r=3.6*s;
        for(int i=top?0:2;i<4;i++){
            double cx=i%2==0?x+gap:x+w-gap,cy=i<2?y+gap:y+h-gap;int dx=i%2==0?1:-1,dy=i<2?1:-1;
            rect(Math.round(dx>0?cx:cx-arm),Math.round(cy),arm,1,GOLD,alpha*.75);rect(Math.round(cx),Math.round(dy>0?cy:cy-arm),1,arm,GOLD,alpha*.75);
            blossom(cx+dx*6*s,cy+dy*6*s,r,GOLD,alpha,0);
        }
    }
    public void transform(int w,int h){layout.resize(w,h);lastWidth=w;lastHeight=h;}
    private void background(double a,double px,double py){prepareMenu();backdrop.draw(layout.width,layout.height,a,px,py);}
    private void text(String value,double x,double y,double size,double limit,boolean serif,double spacing,int colour,double a){type.draw(value,x,y,size,limit,serif,spacing,colour,a);}
    private void center(String value,double x,double y,double size,double limit,boolean serif,double spacing,int colour,double a){type.centered(value,x,y,size,limit,serif,spacing,colour,a);}
    /** Texto sobre a arte clara: sombra cafe deslocada antes do texto. */
    private void quote(String value,double x,double y,double size,double limit,double spacing,double s,double a){
        double d=Math.max(1,Math.round(1.5*s));type.centered(value,x+d,y+d,size,limit,true,spacing,INK,.75*a);type.centered(value,x,y,size,limit,true,spacing,IVORY,.96*a);
    }
    public void menu(double age,double px,double py,double visibility,double[] highlights,boolean motion,boolean particles){
        boolean batch=Quads.start();
        try{drawMenu(age,px,py,visibility,highlights,motion,particles);}finally{if(batch)Quads.finish();}
    }
    private void drawMenu(double age,double px,double py,double visibility,double[] highlights,boolean motion,boolean particles){
        menuFrames++;double w=layout.width,h=layout.height,s=layout.pixels.unit,p=layout.sidebar,c=p/2;
        prepareMenu();backdrop.drawDepth(layout.width,layout.height,1,motion?px:0,motion?py:0,age,sceneAnimation,motion&&depthEnabled);
        if(motion&&particles)petals(p,w-p,h,34,s,age,1);
        backdrop.glass(0,0,p,h,.92);rect(0,0,p,h,INK,.72);rect(p-1,0,1,h,GOLD,.45);
        double fx=Math.round(p*.05),fy=Math.round(h*.045),fw=Math.round(p*.90),fh=Math.round(h*.93);
        outline(fx,fy,fw,fh,GOLD,.22);corners(fx,fy,fw,fh,s*.7,false,.9);
        bunting(fx,fx+fw,fy,20*s,11,s,age,motion,1);
        hibiscus(fx+2*s,fy+2*s,13*s,.35,1);hibiscus(fx+fw-2*s,fy+2*s,13*s,2.4,1);
        center("NEON GENESIS",c,h*.119,22*s,p*.80,true,2.6*s,GOLD,1);
        center("ZERO",c,h*.158,66*s,p*.86,true,7*s,IVORY,1);
        double rule=layout.pixels.headerRuleY();rect(p*.23,rule,p*.23,1,GOLD,.45);rect(p*.54,rule,p*.23,1,GOLD,.45);
        blossom(c,rule,6*s,GOLD,1,motion?.85+.15*Math.sin(age*1.1):.9);
        if(h>=600){center("O verão chegou, o ano termina,",c,h*.300,11*s,p*.83,true,.8*s,IVORY,.92);center("e tudo recomeça do zero.",c,h*.326,11*s,p*.83,true,.8*s,IVORY,.92);}
        String[] actions={"JOGAR","SINGLE","MULTI","OPÇÕES","SAIR"};
        for(int i=0;i<PixelLayout.MAIN;i++){
            double x=layout.pixels.targetX(i),y=layout.pixels.buttonY(i),bw=layout.pixels.targetWidth(i),bh=layout.pixels.buttonHeight(i),hot=Math.max(0,Math.min(1,highlights[i]));
            if(i==0)HeroButton.draw(x,y,bw,bh,age,hot,playPressAge,visibility,motion&&heroAnimation);
            else{rect(x,y,bw,bh,SLATE,(.30+hot*.40)*visibility);outline(x,y,bw,bh,GOLD,(.20+hot*.50)*visibility);if(hot>.005){rect(x,y,2,bh,RED,hot*visibility);rect(x+2,y,1,bh,GOLD,hot*.6*visibility);blossom(x+bw-15*s,y+bh/2,5*s,GOLD,hot*visibility,0);}}
            text("0"+(i+1),x+12*s,y+(bh-10*s)/2,9*s,24*s,false,1*s,i==0?0xFFF5E8:GOLD,visibility*.88);
            double label=i==0?23*s:19*s;
            text(actions[i],x+36*s,y+(bh-label)/2-1,label,bw-(i==0?67:48)*s,true,1*s,i==0?0xFFFFFF:IVORY,visibility);
        }
        discord(layout.pixels.buttonX(),layout.pixels.discordY(),layout.pixels.buttonWidth(),layout.pixels.discordHeight(),s,Math.max(0,Math.min(1,highlights[PixelLayout.DISCORD])),visibility);
        text("REDE AKASHIC",p*.10,h*.877,10*s,p*.80,false,2*s,GOLD,1);
        String series="FORBIDDEN SERIES",version="VERSÃO DESCONHECIDA",footer=series+"  /  "+version;
        // Uma linha quando cabe inteira; em janelas menores a versao desce para a linha de baixo, sem reticencias.
        if(type.width(footer,false,8*s,1*s)<=p*.80)text(footer,p*.10,h*.919,8*s,p*.80,false,1*s,MUTED,1);
        else{text(series,p*.10,h*.904,8*s,p*.80,false,1*s,MUTED,1);text(version,p*.10,h*.9255,8*s,p*.80,false,1*s,MUTED,1);}
        blossom(p*.10+5*s,h*.947+5*s,5*s,PINK,1,0);
        text("EDIÇÃO DE VERÃO 2027",p*.10+16*s,h*.947,8*s,p*.74,false,1*s,MUTED,.85);
        // A frase fica no patio, entre o painel e a personagem: a direita a camiseta da arte ja traz texto.
        shadeCorner(p,h*.76,w*.30,h*.24,INK,.95);
        quote("Capelos ao alto!",w*.355,h*.897,23*s,w*.150,.3*s,s,1);
    }
    private static int mixRgb(int a,int b,double t){t=Math.max(0,Math.min(1,t));
        return ((int)((a>>16&255)*(1-t)+(b>>16&255)*t)<<16)|((int)((a>>8&255)*(1-t)+(b>>8&255)*t)<<8)|(int)((a&255)*(1-t)+(b&255)*t);}
    /** Botao compacto do Discord (azul da marca), com balao de conversa generico e seta de link externo. */
    private void discord(double x,double y,double bw,double bh,double s,double hot,double vis){
        int fill=mixRgb(DISCORD,DISCORD_HOT,hot);
        rect(x,y,bw,bh,fill,(.88+.12*hot)*vis);
        rect(x+1,y+1,bw-2,1,0xFFFFFF,(.16+.24*hot)*vis);
        outline(x,y,bw,bh,0xFFFFFF,(.12+.45*hot)*vis);
        if(hot>.005)rect(x,y,2,bh,0xFFFFFF,hot*vis);
        double ih=Math.max(5,Math.round(bh*.40)),iw=Math.round(ih*1.3),ix=Math.round(x+12*s),iy=Math.round(y+(bh-ih)/2-ih*.08);
        rect(ix,iy,iw,ih,0xFFFFFF,.96*vis);rect(ix+iw*.16,iy+ih,Math.max(1,iw*.22),Math.max(1,ih*.24),0xFFFFFF,.96*vis);
        double eye=Math.max(1,Math.round(ih*.22));rect(ix+iw*.27,iy+ih*.36,eye,eye,fill,vis);rect(ix+iw*.73-eye,iy+ih*.36,eye,eye,fill,vis);
        double label=11*s,tx=ix+iw+10*s;
        text("DISCORD",tx,y+(bh-label)/2-1,label,bw*.45,false,2.5*s,0xFFFFFF,vis);
        double small=9*s,arrow=Math.max(4,Math.round(bh*.26)),ax=Math.round(x+bw-12*s-arrow),ay=Math.round(y+(bh-arrow)/2);
        String hint="ENTRAR";double hw=type.width(hint,false,small,1.5*s);
        text(hint,ax-8*s-hw,y+(bh-small)/2-1,small,bw*.30,false,1.5*s,0xFFFFFF,(.78+.22*hot)*vis);
        Quads.lines();GL11.glColor4d(1,1,1,(.85+.15*hot)*vis);
        GL11.glVertex2d(ax,ay+arrow);GL11.glVertex2d(ax+arrow,ay);GL11.glVertex2d(ax+arrow*.35,ay);GL11.glVertex2d(ax+arrow,ay);
        GL11.glVertex2d(ax+arrow,ay);GL11.glVertex2d(ax+arrow,ay+arrow*.65);GL11.glEnd();
    }
    public void startup(LoadState state,double elapsed,double alpha,boolean animate){
        boolean batch=Quads.start();
        try{drawStartup(state,elapsed,alpha,animate);}finally{if(batch)Quads.finish();}
    }
    private void drawStartup(LoadState state,double elapsed,double alpha,boolean animate){
        startupFrames++;double w=layout.width,h=layout.height,s=layout.pixels.unit,a=Math.max(0,Math.min(1,alpha));
        background(a,0,0);shade(0,0,w*.44,h,INK,.84*a,.68*a);shade(w*.44,0,w*.24,h,INK,.68*a,0);shadeV(0,h*.78,w,h*.22,INK,0,.62*a);
        outline(Math.round(w*.025),Math.round(h*.03),Math.round(w*.95),Math.round(h*.94),GOLD,.22*a);
        corners(w*.025,h*.03,w*.95,h*.94,s,true,.9*a);
        bunting(w*.30,w*.60,h*.03,30*s,13,s,elapsed,animate,a);hibiscus(w*.30,h*.03+2*s,13*s,.35,a);hibiscus(w*.60,h*.03+2*s,13*s,2.4,a);
        blossom(w*.063,h*.076+2*s,9*s,GOLD,a,.6);
        text("REDE AKASHIC",w*.084,h*.058,12*s,w*.35,false,3*s,IVORY,a);
        text("FORBIDDEN SERIES / VERSÃO DESCONHECIDA",w*.084,h*.085,8*s,w*.35,false,1.3*s,MUTED,a);
        double hero=w*.30;blossom(hero,h*.212,13*s,GOLD,a,animate?.8+.2*Math.sin(elapsed*1.1):.9);
        center("NEON GENESIS",hero,h*.262,34*s,w*.48,true,5*s,GOLD,a);
        center("ZERO",hero,h*.316,108*s,w*.53,true,14*s,IVORY,a);
        rect(hero-w*.10,h*.492,w*.085,1,GOLD,.6*a);rect(hero+w*.015,h*.492,w*.085,1,GOLD,.6*a);hibiscus(hero,h*.492,9*s,.35,a);
        if(h>=600)center("O sol já nasceu: um novo capítulo vai começar.",hero,h*.522,14*s,w*.48,true,.45*s,IVORY,.92*a);
        double x=Math.round(w*.055),y=Math.round(h*.612),cw=Math.round(w*.48),ch=Math.round(170*s);
        backdrop.glass(x,y,cw,ch,.68*a);rect(x,y,cw,ch,INK,.76*a);outline(x,y,cw,ch,GOLD,.40*a);rect(x,y,cw,2,RED,.70*a);
        text("PREPARANDO O NOVO CAPÍTULO",x+20*s,y+17*s,9*s,cw*.78,false,1.55*s,GOLD,a);
        String fraction=state.total>0?state.step+" / "+state.total:"";
        text(fraction,x+cw-88*s,y+17*s,8*s,70*s,false,.25*s,MUTED,a);
        text(state.title,x+20*s,y+51*s,27*s,cw-140*s,true,.1*s,IVORY,a);
        text(state.detail,x+20*s,y+85*s,11*s,cw-80*s,false,0,MUTED,a);
        center(state.percent(),x+cw-60*s,y+47*s,37*s,94*s,true,0,IVORY,a);
        center(state.total>0?"DA ETAPA":"SEM TOTAL",x+cw-60*s,y+94*s,8*s,100*s,false,.7*s,GOLD,.9*a);
        double bx=x+20*s,by=Math.round(y+127*s),bw=cw-40*s;
        rect(bx,by,bw,2,GOLD,.22*a);
        if(state.total>0){double fill=bw*state.fraction();rect(bx,by,fill,2,GOLD,a);if(fill>=3)rect(bx+fill-3,by-1,3,4,RED,a);}
        else{double p=animate?.5+.5*Math.sin(elapsed*1.25):.5;rect(bx+p*bw*.82,by,bw*.18,2,GOLD,.8*a);}
        text(state.branch,bx,y+145*s,9*s,bw,false,0,MUTED,.88*a);
        text("Progresso da etapa ativa / Forge",x,y+ch+12*s,9*s,cw*.8,false,.3*s,MUTED,.85*a);
        text(String.format(java.util.Locale.ROOT,"%02d:%02d",(int)elapsed/60,(int)elapsed%60),x+cw-62*s,y+ch+12*s,9*s,62*s,false,0,MUTED,a);
        text("BOAS FÉRIAS",w*.05,h*.918,9*s,w*.3,false,2*s,GOLD,a);
        text("EDIÇÃO DE VERÃO  ·  REDE AKASHIC",w*.05,h*.944,8*s,w*.35,false,1.2*s,MUTED,.85*a);
    }
    /** Fundo das telas de transicao (TransitionTheme); fica aqui para ser renderizavel fora do jogo. */
    public static void transition(BackdropRenderer backdrop,UiTypography text,int w,int h){
        boolean batch=Quads.start();
        try{drawTransition(backdrop,text,w,h);}finally{if(batch)Quads.finish();}
    }
    private static void drawTransition(BackdropRenderer backdrop,UiTypography text,int w,int h){
        backdrop.draw(w,h,1);rect(0,0,w,h,INK,.66);
        double scale=Math.max(.65,Math.min(2,Math.min(w/1366.0,h/768.0)));
        for(int i=0;i<3;i++)bunting(w*(.08+.28*i),w*(.36+.28*i),h*.045,24*scale,11,scale,0,false,.95);
        for(int i=0;i<4;i++)hibiscus(w*(.08+.28*i),h*.045,12*scale,.35+i*.7,1);
        text.centered("NEON GENESIS ZERO",w*.5,h*.14,32*scale,w*.80,true,2*scale,IVORY,.94);
        rect(w*.37,h*.25,w*.115,1,GOLD,.65);rect(w*.515,h*.25,w*.115,1,GOLD,.65);blossom(w*.5,h*.25,8*scale,GOLD,1,.6);
        rect(w*.10,h*.38,w*.80,h*.26,INK,.58);
        text.centered("A TRAVESSIA DE VERÃO",w*.5,h*.77,13*scale,w*.8,false,3*scale,GOLD,.92);
        text.centered("REDE AKASHIC",w*.5,h*.83,10*scale,w*.8,false,2*scale,MUTED,.85);
    }
    private static void shade(double x,double y,double w,double h,int colour,double left,double right){
        Quads.plain();
        double r=((colour>>16)&255)/255.0,g=((colour>>8)&255)/255.0,b=(colour&255)/255.0;
        GL11.glColor4d(r,g,b,left);GL11.glVertex2d(x,y);GL11.glVertex2d(x,y+h);
        GL11.glColor4d(r,g,b,right);GL11.glVertex2d(x+w,y+h);GL11.glVertex2d(x+w,y);Quads.end();
    }
    /** Sombra que parte do canto inferior esquerdo e some nos outros tres (sem borda visivel). */
    private static void shadeCorner(double x,double y,double w,double h,int colour,double alpha){
        Quads.plain();
        color(colour,alpha);GL11.glVertex2d(x,y+h);color(colour,0);GL11.glVertex2d(x+w,y+h);GL11.glVertex2d(x+w,y);GL11.glVertex2d(x,y);Quads.end();
    }
    private static void shadeV(double x,double y,double w,double h,int colour,double top,double bottom){
        Quads.plain();
        double r=((colour>>16)&255)/255.0,g=((colour>>8)&255)/255.0,b=(colour&255)/255.0;
        GL11.glColor4d(r,g,b,top);GL11.glVertex2d(x,y);GL11.glVertex2d(x+w,y);
        GL11.glColor4d(r,g,b,bottom);GL11.glVertex2d(x+w,y+h);GL11.glVertex2d(x,y+h);Quads.end();
    }
    public void releaseBoot(){/* Text atlas reuse is intentional across the splash-to-menu fade. */}
    @Override public void close(){if(backdrop!=null){backdrop.close();backdrop=null;}type.close();}
}
