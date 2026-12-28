import java.util.*;
/** An original score, composed from numbers: each bar plays the mood of the scene it falls in. */
public class Music {
 static final int R = 48000; float[] l, r, wl, wr; Random rnd; double spb; int root; int[][] prog; int[] mel;
 static double hz(double m){ return 440*Math.pow(2,(m-69)/12); }
 void put(double t,float[] s,double g,double pan,double wet){ int o=(int)(t*R); double a=g*Math.min(1,1-pan), b=g*Math.min(1,1+pan); for(int i=0;i<s.length&&o+i<l.length;i++){ if(o+i<0)continue; l[o+i]+=s[i]*a; r[o+i]+=s[i]*b; wl[o+i]+=s[i]*a*wet; wr[o+i]+=s[i]*b*wet; } }
 float[] kick(double len){ float[] s=new float[(int)(len*R)]; double ph=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(46+150*Math.exp(-t*32))/R; s[i]=(float)(Math.tanh(1.8*Math.sin(ph))*Math.exp(-t*(5/len*.5))*(t<.002?t/.002:1)); } return s; }
 float[] taiko(){ float[] s=new float[(int)(.9*R)]; double ph=0,lp=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(68+50*Math.exp(-t*22))/R; lp+=.12*(rnd.nextGaussian()-lp); s[i]=(float)((Math.sin(ph)*.9+lp*2*Math.exp(-t*25))*Math.exp(-t*5.5)); } return s; }
 float[] snare(){ float[] s=new float[(int)(.28*R)]; double hp=0,pv=0; for(int i=0;i<s.length;i++){ double t=i/(double)R,n=rnd.nextGaussian(); hp=.75*(hp+n-pv); pv=n; s[i]=(float)((hp*.32*Math.exp(-t*17)+Math.sin(2*Math.PI*190*t)*.5*Math.exp(-t*26))); } return s; }
 float[] hat(double d){ float[] s=new float[(int)(.09*R)]; double a=0,pv=0; for(int i=0;i<s.length;i++){ double n=rnd.nextGaussian(); a=.4*(a+n-pv); pv=n; s[i]=(float)(a*.3*Math.exp(-i/(double)R*d)); } return s; }
 float[] crash(){ float[] s=new float[(int)(2.2*R)]; double a=0,pv=0; for(int i=0;i<s.length;i++){ double n=rnd.nextGaussian(); a=.6*(a+n-pv); pv=n; s[i]=(float)(a*.26*Math.exp(-i/(double)R*2.1)); } return s; }
 float[] saws(double m,double len,double att,double rel,double cut,double det,int n){ float[] s=new float[(int)((len+rel)*R)]; double[] ph=new double[n]; for(int k=0;k<n;k++) ph[k]=rnd.nextDouble(); double f=hz(m),y1=0,y2=0; for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0; for(int k=0;k<n;k++){ ph[k]+=f*(1+det*(k-(n-1)/2.0)/n)/R; ph[k]-=Math.floor(ph[k]); x+=2*ph[k]-1; } x/=Math.sqrt(n); double e=Math.min(1,t/att)*(t>len?Math.max(0,1-(t-len)/rel):1); double c=1-Math.exp(-2*Math.PI*cut*(.4+.6*e)/R); y1+=c*(x-y1); y2+=c*(y1-y2); s[i]=(float)(y2*e*.5); } return s; }
 float[] pluck(double m,double len,double bright){ float[] s=new float[(int)(len*R)]; double f=hz(m); for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0; for(int h=1;h<=6;h++) x+=Math.sin(2*Math.PI*f*h*t*(1+.0004*h*h))/Math.pow(h,1.3)*Math.exp(-t*(1.8+h*bright)); s[i]=(float)(x*.4*Math.min(1,t/.003)*Math.min(1,(len-t)/.05)); } return s; }
 float[] riser(double len){ float[] s=new float[(int)(len*R)]; double y=0,z=0,ph=0; for(int i=0;i<s.length;i++){ double u=i/(double)s.length; double c=.01+.35*u*u; y+=c*(rnd.nextGaussian()-y); z+=c*(y-z); ph+=2*Math.PI*(120+700*u*u)/R; s[i]=(float)((y-z)*1.1*u*u+Math.sin(ph)*.07*u*u); } return s; }
 float[] boom(){ float[] s=new float[(int)(2.4*R)]; double ph=0,y=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(33+60*Math.exp(-t*9))/R; y+=.05*(rnd.nextGaussian()-y); s[i]=(float)(Math.tanh(2.2*Math.sin(ph))*.95*Math.exp(-t*1.9)+y*1.6*Math.exp(-t*4)); } return s; }
 int note(int[] ch,int i){ return ch[Math.floorMod(i,3)]+12*Math.floorDiv(i,3); }
 /** moods: {start second, name}. */
 float[][] make(double total,List<Object[]> moods,long seed,double bpm,int key){
  rnd=new Random(seed); int n=(int)((total+.2)*R); l=new float[n]; r=new float[n]; wl=new float[n]; wr=new float[n]; spb=60/bpm; root=key; double bar=spb*4;
  int[][][] ps={{{0,3,7},{8,12,15},{3,7,10},{10,14,17}},{{0,3,7},{5,8,12},{8,12,15},{7,11,14}},{{0,3,7},{10,14,17},{8,12,15},{10,14,17}},{{0,3,7},{3,7,10},{5,8,12},{8,12,15}}}; prog=ps[(int)(Math.floorMod(seed,4))];
  mel=new int[16]; int c=3; for(int i=0;i<16;i++){ c+=rnd.nextInt(3)-1; if(c<2||c>6)c=4; mel[i]=rnd.nextInt(5)==0&&i%4!=0?-99:c; } mel[0]=3; mel[8]=5; mel[15]=3;
  for(int b=0;b*bar<total;b++){ double t0=b*bar; int[] ch=prog[b%4]; 
   for(int q=0;q<8;q++){ double t=t0+q*spb/2; if(t>=total)break; String m=mood(moods,t+.02), nx=mood(moods,t+bar); int[] k=ch; double hum=(rnd.nextDouble()-.5)*.004; boolean beat=q%2==0;
    boolean start=q==0||!m.equals(mood(moods,t-spb/2));
    switch(m){
     case "calm" -> { if(start) pad(t,k,Math.min(bar,bar-q*spb/2),900,.11); put(t+hum,pluck(root+24+note(k,new int[]{0,1,2,4,3,2,1,2}[q]),1.4,1.6),.2,(q%3-1)*.35,.5); if(q==0) put(t,saws(root+k[0]%12,bar*.95,.05,.3,220,.004,2),.2,0,.1); }
     case "sad" -> { if(start) pad(t,k,bar-q*spb/2,650,.12); if(q%4==0||q==3) put(t,pluck(root+24+note(k,mel[(b*2+q/2)%16]==-99?2:mel[(b*2+q/2)%16]-1),2.4,1.1),.3,.1,.8); }
     case "tense" -> { if(start) pad(t,new int[]{0,1,7},bar-q*spb/2,420,.13); if(q%4==0){ put(t,taiko(),.55,0,.4); put(t+spb*.32,taiko(),.35,0,.4);} put(t,hat(60),.35,.3,.1); put(t,saws(root-12+(q==7?1:0),spb*.4,.004,.05,340,.006,2),.32,0,.1); }
     case "build" -> { if(start){ pad(t,k,bar-q*spb/2,1300,.12);} int div=q<4?1:2; for(int d=0;d<div*(q>=6?2:1);d++) put(t+d*spb/2/(div*(q>=6?2:1)),snare(),.18+.05*q,0,.3); if(beat) put(t,kick(.3),.6,0,0); put(t,saws(root+note(k,q%3),spb*.4,.004,.05,700+q*200,.006,3),.24,0,.15); }
     case "battle","win" -> { boolean win=m.equals("win"); int up=win?12:0; if(start){ pad(t,k,bar-q*spb/2,win?2400:1700,.12); put(t,crash(),.32,0,.4); }
       if(q==0||q==3||q==4&&b%2==1||q==6&&b%4==3) put(t,kick(.34),.92,0,.02); if(q==2||q==6){ put(t,snare(),.62,0,.35); put(t,taiko(),.4,0,.3);} put(t,hat(q%2==1?28:70),.42,.25,.05); put(t+spb/4,hat(80),.22,-.25,.05);
       put(t+hum,saws(root-12+k[0]%12,spb*.42,.004,.05,520,.008,3),.44,0,.03); for(int d=0;d<2;d++) put(t+d*spb/4,saws(root+12+k[(q+d)%3],spb*.2,.004,.04,2100,.008,3),.15,d==0?-.4:.4,.25);
       int mm=mel[(b%2*8+q)%16]; if(mm!=-99) put(t,saws(root+12+up+note(k,mm-1),spb*.46,.015,.12,win?3200:2500,.012,5),.23,0,.5); }
     default -> { } } } }
  // the changes of scene: a riser into a fight, a boom on it
  for(int i=0;i<moods.size();i++){ double t=(double)moods.get(i)[0]; String m=(String)moods.get(i)[1], p=i==0?"":(String)moods.get(i-1)[1]; if(m.equals(p))continue; if(m.equals("battle")||m.equals("win")||m.equals("hit")||m.equals("end")||m.equals("tense")){ put(t,boom(),m.equals("tense")?.5:.8,0,.4); if(!m.equals("tense")){ put(t,crash(),.45,0,.5); double rs=Math.min(1.8,t); if(rs>.3) put(t-rs,riser(rs),.5,0,.3);} } if(m.equals("end")) for(int k=0;k<3;k++) put(t,saws(root+12+prog[0][k],2.2,.01,1.8,1800,.01,5),.2,(k-1)*.4,.7); }
  verb(wl,l,new int[]{1557,1617,1491,1422,1277,1356}); verb(wr,r,new int[]{1580,1640,1514,1445,1300,1379}); return new float[][]{l,r}; }
 void pad(double t,int[] k,double len,double cut,double g){ for(int i=0;i<3;i++){ put(t,saws(root+12+k[i],len,.12,.35,cut,.012,4),g,-.5+i*.5,.5); } put(t,saws(root+k[0],len,.12,.35,cut*.5,.008,2),g*1.2,0,.2); }
 String mood(List<Object[]> m,double t){ String s=(String)m.get(0)[1]; for(Object[] o:m) if((double)o[0]<=t+1e-6) s=(String)o[1]; return s; }
 static void verb(float[] in,float[] out,int[] ds){ float[] sum=new float[in.length]; for(int d:ds){ float[] b=new float[d*2]; int p=0; float lp=0; for(int i=0;i<in.length;i++){ float y=b[p]; lp=y*.65f+lp*.35f; b[p]=in[i]+lp*.8f; p=(p+1)%b.length; sum[i]+=y; } } float[] a=new float[556*2]; int p=0; for(int i=0;i<in.length;i++){ float y=a[p],x=sum[i]*.12f; a[p]=x+y*.5f; p=(p+1)%a.length; out[i]+=y-x*.5f; } }
}
