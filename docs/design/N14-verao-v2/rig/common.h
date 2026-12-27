#include <cstdio>
#include <cstdlib>
#include <cmath>
#include <algorithm>
#include <vector>
#include <array>
#include <cstring>
using namespace std;
using U=unsigned char;
const int W=1672,H=941,S=2,N=W*S,M=H*S;
const double pi=M_PI,T=2*pi;
struct V{
 float x,y;
 V operator+(V q)const{return {x+q.x,y+q.y};}
 V operator-(V q)const{return {x-q.x,y-q.y};}
 V operator*(float n)const{return {x*n,y*n};}
};
struct C{
 float r,g,b;
 C operator+(C q)const{return {r+q.r,g+q.g,b+q.b};}
 C operator-(C q)const{return {r-q.r,g-q.g,b-q.b};}
 C operator*(float n)const{return {r*n,g*n,b*n};}
};
template<class A>A mix(A a,A b,float f){return a+(b-a)*f;}
float sq(float x){return x*x;}
float sat(float x){return clamp(x,0.f,1.f);}
float ss(float a,float b,float x){float t=sat((x-a)/(b-a));return t*t*(3-2*t);}
float gauss(float x,float y,float w,float h){return expf(-sq(x/w)-sq(y/h));}
struct RGB{U r,g,b;operator C()const{return {float(r),float(g),float(b)};}};
U channel(float x){return clamp(int(x+.5f),0,255);}
RGB out(C c){return {channel(c.r),channel(c.g),channel(c.b)};}
template<typename A,typename B>A sample(const vector<B>&im,float x,float y){
 x=clamp((x+.5f)*S-.5f,0.f,N-1.01f);y=clamp((y+.5f)*S-.5f,0.f,M-1.01f);
 int i=x,j=y;auto p=&im[j*N+i];
 return mix(mix(A(p[0]),A(p[1]),x-i),mix(A(p[N]),A(p[N+1]),x-i),y-j);
}
vector<RGB> art(N*M),bg;
extern "C"{
 void*cairo_image_surface_create_for_data(void*,int,int,int,int);
 void*cairo_create(void*);void cairo_set_fill_rule(void*,int);void cairo_scale(void*,double,double);void cairo_translate(void*,double,double);
 void cairo_move_to(void*,double,double);void cairo_line_to(void*,double,double);
 void cairo_curve_to(void*,double,double,double,double,double,double);
 void cairo_close_path(void*);void cairo_fill(void*);void cairo_destroy(void*);void cairo_surface_destroy(void*);
}
struct Mask:vector<U>{
 Mask():vector<U>(N*M){}
 void draw(const char* path, float ox=0,float oy=0,float scale=1){
 auto s=cairo_image_surface_create_for_data(data(),2,N,M,N); auto c=cairo_create(s);
 cairo_set_fill_rule(c,1);cairo_scale(c,S,S);cairo_translate(c,ox+.5,oy+.5);cairo_scale(c,scale,scale);
 auto n=[&](){char*e;float v=strtof(path,&e);path=e;return v;};
 while(*path){char k=*path++;if(k==' '||k=='\n')continue;
 if(k=='Z'){cairo_close_path(c);continue;}
 float x=n(),y=n();
 if(k=='M')cairo_move_to(c,x,y);else if(k=='L')cairo_line_to(c,x,y);
 else if(k=='C'){float a=n(),b=n(),u=n(),v=n();cairo_curve_to(c,x,y,a,b,u,v);}else abort();}
 cairo_fill(c);cairo_destroy(c);cairo_surface_destroy(s);
 }
};
Mask hair,skin;
void soften(Mask&m,int n){for(int l=0;l<3;l++)for(int d:{1,N}){Mask tar;for(int i=N*n;i<N*(M-n);i++){int s=0;for(int j=-n;j<=n;j++)s+=m[i+j*d];tar[i]=(s+n)/(2*n+1);} m.swap(tar);}}
void loadArt(){
 FILE*f=fopen("texture","rb"); if(!f||fread(art.data(),3,N*M,f)!=N*M)abort();fclose(f);
}
