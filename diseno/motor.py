"""Motor 3D v4 (con la calle de la leccion 2) de Lee conmigo: trazador de luz propio (SDF + iluminacion global) en la GPU.
uso: python motor.py escena[,escena]|todas muestras [escala]
Lienzo: 560 x 1000 unidades; la pantalla de diseno (390 x 844) empieza en (85, 60)."""
import sys, os, base64, io, time
from playwright.sync_api import sync_playwright
from PIL import Image
os.chdir(os.path.dirname(os.path.abspath(__file__))); os.makedirs('img', exist_ok=True)

FS = r'''#version 300 es
precision highp float; precision highp int;
uniform sampler2D prev; uniform vec2 R; uniform int fr; uniform int SC; uniform float S;
uniform vec3 Ld, Lc, Ec, Ew; uniform vec4 cam; uniform float F; uniform vec2 gob; uniform vec3 wallC;
out vec4 o;
uint sd; float rnd(){ sd=sd*747796405u+2891336453u; uint w=((sd>>((sd>>28u)+4u))^sd)*277803737u; return float((w>>22u)^w)/4294967296.; }
float h1(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }
float ns(vec2 p){ vec2 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(h1(i),h1(i+vec2(1,0)),f.x),mix(h1(i+vec2(0,1)),h1(i+1.),f.x),f.y); }
float fbm(vec2 p){ float a=.5,s=0.; for(int i=0;i<5;i++){ s+=a*ns(p); p=p*2.03+7.1; a*=.5; } return s; }
mat2 rot(float a){ float c=cos(a),s=sin(a); return mat2(c,-s,s,c); }
float bx(vec3 p, vec3 b, float r){ vec3 q=abs(p)-b+r; return length(max(q,0.))+min(max(q.x,max(q.y,q.z)),0.)-r; }
float rr(vec2 p, vec2 b, float r){ vec2 q=abs(p)-b+r; return length(max(q,0.))+min(max(q.x,q.y),0.)-r; }
float cyl(vec3 p, float r, float h, float k){ vec2 d=vec2(length(p.xz)-r,abs(p.y)-h)+k; return min(max(d.x,d.y),0.)+length(max(d,0.))-k; }
float smin(float a,float b,float k){ float h=max(k-abs(a-b),0.)/k; return min(a,b)-h*h*k*.25; }
float smax(float a,float b,float k){ return -smin(-a,-b,k); }
// materiales: 1 mesa 2 pared 3 caja 4 etiqueta 5 taza 6 cafe 7 lentes 8 vidrio 9 agua 10 cuaderno 11 hojas 12 listón
vec3 toBox(vec3 p){ if(SC==1){ p-=vec3(-.45,0,-1.3); p.xz=rot(.42)*p.xz; } return p; }
const vec3 LB=vec3(3.5,3.8,1.5);     // caja frontal
const vec3 SB=vec3(2.55,2.25,1.15);  // caja de la situacion
const vec3 NB=vec3(1.30,.235,1.72);   // libreta: medio ancho, medio grueso, medio largo
const float KM=.86;                   // tamano de la taza
vec3 toMug(vec3 p){ return (p-vec3(-1.72,1.25*KM,-.55))/KM; }
vec3 toNote(vec3 p){ p-=vec3(1.52,NB.y,1.18); p.xz=rot(.15)*p.xz; return p; }
float placa(vec3 p, vec2 b, float r, float h){ vec2 w=vec2(rr(p.xy,b,r),abs(p.z)-h); return min(max(w.x,w.y),0.)+length(max(w,0.)); }
float seg2(vec2 p, vec2 a, vec2 b){ vec2 q=p-a,d=b-a; return length(q-d*clamp(dot(q,d)/dot(d,d),0.,1.)); }
vec3 toLen(vec3 p){ if(SC==3){ p-=vec3(.15,0,4.5); p/=1.3; p.xz=rot(.34)*p.xz; return p; } p-=vec3(1.50,NB.y*2.+.004,1.38); p/=.68; p.xz=rot(-.20)*p.xz; return p; }
vec3 toPen(vec3 p){ if(SC==4){ p-=vec3(3.52,-1.2,.115); p.xy=rot(1.53)*p.xy; return vec3(p.x,p.z,p.y); } p-=vec3(-1.47,.064,2.42); p/=.80; p.xz=rot(.27)*p.xz; return p; }
vec3 toBli(vec3 p){ p-=vec3(-1.55,.035,2.75); p.xz=rot(.36)*p.xz; return p; }
float seg(vec3 p, vec3 a, vec3 b, float r0, float r1){ vec3 pa=p-a,ba=b-a; float h=clamp(dot(pa,ba)/dot(ba,ba),0.,1.); return length(pa-ba*h)-mix(r0,r1,h); }
float tira(vec3 p, vec2 b, float r, float y){ vec2 w=vec2(rr(p.xz,b,r),abs(p.y)-y); return min(max(w.x,w.y),0.)+length(max(w,0.)); }
float lente2(vec2 q){ q.x*=1.+.10*q.y; return rr(q,vec2(.56,.47),.40); }
const vec3 BB=vec3(2.75,1.18,1.02);  // camion: medio largo, medio alto, medio ancho
vec3 toBus(vec3 p){ p-=vec3(-.74,1.62,-1.3); p.xz=rot(.55)*p.xz; return p; }
void ad(inout vec2 r,float d,float m){ if(d<r.x) r=vec2(d,m); }
float pastillero(vec3 q){ vec2 c=vec2(.50,.56); vec2 i=clamp(round((q.xz-vec2(.25,0.))/c-vec2(0.,.5)),vec2(-2.,-1.),vec2(1.,0.)); vec3 u=q; u.xz-=vec2(.25,0.)+(i+vec2(0.,.5))*c; u.z-=clamp(u.z,-.10,.10); return length(u*vec3(1.,1.12,1.))-.135; }
vec2 map(vec3 p){
  if(SC==5){ vec2 r=vec2(p.z,2.); vec3 n=p-vec3(0,0,.42); n.xy=rot(.12)*n.xy; float b=bx(n,vec3(2.1,2.75,.5),.1); if(b>.4){ ad(r,b,10.); return r; }
    vec3 u=vec3(n.x,n.z,n.y); ad(r,tira(u-vec3(0,.33,0),vec2(2.05,2.7),.26,.035)-.03,10.); ad(r,tira(u+vec3(0,.33,0),vec2(2.05,2.7),.26,.035)-.03,10.); ad(r,bx(n-vec3(.03,0,0),vec3(1.96,2.6,.31),.05),11.);
    ad(r,bx(n-vec3(1.18,0,.395),vec3(.2,2.72,.018),.012),12.); return r; }
  if(SC==4){ vec2 r=vec2(p.z,1.); vec3 q=p-vec3(-.22,.19,.17);
    ad(r,placa(q+vec3(0,.02,.15),vec2(3.38,4.90),.20,.022)-.012,10.);                                  // carton
    for(int k=0;k<4;k++){ float h=float(k); vec3 w=q-vec3(.012*sin(h*2.3),-.062+.020*h,-.085+.075*h); ad(r,placa(w,vec2(3.27+.008*cos(h*4.),4.775),.17,.030)-.004,k==3?14.:11.); }
    vec3 a=p-vec3(-.22,5.03,.20); float i=clamp(round(a.x/.46),-6.,6.); a.x-=i*.46; a.x=abs(a.x)-.052; float an=length(vec2(length(a.yz*vec2(1.,.92))-.285,a.x))-.026; ad(r,an*.92,15.);
    vec3 e=toPen(p); float pb=length(vec2(max(abs(e.x)-2.5,0.),length(e.yz)))-.2; if(pb>.2) ad(r,pb,16.); else { vec2 z=abs(e.yz); float hx=max(z.y*.866+z.x*.5,z.x)-.115; float co=dot(vec2(length(e.yz),e.x-2.45),normalize(vec2(1.,.22))); ad(r,max(max(hx,co),-e.x-2.4)*.9,16.); }
    return r; }
  if(SC==6){ vec2 r=vec2(p.y+4.6,1.); ad(r,p.z+8.,2.); vec3 q=p-vec3(0,LB.y,-.16); ad(r,bx(q,vec3(LB.x,LB.y,.16),.06),3.); ad(r,bx(q-vec3(0,0,.16),vec3(LB.x-.2,LB.y-.2,.03),.025),4.);
    vec3 a=p-vec3(0,-2.3,-.2); a.x=abs(a.x)-2.15; ad(r,cyl(a,.16,2.4,.02),20.); a.y+=2.26; ad(r,cyl(a,.42,.05,.02),20.); return r; }
  vec2 r=vec2(p.y,1.); ad(r,p.z+8.,2.);
  if(SC==7){ vec3 b=toBus(p); float l=bx(b,BB+vec3(.2,.55,.2),.1); if(l>.4){ ad(r,l,21.); }
    else { float cu=bx(b,BB,.30); vec3 w=b-vec3(0,-1.10,0); w.x=abs(w.x+.05)-1.72; w.z=abs(w.z)-.86; float ru=length(w.xy);
      cu=smax(cu,-max(ru-.53,-(abs(b.z)-.55)),.04); ad(r,cu*.95,21.);
      ad(r,(max(ru-.44,abs(w.z)-.15)-.03)*.95,23.); ad(r,(max(ru-.24,abs(w.z)-.185)-.01)*.95,20.);
      vec3 f=b-vec3(BB.x,-.62,0); f.z=abs(f.z)-.70; ad(r,length(f*vec3(1.6,1.,1.))*.8-.17,24.); ad(r,bx(b-vec3(BB.x+.02,-.93,0),vec3(.07,.10,.94),.05),20.);
      vec3 e=b-vec3(BB.x+.10,.30,0); e.z-=1.16; ad(r,bx(e,vec3(.05,.20,.10),.04),23.); ad(r,bx(b-vec3(BB.x-.03,.93,0),vec3(.06,.15,.62),.04),25.); }
    vec3 g=p-vec3(2.62,0,1.75); ad(r,cyl(g-vec3(0,1.45,0),.06,1.45,.02),20.); ad(r,cyl(g-vec3(0,.04,0),.30,.04,.02),20.); ad(r,bx(g-vec3(0,2.75,.07),vec3(.50,.56,.035),.03),26.); return r; }
  if(SC==2||SC==3){ vec3 q=p-vec3(0,LB.y,-LB.z); ad(r,bx(q,LB,.05),3.); ad(r,bx(q-vec3(0,0,LB.z),vec3(LB.x-.2,LB.y-.2,.03),.025),4.); }
  if(SC==1){ vec3 q=toBox(p)-vec3(0,SB.y,0); ad(r,bx(q,SB,.045),3.); ad(r,bx(q-vec3(0,-.25,SB.z),vec3(SB.x-.2,1.45,.016),.014),4.);
    vec3 k=toBli(p); float kb=bx(k,vec3(1.35,.2,.75),.05); if(kb>.3) ad(r,kb,17.); else { ad(r,tira(k,vec2(1.28,.66),.16,.012)-.008,17.); ad(r,max(pastillero(k-vec3(0,.03,0)),-k.y)*.85,18.); }
    vec3 g=p-vec3(2.32,0,1.55); float b=length(g-vec3(0,1.5,0))-2.1;
    if(b>.5) ad(r,b,8.); else { float R0=.80+.085*g.y; vec3 c=g-vec3(0,1.5,0);
      float ou=cyl(c,R0,1.48,.07)*.96, inn=cyl(c-vec3(0,.22,0),R0-.065,1.5,.14)*.96;
      ad(r,smax(ou,-inn,.045),8.); ad(r,cyl(g-vec3(0,1.22,0),R0-.073,.93,.10)*.96,9.); } }
  if(SC==0){
    vec3 m=toMug(p); float b=length(m-vec3(.3,0,0))-2.4;
    if(b>.5) ad(r,b*KM,5.); else { float ro=1.20-.10*m.y*m.y*.35+.03*m.y; ro-=.16*smoothstep(-.85,-1.25,m.y);
      float ou=cyl(m,ro,1.25,.07), inn=cyl(m-vec3(0,.2,0),ro-.095,1.25,.16);
      vec3 hq=m-vec3(1.12,.02,0); hq.xz=rot(-.35)*hq.xz; float ring=abs(rr(hq.xy*vec2(1.,1.+.10*hq.x),vec2(.66,.70),.56)); vec2 hw=vec2(ring,hq.z); float hd=length(hw*vec2(1.,.82))-.115;
      float bd=smin(ou,hd,.20); ad(r,smax(bd,-inn,.05)*.93*KM,5.); ad(r,cyl(m-vec3(0,.62,0),ro-.085,.2,.01)*KM,6.); }
    vec3 n=toNote(p); float nb=bx(n-vec3(0,0,.2),vec3(1.42,.30,2.05),.05);
    if(nb>.4) ad(r,nb,10.); else {
      float canal=.020*exp(-pow((n.x+1.02)/.040,2.)), bl=.012*smoothstep(1.3,.6,length(n.xz*vec2(.9,.7)));
      vec3 t=n; t.y=abs(n.y)-(NB.y-.026)+canal-bl*step(0.,n.y);
      float ta=max(tira(t-vec3(.0,0,0),vec2(NB.x,NB.z),.13,.014)-.012,-(n.x+1.16));          // pastas
      float lo=max(max(abs(rr(n.xy-vec2(-.60,0.),vec2(.70,NB.y-.013),.17))-.013,n.x+1.12),abs(n.z)-NB.z+.012); // lomo redondo
      ad(r,min(ta,lo)*.85,10.);
      float hojas=tira(n-vec3(-.02,0,0),vec2(1.22,1.645),.09,NB.y-.052); hojas+=.0035*sin(n.y*230.+3.*ns(n.xz*2.)); ad(r,hojas*.8,11.);
      ad(r,max(abs(rr(n.xy-vec2(0.,0.),vec2(1.6,NB.y+.007),.02))-.006,max(abs(n.x-.98)-.062,abs(n.z)-NB.z-.002))*.9,12.);  // elastico
      ad(r,bx(n-vec3(.98,0,NB.z+.006),vec3(.062,NB.y+.012,.006),.005),12.);
      float li=seg2(n.zy,vec2(1.55,-.02),vec2(1.80,-.05)); li=min(li,seg2(n.zy,vec2(1.80,-.05),vec2(1.93,-NB.y+.012))); li=min(li,seg2(n.zy,vec2(1.93,-NB.y+.012),vec2(2.16,-NB.y+.010)));
      ad(r,max(li-.008,max(abs(n.x+.35+.10*(n.z-1.6))-.052,n.z-2.12-abs(n.x+.35+.10*(n.z-1.6))*.9))*.85,19.); }
    vec3 e=toPen(p); float pb=length(vec2(max(abs(e.x)-1.5,0.),length(e.yz)))-.2; if(pb>.2) ad(r,pb*.8,16.); else { vec2 z=abs(e.yz); float hx=max(z.y*.866+z.x*.5,z.x)-.078; float co=dot(vec2(length(e.yz),-e.x-1.5),normalize(vec2(1.,.22))); ad(r,max(max(hx,co),e.x-1.5)*.72,16.); }
  }
  if(SC==0||SC==3){ float k=SC==3?1.3:.68;
    vec3 l=toLen(p); float lb=bx(l-vec3(0,.5,-.95),vec3(1.45,.62,1.2),.05);
    if(lb>.35) ad(r,lb*k,7.); else { vec3 a=l-vec3(0,.53,0); a.x=abs(a.x); a.z+=.05*a.x*a.x;
      float d2=lente2(a.xy-vec2(.71,0)); vec2 w=max(abs(vec2(d2-.02,a.z))-vec2(.012,.026),0.); float fm=length(w)-.034;
      float br=length(vec2(length(a.xy-vec2(0,.03))-.16,a.z))-.04; br=max(br,.03-a.y); fm=smin(fm,br,.05);
      float hj=bx(a-vec3(1.285,.20,-.03),vec3(.045,.055,.05),.02); fm=smin(fm,hj,.05);
      vec3 t=a-vec3(1.31,.20,0.); float tm=smin(seg(t,vec3(0,0,-.04),vec3(-.03,-.06,-1.35),.036,.034),seg(t,vec3(-.03,-.06,-1.35),vec3(-.12,-.69,-1.92),.036,.044),.08);
      ad(r,min(fm,tm)*k*.93,7.); ad(r,max(d2,abs(a.z)-.006)*k*.93,13.); } }
  return r; }
vec3 nrm(vec3 p){ vec2 e=vec2(.0016,0); float d=map(p).x; return normalize(vec3(map(p+e.xyy).x,map(p+e.yxy).x,map(p+e.yyx).x)-d); }
vec2 march(vec3 ro, vec3 rd, float mx, bool ins){ float t=.004; for(int i=0;i<190;i++){ vec2 h=map(ro+rd*t); float d=ins?abs(h.x):h.x; if(d<.0009) return vec2(t,h.y); t+=d*.92; if(t>mx) break; } return vec2(-1.); }
// ventana y hojas que recortan el sol
float gobo(vec3 p, vec3 l){ if(SC==5) return 1.;
  if(SC>=6){ float t=(-14.-p.x)/l.x; vec3 q=p+l*t; float s=1.; for(int i=0;i<34;i++){ float k=float(i); vec2 b=vec2(gob.x-10.+k*.46+sin(k*5.1)*.7,gob.y+4.2+sin(k*1.9)*2.1+cos(k*.7)*1.1); vec2 d=rot(.6+sin(k*2.3)*.8)*(vec2(q.z,q.y)-b); if(abs(d.y)<.40*(1.-d.x*d.x/1.3)&&abs(d.x)<1.14) s=.12; } return s; } float t=(-14.-p.x)/l.x; vec3 q=p+l*t; vec2 w=vec2(q.z,q.y)-gob;
  vec2 c=abs(w)-vec2(5.2,6.2); if(max(c.x,c.y)>0.) return 0.;
  if(abs(w.x)<.28||abs(w.y-1.2)<.24) return 0.;
  for(int i=0;i<9;i++){ float k=float(i); vec2 b=vec2(-5.2+k*.42,-6.+k*.95+sin(k*2.)*.4); vec2 d=rot(.7+sin(k*1.7)*.9)*(w-b); if(length(d*vec2(.62,2.1))<1.05) return .06; }
  return 1.; }
vec3 sky(vec3 d){ float w=smoothstep(.25,.75,dot(d,normalize(vec3(-.85,.35,.4)))); vec3 c=mix(Ew*.55,Ew,d.y*.5+.5)+Ec*w*2.2;
  float s=smoothstep(.02,.0,max(abs(d.z/abs(d.x)-.45)-.32,abs(d.y/abs(d.x)-.55)-.4))*step(d.x,0.); return c+Ec*s*3.5; }
struct M{ vec3 c; float r; float f; };
const vec3 AZ=vec3(.008,.052,.118), AM=vec3(.78,.27,.018), PAP=vec3(.80,.78,.72);
M madera(vec2 u){ float pl=floor((u.y+1.1)/3.3), v=u.y-pl*3.3; float id=h1(vec2(pl,3.7));
  vec2 w=vec2(u.x*.16+id*31.,v*.55+id*7.); float wp=fbm(w)*1.5+fbm(w*3.1)*.35;
  float ce=mix(.2,3.1,id); float ra=length(vec2((v-ce)*1.15+wp*.9,1.3+.10*u.x+wp*.35))*5.2; float an=fract(ra); an=smoothstep(0.,.75,an)*(1.-smoothstep(.86,1.,an));
  float fb=fbm(vec2(u.x*1.1,u.y*34.)), fi=ns(vec2(u.x*3.2,u.y*120.)); float po=smoothstep(.70,.86,ns(vec2(u.x*2.1+9.,u.y*62.)))*(.35+.65*an);
  vec3 c=mix(vec3(.335,.168,.076),vec3(.190,.083,.036),an*.40+.10+(fb-.5)*.62); c*=.90+.18*id+(fi-.5)*.16; c=mix(c,c*.52,po*.55); c*=.93+.14*fbm(u*.5);
  float s=abs(fract((u.y+1.1)/3.3)-.5); c*=mix(.30,1.,smoothstep(.5,.4935,s)); return M(c,.30+.16*an+.1*po,.04); }
float borde(vec3 q, vec3 b){ vec3 e=b-abs(q); float a=min(e.x,min(e.y,e.z)), c=max(e.x,max(e.y,e.z)); float m=e.x+e.y+e.z-a-c; return smoothstep(.050,.016,m); }
M calle(vec3 p){ vec2 u=p.xz; vec3 c=vec3(.265,.225,.180)*(.86+.22*fbm(u*2.2))*(.93+.14*ns(u*46.)); vec2 g=abs(fract(vec2(u.x/3.1+.5,u.y/3.1+.32))-.5); c*=mix(.62,1.,smoothstep(.5,.488,max(g.x,g.y))); return M(c,.9,.015); }
M muro(vec3 p){ float b=SC==6?-1.3:1.75; vec3 c=p.y<b?vec3(.020,.105,.125):wallC*vec3(.86,.79,.66); c*=.95+.09*fbm(p.xy*1.7)+.03*ns(p.xy*30.); c*=mix(.72,1.,smoothstep(.0,.035,abs(p.y-b))); return M(c,1.,0.); }
M mat(float id, vec3 p, vec3 n){
  if(SC>=6&&id<1.5) return calle(p);
  if(SC>=6&&id<2.5) return muro(p);
  if(SC==6&&id<3.5) return M(vec3(.012,.150,.130)*(.97+.06*fbm(p.xy*9.)),.32,.04);
  if(id>19.5){ if(id<20.5) return M(vec3(.50,.51,.52),.30,.5); if(id>22.5&&id<23.5) return M(vec3(.018,.018,.020),.75,.03); if(id>23.5&&id<24.5) return M(vec3(.92,.88,.74),.05,.10); if(id>24.5&&id<25.5) return M(vec3(.95,.60,.12),.4,.03);
    if(id>25.5){ vec3 g=p-vec3(2.62,2.75,1.82); vec3 c=vec3(.012,.150,.130); if(rr(g.xy,vec2(.43,.49),.03)<0.) c=PAP; if(rr(g.xy-vec2(0,.03),vec2(.27,.22),.07)<0.) c=AZ; if(rr(g.xy-vec2(0,.11),vec2(.21,.08),.02)<0.) c=PAP; if(length(vec2(abs(g.x)-.15,g.y+.22))<.065) c=AZ; return M(c,.5,.03); }
    vec3 b=toBus(p); vec3 nb=toBus(p+n)-b; vec3 c=vec3(.84,.82,.76); float ro=.16; if(b.y<-.30) c=vec3(.012,.150,.130); if(abs(b.y+.24)<.065) c=AM;
    bool vid=false; if(abs(nb.z)>.75){ float x=b.x; if(x>1.55&&b.z>0.){ vec2 u=vec2(x-2.02,b.y+.08); if(rr(u,vec2(.36,.88),.07)<.035) c=vec3(.05); if(rr(vec2(abs(u.x)-.175,u.y),vec2(.15,.82),.05)<0.) vid=true; } else if(x<1.5&&x>-2.6){ float k=mod(x+2.55,.80)-.40; if(rr(vec2(k,b.y-.38),vec2(.345,.40),.09)<0.) vid=true; } }
    if(nb.x>.75&&rr(vec2(b.z,b.y-.22),vec2(.80,.46),.14)<0.) vid=true; if(vid) return M(vec3(.018,.032,.042),.04,.16); return M(c*(.97+.05*fbm(b.xy*5.)),ro,.05); }
  if(id<1.5) return madera(SC==4?vec2(p.y*-1.+2.,p.x+1.7):p.xz);
  if(id<2.5){ if(SC==5) return M(vec3(.0035,.026,.056),.7,.02); return M(wallC*(.965+.06*fbm(p.xy*2.6)),1.,0.); }
  if(id<3.5){ vec3 q=toBox(p); vec3 c=AZ, B=SC==1?SB:LB; if(SC==1) q.y-=SB.y; else q-=vec3(0,LB.y,-LB.z);
    if(SC==1&&q.y>1.55) c=PAP;
    if(n.y>.5){ c=SC==1?PAP:AZ; vec2 u=q.xz; float li=abs(u.y-B.z*.72); float la=abs(abs(u.x)-B.x*.93); if(li<.014||(la<.012&&u.y<B.z*.72)) c*=.42; if(abs(u.y-B.z*.72)<.05&&abs(u.x)<.34) c*=length(vec2(u.x,(u.y-B.z*.72)*4.))<.30?.62:1.; }
    if(SC==1&&toBox(p+n).x-toBox(p).x>.5){ vec2 u=vec2(q.z,q.y); if(rr(u-vec2(.0,-1.45),vec2(.82,.42),.04)<0.){ c=PAP; float k=h1(vec2(floor(u.x*24.),2.)); if(k>.5&&abs(u.x)<.68&&abs(u.y+1.45)<.27) c=AZ; }
      if(abs(u.x)<.72) for(int i=0;i<4;i++){ float y=.95-float(i)*.30; if(rr(u-vec2(-.72+.5*(1.44-.3*float(i%3)),y),vec2(.5*(1.44-.3*float(i%3)),.045),.04)<0.) c=mix(AZ,PAP,.75); } }
    c=mix(c,mix(c,vec3(.62,.62,.60),.55),borde(q,B)); c*=.97+.06*fbm(p.xy*9.+p.z*4.); return M(c,.40,.035); }
  if(id<4.5){ vec3 c=vec3(.86,.84,.785); if(SC>=2){ float y=p.y-LB.y; if(y>LB.y-.2-.34) c=vec3(.55,.165,.014); }
    else { vec3 q=toBox(p)-vec3(0,SB.y-.25,0); if(q.y>1.17) c=AM;
      vec2 u=rot(-.5)*(q.xy-vec2(-1.08,-.14)); float cp=rr(u,vec2(.36,.82),.36); if(cp<0.){ c=u.y>0.?AM:AZ; if(rr(u-vec2(-.17,.0),vec2(.045,.46),.045)<0.) c=mix(c,vec3(.85),.55); if(abs(u.y)<.018) c=vec3(.85,.83,.78); }
      if(rr(q.xy-vec2(.86,.42),vec2(.92,.12),.11)<0.||rr(q.xy-vec2(.66,-.08),vec2(.72,.12),.11)<0.||rr(q.xy-vec2(.46,-.58),vec2(.52,.12),.11)<0.) c=AZ; }
    c*=.975+.05*fbm(p.xy*22.); return M(c,.75,.02); }
  if(id<5.5){ vec3 m=toMug(p); float a=atan(m.z,m.x); float y=m.y+.035*sin(a*2.+1.)+.02*sin(a*5.); vec3 c=vec3(.010,.058,.118); float e=length(m.xz);
    c=mix(c,vec3(.030,.115,.175),.5*fbm(vec2(a*3.,m.y*5.))); if(h1(floor(vec2(a*34.,m.y*30.)))>.955&&length(fract(vec2(a*34.,m.y*30.))-.5)<.36) c=mix(c,vec3(.005,.018,.035),.8);
    c=mix(c,vec3(.36,.22,.11),smoothstep(1.17,1.25,m.y)*.75); if(y<-.80) c=mix(vec3(.60,.48,.34),vec3(.50,.37,.24),ns(vec2(a*40.,m.y*40.))*.7); return M(c,y<-.80?.75:.075,y<-.80?.02:.05); }
  if(id<6.5){ float e=length(toMug(p).xz); return M(mix(vec3(.050,.018,.007),vec3(.26,.125,.045),smoothstep(.93,1.09,e)*.8),.04,.04); }
  if(id<7.5){ vec3 l=toLen(p)*1.; float t=fbm(l.xy*vec2(5.,7.)+l.z*4.+3.); return M(mix(vec3(.030,.011,.006),vec3(.40,.145,.030),smoothstep(.50,.74,t)),.07,.05); }
  if(id<10.5){ vec2 u=SC==5?p.xy:(SC==4?p.xy:toNote(p).xz); float tj=sin(u.x*95.)*sin(u.y*95.); if(SC==0&&n.y<.75){ vec3 q=toNote(p); return M(vec3(.68,.595,.46)*(.90+.16*ns(vec2((q.x+q.z)*40.,q.y*40.))),.9,.015); }
    if(SC==0){ float hx=ns(vec2(u.x*70.,u.y*11.)), hz=ns(vec2(u.x*11.,u.y*70.)); vec3 c=vec3(.72,.63,.49)*(.80+.16*tj+.20*(hx+hz)*.5+.10*fbm(u*3.)); vec3 q=toNote(p); c*=mix(.62,1.,smoothstep(.0,.06,abs(q.x+1.02))); return M(c,.9,.015); }
    vec3 c=SC==4?AZ*1.3:vec3(.76,.69,.57); return M(c*(.94+.07*tj+.08*fbm(u*7.)),.75,.025); }
  if(id<11.5){ if(SC==0){ vec3 q=toNote(p); float l=abs(q.z)>1.6?q.x:q.z; float f=.55*ns(vec2(q.y*150.,l*1.3))+.45*ns(vec2(q.y*320.+9.,l*3.)); return M(vec3(.84,.79,.68)*(.62+.50*f),.95,.0); } float k=SC>=4?p.z:p.y; return M(vec3(.86,.83,.75)*(.80+.22*smoothstep(.15,.5,abs(fract(k*46.)-.5)*2.)),.95,.0); }
  if(id>18.5) return M(AZ*1.25*(.85+.3*ns(vec2(p.x*90.,p.z*8.))),.45,.04);
  if(id<12.5){ if(SC==0){ float st=toNote(p).x; return M(AM*(.78+.30*step(.45,fract(st*42.))),.65,.03); } return M((SC==5?vec3(.55,.165,.014):AM)*(.9+.2*step(.5,fract((SC==5?p.x:p.x+p.z*.16)*26.))),.6,.03); }
  if(id<14.5){ float y=p.y; vec3 c=vec3(.86,.835,.765); float v=(360.-y*50.); float k=mod(v-236.,74.); if(v>232.&&v<560.&&min(k,74.-k)<.9) c=vec3(.40,.50,.58); float hx=p.x+.22; if(abs(hx)<3.0&&rr(vec2(mod(hx+.23,.46)-.23,y-4.74),vec2(.115,.062),.05)<0.) c*=.13; c*=.985+.03*fbm(p.xy*14.); return M(c,.88,.012); }
  if(id<15.5) return M(vec3(.16,.16,.17),.18,.55);
  if(id<16.5){ vec3 e=toPen(p); float x=SC==4?-e.x:e.x; float L=SC==4?2.45:1.5, h=SC==4?.50:.34; float b=x+L; vec2 z=e.yz; float on=.035*cos(atan(z.y,z.x)*6.); if(b<h*.28) return M(vec3(.030,.030,.034),.35,.06); if(b<h+on) return M(vec3(.62,.40,.21)*(.9+.2*ns(vec2(b*20.,atan(z.y,z.x)*8.))),.8,.02); if(x>L-.42) return M(AZ,.25,.05); if(x>L-.50) return M(vec3(.85,.80,.70),.3,.05); return M(SC==4?AM*vec3(.62,.50,.5):AM,.22,.05); }
  if(id<17.5) return M(vec3(.62,.62,.61),.26,.45);
  { vec3 k=toBli(p); float z=k.z; float r0=round((z)/.56-.5); float lz=z-(r0+.5)*.56; return M(lz>0.?vec3(.80,.77,.70):AM,.08,.05); } }
vec3 cosd(vec3 n){ float a=6.2831853*rnd(),z=2.*rnd()-1.; return normalize(n+vec3(sqrt(1.-z*z)*vec2(cos(a),sin(a)),z)*.999); }
vec3 sun(vec3 p, vec3 n, float id){ vec3 l=normalize(Ld+(vec3(rnd(),rnd(),rnd())-.5)*.024); float c=dot(n,l); if(c<=0.) return vec3(0);
  float g=((SC==2||SC==3||SC==6)&&id>2.5&&id<5.)?1.:gobo(p,l); if(SC==4&&id>13.5&&id<14.5) g=mix(.70,1.,g); if(g<=0.) return vec3(0); vec3 ro=p+n*.006; float a=1.;
  for(int k=0;k<7;k++){ vec2 h=march(ro,l,24.,false); if(h.x<0.||h.y<2.5&&h.y>1.5&&(SC<4||SC>=6)) break;
    if(h.y>12.5&&h.y<13.5){ a*=.90; ro+=l*(h.x+.05); }
    else if(h.y>7.5&&h.y<9.5){ vec3 g0=vec3(2.32,0,1.55); vec2 d=ro.xz-g0.xz, lx=normalize(l.xz); float di=abs(d.x*lx.y-d.y*lx.x)/.86; float hy=ro.y+l.y*(length(d)/length(l.xz)); float ag=step(hy,2.2); a=mix(.80,mix(.42,2.6,pow(max(1.-di*1.55,0.),2.2)),ag); if(di>.93) a=.45; vec2 sale=ro.xz-g0.xz; float B2=dot(sale,l.xz), A2=dot(l.xz,l.xz), C2=dot(sale,sale)-1.1; float D2=B2*B2-A2*C2; ro+=l*(D2>0.?max((-B2+sqrt(D2))/A2,h.x+.05):h.x+.05); }
    else return vec3(0); }
  return Lc*c*g*a; }
void main(){
  ivec2 ip=ivec2(gl_FragCoord.xy); sd=uint(ip.x)*1973u+uint(ip.y)*9277u+uint(fr)*26699u+1u; rnd();rnd();
  vec2 px=vec2(-85.,-60.)+(vec2(gl_FragCoord.x,R.y-gl_FragCoord.y)+(vec2(rnd()+rnd(),rnd()+rnd())-1.)*.6)/S;
  vec3 ro=cam.xyz, rd=normalize(vec3((px.x-195.)/F,-(px.y-cam.w)/F,-1.));
  { float fd=SC==7?cam.z-.2:SC>=4?cam.z-.2:cam.z-.9; vec3 foc=ro+rd*(fd/-rd.z); float a=6.2831853*rnd(),r=sqrt(rnd())*(SC>=2?.02:.075); ro+=vec3(cos(a)*r,sin(a)*r,0); rd=normalize(foc-ro); }
  vec3 T=vec3(1),C=vec3(0); bool ins=false;
  for(int b=0;b<12;b++){
    vec2 h=march(ro,rd,60.,ins); if(h.x<0.){ C+=T*sky(rd); break; }
    vec3 p=ro+rd*h.x; vec3 n=nrm(p);
    if(h.y>7.5&&h.y<9.5){ bool en=dot(n,rd)<0.; float ior=h.y<8.5?1.5:1.33; vec3 N=en?n:-n; float et=en?1./ior:ior; float c0=-dot(N,rd); float f0=pow((1.-ior)/(1.+ior),2.); float k=1.-et*et*(1.-c0*c0);
      float fr0=f0+(1.-f0)*pow(1.-(en?c0:sqrt(max(k,0.))),5.); if(k<0.||rnd()<fr0){ rd=reflect(rd,N); ro=p+N*.006; } else { rd=normalize(refract(rd,N,et)); ro=p-N*.006; ins=en; if(en) T*=h.y<8.5?vec3(.985,.995,.995):vec3(.95,.99,1.); } continue; }
    if(h.y>12.5&&h.y<13.5){ float q=.045+.955*pow(1.-abs(dot(n,rd)),5.); vec3 N=dot(n,rd)<0.?n:-n; if(rnd()<q*1.6){ rd=reflect(rd,N); ro=p+N*.006; } else { T*=vec3(.95,.97,.96); ro=p+rd*.045; } continue; }
    ins=false; M m=mat(h.y,p,n);
    { float q=h.y<1.5?.010:(h.y<2.5&&SC<4?.020:(h.y>9.5&&h.y<10.5?.030:(h.y>2.5&&h.y<4.5||h.y>13.5&&h.y<14.5?.008:0.))); if(q>0.){ vec3 s=h.y<1.5?vec3(2.,9.,26.):vec3(h.y>9.5&&h.y<10.5?30.:9.); if(SC==4&&h.y<1.5) s=vec3(26.,2.,9.); vec3 k=p*s; n=normalize(n+q*vec3(ns(k.yz)-.5,ns(k.xz+3.)-.5,ns(k.xy+7.)-.5)*2.); } } float fz=m.f+(1.-m.f)*pow(1.-max(dot(n,-rd),0.),5.)*(1.-m.r)*.9;
    if(m.f>0.&&rnd()<fz){ rd=normalize(mix(reflect(rd,n),cosd(n),m.r*m.r*1.1)); if(dot(rd,n)<0.) rd=reflect(rd,n); ro=p+n*.006; continue; }
    T*=m.c; C+=T*sun(p,n,h.y); rd=cosd(n); ro=p+n*.006;
    if(b>2){ float q=max(T.x,max(T.y,T.z)); if(rnd()>q) break; T/=max(q,.05); }
  }
  C=min(C,vec3(9.)); o=vec4(C,1.)+texelFetch(prev,ip,0);
}'''
TM = r'''#version 300 es
precision highp float; uniform sampler2D prev; uniform vec2 R; uniform float ex; out vec4 o;
void main(){ vec4 a=texelFetch(prev,ivec2(gl_FragCoord.xy),0); vec3 c=a.rgb/a.a*ex;
 c=(c*(2.51*c+.03))/(c*(2.43*c+.59)+.14); float l=dot(c,vec3(.2126,.7152,.0722)); c=mix(vec3(l),c,1.06); c=clamp(c,0.,1.); o=vec4(mix(12.92*c,1.055*pow(c,vec3(1./2.4))-.055,step(.0031308,c)),1.); }'''
JS = r'''([FS,TM,W,H,U])=>{ const c=document.createElement('canvas'); c.width=W;c.height=H; const g=c.getContext('webgl2',{preserveDrawingBuffer:true,powerPreference:'high-performance'}); if(!g.getExtension('EXT_color_buffer_float')) throw 'sin float';
 const sh=(t,s)=>{const x=g.createShader(t);g.shaderSource(x,s);g.compileShader(x);if(!g.getShaderParameter(x,g.COMPILE_STATUS))throw new Error(g.getShaderInfoLog(x));return x};
 const pr=f=>{const p=g.createProgram();g.attachShader(p,sh(g.VERTEX_SHADER,'#version 300 es\nvoid main(){vec2 p=vec2((gl_VertexID<<1)&2,gl_VertexID&2);gl_Position=vec4(p*2.-1.,0,1);}'));g.attachShader(p,sh(g.FRAGMENT_SHADER,f));g.linkProgram(p);if(!g.getProgramParameter(p,g.LINK_STATUS))throw new Error(g.getProgramInfoLog(p));return p};
 const P=pr(FS),Q=pr(TM); const mk=()=>{const t=g.createTexture();g.bindTexture(g.TEXTURE_2D,t);g.texStorage2D(g.TEXTURE_2D,1,g.RGBA32F,W,H);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.NEAREST);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MAG_FILTER,g.NEAREST);const f=g.createFramebuffer();g.bindFramebuffer(g.FRAMEBUFFER,f);g.framebufferTexture2D(g.FRAMEBUFFER,g.COLOR_ATTACHMENT0,g.TEXTURE_2D,t,0);return [t,f]};
 let a=mk(),b=mk(),n=0; g.viewport(0,0,W,H);
 const di=g.getExtension('WEBGL_debug_renderer_info'); window.gpu=di?g.getParameter(di.UNMASKED_RENDERER_WEBGL):'?';
 window.step=k=>{ for(let i=0;i<k;i++){ g.useProgram(P); const L=x=>g.getUniformLocation(P,x); g.uniform2f(L('R'),W,H); g.uniform1i(L('fr'),n++); for(const [x,v] of Object.entries(U)){ if(x=='SC')g.uniform1i(L(x),v); else if(typeof v=='number')g.uniform1f(L(x),v); else g['uniform'+v.length+'f'](L(x),...v);}
  g.bindTexture(g.TEXTURE_2D,a[0]); g.bindFramebuffer(g.FRAMEBUFFER,b[1]); g.enable(g.SCISSOR_TEST); const ts=Math.ceil(H/4); for(let y=0;y<H;y+=ts){ g.scissor(0,y,W,ts); g.drawArrays(g.TRIANGLES,0,3); g.flush(); } g.disable(g.SCISSOR_TEST); [a,b]=[b,a]; } g.bindFramebuffer(g.FRAMEBUFFER,a[1]); g.readPixels(0,0,1,1,g.RGBA,g.FLOAT,new Float32Array(4)); };
 window.fin=ex=>{ g.useProgram(Q); g.bindFramebuffer(g.FRAMEBUFFER,null); g.bindTexture(g.TEXTURE_2D,a[0]); g.uniform2f(g.getUniformLocation(Q,'R'),W,H); g.uniform1f(g.getUniformLocation(Q,'ex'),ex); g.drawArrays(g.TRIANGLES,0,3); return c.toDataURL('image/png') }; return window.gpu }'''
def nz(*v): l=sum(x*x for x in v)**.5; return [x/l for x in v]
# luz: direccion del sol, color, cielo de la ventana, relleno, pared, exposicion, ventana (z, y)
K=[(0.00,(-.78,.47,.51),(4.6,3.5,2.35),(.58,.65,.75),(.53,.50,.46),(.80,.715,.60),.590,(2.5,11.6)),   # manana temprano
   (0.38,(-.67,.69,.50),(4.5,4.05,3.4),(.66,.74,.82),(.61,.60,.585),(.80,.745,.66),.560,(2.5,16.0)),   # mediodia
   (0.74,(-.80,.45,.50),(4.8,3.35,2.1),(.58,.57,.58),(.52,.45,.39),(.80,.67,.50),.595,(2.5,11.4)),     # tarde
   (1.00,(-.86,.31,.46),(4.6,2.55,1.35),(.50,.46,.52),(.42,.37,.37),(.78,.585,.43),.640,(2.5,9.0))]    # ocaso
def luz(t):
    for a,b in zip(K,K[1:]):
        if a[0]<=t<=b[0]:
            u=(t-a[0])/(b[0]-a[0]); u=u*u*(3-2*u); m=lambda x,y:[p+(q-p)*u for p,q in zip(x,y)]
            return dict(Ld=nz(*m(a[1],b[1])),Lc=m(a[2],b[2]),Ec=m(a[3],b[3]),Ew=m(a[4],b[4]),wallC=m(a[5],b[5]),gob=m(a[7],b[7])),a[6]+(b[6]-a[6])*u
def E(sc,t,cam,v0,f,gob=None,ex=None,**k):
    u,e=luz(t); u.update(k); u['gob']=gob or u['gob']; return sc,u,cam,v0,f,ex or e
FR=([0,13,22],-150,1100)
ES={'inicio':E(0,0,[0,8.2,19],52,1090,[1.5,9.5]),'situacion':E(1,.06,[0,7.4,19],165,1010,[1.5,9.6]),
    'paso02':E(3,.10,*FR),'paso03':E(3,.19,*FR),'paso04':E(3,.28,*FR),'paso05':E(3,.36,*FR),'paso06':E(2,.44,*FR),'paso07':E(2,.54,*FR),
    'paso08':E(3,.64,*FR),'paso09':E(2,.74,*FR),'paso09b':E(2,.84,*FR),'paso10':E(2,1.,*FR),
    'ruta01':E(7,.10,[0,7.4,19],165,1010,[1.5,9.6]),
    **{f'ruta{n:02d}':E(6,t,*FR) for n,t in zip(range(2,11),(.10,.19,.28,.36,.44,.54,.64,.74,1.))},
    'libreta':E(4,.45,[0,0,22],360,1100,[15.6,9.6],.50,Ld=nz(-.60,.42,.68)),
    'icono':E(5,.3,[0,0,22],422,1100,None,.60,Ld=nz(-.55,.55,.63))}
if __name__=='__main__':
    names=sys.argv[1].split(',') if sys.argv[1]!='todas' else list(ES); N=int(sys.argv[2]); S=float(sys.argv[3]) if len(sys.argv)>3 else 2.7
    with sync_playwright() as p:
        b=p.chromium.launch(channel='chrome',headless=True,args=['--use-angle=d3d11','--enable-gpu','--ignore-gpu-blocklist','--force_high_performance_gpu'])
        for nm in names:
            sc,u,cm,v0,f,ex=ES[nm]; pg=b.new_page(); t=time.time()
            pg.evaluate(JS,[FS,TM,int(560*S),int(1000*S),dict(SC=sc,S=S,cam=list(cm)+[v0],F=f,**u)])
            for i in range(0,N,4): pg.evaluate('step(4)')
            d=pg.evaluate(f'fin({ex})'); Image.open(io.BytesIO(base64.b64decode(d.split(',')[1]))).convert('RGB').save(f'img/{nm}.png'); print(nm,round(time.time()-t,1),'s',flush=True); pg.close()
        b.close()
