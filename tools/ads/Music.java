import java.util.*;
/**
 * An original score, composed from numbers. Every story has a theme of its own: its scale, chords, instruments and rhythm come from the
 * {@link Style}, its melody from the seed, and each scene's mood decides how much of the band plays.
 */
public class Music {
 static final int R=48000; float[] l,r,wl,wr; Random rnd; double spb; int root; Style st; int[] mel;
 /** lead, arp and pad name instruments; kit is the drums; drive is how full the fights are. */
 record Style(int[] scale,int[][] chords,int beats,String lead,String arp,String pad,String bass,String kit,double drive,double room,int up){}
 static final int[] MINOR={0,2,3,5,7,8,10},MAJOR={0,2,4,5,7,9,11},DORIAN={0,2,3,5,7,9,10},PHRYG={0,1,3,5,7,8,10},HARM={0,2,3,5,7,8,11},LYDIAN={0,2,4,6,7,9,11},IN={0,2,3,7,8,12,14};
 static final Map<String,Style> STYLES=new LinkedHashMap<>();
 static { int[][] hero={{0},{5},{2},{6}},sad={{0},{3},{5},{4}},pop={{0},{4},{5},{3}},dark={{0},{1},{0},{6}},two={{0},{3},{0},{4}},rise={{5},{6},{0},{0}},fall={{0},{6},{5},{4}},wander={{0},{2},{3},{4}};
  STYLES.put("training", new Style(MINOR,hero,4,"brass","pluck","strings","bass","rock",1,.35,0));       // 1 a comeback
  STYLES.put("mischief", new Style(DORIAN,two,4,"pizz","pizz","organ","bounce","swing",.85,.2,0));         // 2 cheeky, then monstrous
  STYLES.put("chase",    new Style(MAJOR,pop,4,"xylo","pizz","strings","bounce","train",.8,.18,0));        // 3 a silly race
  STYLES.put("dragon",   new Style(HARM,fall,4,"brass","strings","choir","deep","taiko",1.1,.55,0));       // 4 the city against a dragon
  STYLES.put("toybox",   new Style(MAJOR,wander,4,"xylo","bell","strings","bounce","light",.85,.35,0));    // 5 trying every magic
  STYLES.put("dungeon",  new Style(PHRYG,dark,4,"organ","deep","choir","deep","industrial",1,.6,-12));     // 6 the Dark Cube
  STYLES.put("piano",    new Style(MINOR,pop,4,"piano","piano","strings","deep","film",.9,.6,0));          // 7 the boy without magic
  STYLES.put("lullaby",  new Style(HARM,sad,3,"box","box","choir","deep","waltz",.95,.7,12));              // 8 the song in the forest
  STYLES.put("blades",   new Style(IN,two,4,"flute","koto","strings","deep","taiko",1,.4,0));              // 9 one guard and a hundred swords
  STYLES.put("stars",    new Style(LYDIAN,wander,4,"bell","box","choir","bass","light",.85,.75,0));        // 10 the sky opens
  STYLES.put("frost",    new Style(MINOR,fall,4,"bell","glass","choir","deep","film",1,.7,0));             // 11 the frozen island
  STYLES.put("dawn",     new Style(MAJOR,new int[][]{{5},{3},{0},{4}},4,"piano","strings","choir","deep","film",.95,.6,0)); } // 12 waiting for morning
 static double hz(double m){ return 440*Math.pow(2,(m-69)/12); }
 int deg(int d){ int n=st.scale.length; if(st.scale==IN){ int[] five={0,2,3,7,8}; return five[Math.floorMod(d,5)]+12*Math.floorDiv(d,5); } return st.scale[Math.floorMod(d,n)]+12*Math.floorDiv(d,n); }
 int step(){ return st.scale==IN?2:2; }
 int chord(int c,int i){ int n=st.scale==IN?5:7; return deg(c+Math.floorMod(i,3)*step()+n*Math.floorDiv(i,3)); }
 void put(double t,float[] s,double g,double pan,double wet){ int o=(int)(t*R); double a=g*Math.min(1,1-pan),b=g*Math.min(1,1+pan); for(int i=0;i<s.length&&o+i<l.length;i++){ if(o+i<0)continue; l[o+i]+=s[i]*a; r[o+i]+=s[i]*b; wl[o+i]+=s[i]*a*wet; wr[o+i]+=s[i]*b*wet; } }
 // ---- drums
 float[] kick(double len){ float[] s=new float[(int)(len*R)]; double ph=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(46+140*Math.exp(-t*34))/R; s[i]=(float)(Math.tanh(1.7*Math.sin(ph))*Math.exp(-t*(2.5/len))*(t<.002?t/.002:1)*Math.min(1,(len-t)/.02)); } return s; }
 float[] taiko(double f){ float[] s=new float[(int)(1.0*R)]; double ph=0,lp=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(f+.7*f*Math.exp(-t*22))/R; lp+=.12*(rnd.nextGaussian()-lp); s[i]=(float)((Math.sin(ph)*.9+lp*2*Math.exp(-t*25))*Math.exp(-t*5.2)*Math.min(1,(1-t)/.05)); } return s; }
 float[] snare(){ float[] s=new float[(int)(.28*R)]; double hp=0,pv=0; for(int i=0;i<s.length;i++){ double t=i/(double)R,n=rnd.nextGaussian(); hp=.75*(hp+n-pv); pv=n; s[i]=(float)((hp*.32*Math.exp(-t*17)+Math.sin(2*Math.PI*190*t)*.5*Math.exp(-t*26))); } return s; }
 float[] hat(double d){ float[] s=new float[(int)(.09*R)]; double a=0,pv=0; for(int i=0;i<s.length;i++){ double n=rnd.nextGaussian(); a=.4*(a+n-pv); pv=n; s[i]=(float)(a*.26*Math.exp(-i/(double)R*d)); } return s; }
 float[] block(double f){ float[] s=new float[(int)(.12*R)]; for(int i=0;i<s.length;i++){ double t=i/(double)R; s[i]=(float)((Math.sin(2*Math.PI*f*t)+.5*Math.sin(2*Math.PI*f*2.7*t))*Math.exp(-t*55)*.6*Math.min(1,t/.0008)); } return s; }
 float[] clank(){ float[] s=new float[(int)(.9*R)]; double[] f={211,347,523,811,1290}; for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0; for(int k=0;k<5;k++) x+=Math.sin(2*Math.PI*f[k]*t)*Math.exp(-t*(4+k*2.5)); s[i]=(float)(x*.18*Math.min(1,t/.001)); } return s; }
 float[] crash(){ float[] s=new float[(int)(2.2*R)]; double a=0,pv=0; for(int i=0;i<s.length;i++){ double n=rnd.nextGaussian(); a=.6*(a+n-pv); pv=n; s[i]=(float)(a*.22*Math.exp(-i/(double)R*2.1)); } return s; }
 float[] riser(double len){ float[] s=new float[(int)(len*R)]; double y=0,z=0; for(int i=0;i<s.length;i++){ double u=i/(double)s.length; double c=.01+.35*u*u; y+=c*(rnd.nextGaussian()-y); z+=c*(y-z); s[i]=(float)((y-z)*1.1*u*u); } return s; }
 float[] boom(){ float[] s=new float[(int)(2.4*R)]; double ph=0,y=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*(33+60*Math.exp(-t*9))/R; y+=.05*(rnd.nextGaussian()-y); s[i]=(float)((Math.tanh(2.2*Math.sin(ph))*.95*Math.exp(-t*1.9)+y*1.6*Math.exp(-t*4))*Math.min(1,(2.4-t)/.1)); } return s; }
 // ---- instruments
 float[] saws(double m,double len,double att,double rel,double cut,double det,int n,double vib){ float[] s=new float[(int)((len+rel)*R)]; double[] ph=new double[n]; for(int k=0;k<n;k++) ph[k]=rnd.nextDouble(); double f=hz(m),y1=0,y2=0; for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0,v=1+vib*Math.sin(2*Math.PI*5.3*t)*Math.min(1,t/.35); for(int k=0;k<n;k++){ double dt=f*v*(1+det*(k-(n-1)/2.0)/n)/R; ph[k]+=dt; ph[k]-=Math.floor(ph[k]); double p=ph[k],w=2*p-1; if(p<dt){ double q=p/dt; w-=q+q-q*q-1; } else if(p>1-dt){ double q=(p-1)/dt; w-=q*q+q+q+1; } x+=w; } x/=Math.sqrt(n); double e=Math.min(1,t/att)*(t>len?Math.max(0,1-(t-len)/rel):1); e*=e; double c=1-Math.exp(-2*Math.PI*cut*(.35+.65*e)/R); y1+=c*(x-y1); y2+=c*(y1-y2); s[i]=(float)(y2*e*.5); } return s; }
 float[] choir(double m,double len){ float[] s=saws(m,len,.25,.5,3200,.016,5,.006); double[] F={620,1050,2500},q={8,9,10},g={1,.55,.18}; float[] o=new float[s.length]; for(int k=0;k<3;k++){ double w=2*Math.PI*F[k]/R,al=Math.sin(w)/(2*q[k]),a0=1+al,b0=al/a0,a1=-2*Math.cos(w)/a0,a2=(1-al)/a0,x1=0,x2=0,y1=0,y2=0; for(int i=0;i<s.length;i++){ double y=b0*s[i]-b0*x2-a1*y1-a2*y2; x2=x1; x1=s[i]; y2=y1; y1=y; o[i]+=y*g[k]*5; } } for(int i=0;i<s.length;i++) o[i]+=s[i]*.18f; return o; }
 float[] partials(double m,double len,double[] ratio,double[] amp,double decay,double grow,double att){ float[] s=new float[(int)(len*R)]; double f=hz(m); for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0; for(int h=0;h<ratio.length;h++) if(f*ratio[h]<18000) x+=Math.sin(2*Math.PI*f*ratio[h]*t)*amp[h]*Math.exp(-t*(decay+grow*h)); s[i]=(float)(x*.42*Math.min(1,t/att)*Math.min(1,(len-t)/.05)); } return s; }
 float[] koto(double m,double len,double damp){ int n=(int)(len*R),p=(int)Math.round(R/hz(m)); float[] s=new float[n]; float[] d=new float[p]; double y=0; for(int i=0;i<p;i++){ y+=.55*(rnd.nextGaussian()*.6-y); d[i]=(float)y; } int k=0; float last=0; for(int i=0;i<n;i++){ float x=d[k]; float nx=(float)((x*.5+last*.5)*damp); last=x; d[k]=nx; k=(k+1)%p; s[i]=(float)(x*1.3*Math.min(1,(n-i)/(R*.05))); } return s; }
 float[] flute(double m,double len){ float[] s=new float[(int)((len+.15)*R)]; double ph=0,n=0; for(int i=0;i<s.length;i++){ double t=i/(double)R; ph+=2*Math.PI*hz(m-.4*Math.exp(-t*28))*(1+.007*Math.sin(2*Math.PI*5.1*t)*Math.min(1,t/.3))/R; n+=.2*(rnd.nextGaussian()-n); double e=Math.min(1,t/.05)*(t>len?Math.max(0,1-(t-len)/.15):1); s[i]=(float)((Math.sin(ph)+.22*Math.sin(2*ph)+.1*Math.sin(3*ph)+n*.25)*e*.42); } return s; }
 float[] play(String w,double m,double len){ return switch(w){
   case "piano" -> partials(m,Math.max(1.6,len+.8),new double[]{1,2.001,3.004,4.01,5.02,6.03,7.05},new double[]{1,.5,.27,.16,.1,.06,.04},1.5,.9,.004);
   case "box" -> partials(m+12,1.7,new double[]{1,2.76,5.4,8.9},new double[]{1,.32,.16,.05},2.6,3.5,.002);
   case "bell" -> partials(m+12,2.4,new double[]{1,2,2.4,3,4.2,5.4},new double[]{1,.45,.3,.22,.14,.08},1.7,1.1,.002);
   case "glass" -> partials(m+12,1.2,new double[]{1,2.32,4.25,6.63},new double[]{.9,.4,.25,.12},3.6,2.4,.002);
   case "xylo" -> partials(m+12,.45,new double[]{1,3,6.1,9.9},new double[]{1,.35,.14,.05},9,7,.001);
   case "pizz" -> koto(m,.5,.985); case "koto" -> koto(m,1.6,.9965); case "pluck" -> koto(m,.9,.994);
   case "flute" -> flute(m+12,len*.92); case "brass" -> saws(m,len*.9,.045,.14,2300,.008,4,.003);
   case "organ" -> partialsHeld(m,len*.95); case "strings" -> saws(m,len*.95,.09,.25,2100,.014,5,.005); case "choir" -> choir(m,len);
   case "deep" -> saws(m,len*.9,.01,.08,420,.006,3,0); default -> saws(m,len*.9,.01,.1,900,.008,3,0); }; }
 float[] partialsHeld(double m,double len){ float[] s=new float[(int)((len+.12)*R)]; double f=hz(m); double[] q={.5,1,2,3,4,6},g={.5,1,.6,.35,.25,.12}; for(int i=0;i<s.length;i++){ double t=i/(double)R,x=0; for(int h=0;h<6;h++) x+=Math.sin(2*Math.PI*f*q[h]*t)*g[h]; s[i]=(float)(x*.2*Math.min(1,t/.02)*(t>len?Math.max(0,1-(t-len)/.12):1)); } return s; }
 double gain(String w){ return switch(w){ case "piano","koto","pluck" -> 1.15; case "xylo","pizz" -> 1.3; case "choir" -> .8; case "organ" -> .75; case "flute" -> .8; default -> 1; }; }
 void pad(double t,int c,double len,double g){ for(int i=0;i<3;i++) put(t,play(st.pad,root+12+chord(c,i),len),g*gain(st.pad),-.5+i*.5,st.room); put(t,play("deep",root+chord(c,0)%12,len),g*1.1,0,.1); }
 void lead(double t,int b,int q,int c,double g,int oct,double len){ int m=mel[(b%4*(st.beats*2)+q)%mel.length]; if(m==-99) return; boolean strong=q%(st.beats==3?3:4)==0; int note=strong?chord(c,m%3)+(m>=3?12:0):deg(c+m); put(t,play(st.lead,root+12+oct+st.up+note,len),g*gain(st.lead),.05,st.room); }
 void arp(double t,int c,int q,double g,double len){ int[] p=st.beats==3?new int[]{0,2,4,3,2,1}:new int[]{0,2,1,3,2,4,3,1}; put(t+(rnd.nextDouble()-.5)*.006,play(st.arp,root+12+(st.up<0?0:st.up)+chord(c,p[q%p.length]),len),g*gain(st.arp),(q%3-1)*.35,st.room); }
 void bass(double t,int c,int q,double g){ int m=root-12+Math.floorMod(chord(c,0),12); if(m<28) m+=12; if(st.bass.equals("bounce")) put(t,play("bass",q%4==0?m:q%4==2?m+7:m+12,spb*.32),g*.8,0,.04); else put(t,play(st.bass,m,spb*.44),g,0,.04); }
 void drums(double t,int b,int q,boolean full,double g){ boolean on=q%2==0; int n=st.beats*2; switch(st.kit){
   case "rock","film" -> { if(q==0||q==3||q==4&&b%2==1||q==6&&b%4==3) put(t,kick(.34),.85*g,0,.02); if(q==2||q==6){ put(t,snare(),(st.kit.equals("film")?.35:.55)*g,0,.35); put(t,taiko(68),.4*g,0,.4);} put(t,hat(on?70:30),.32*g,.25,.05); if(full) put(t+spb/4,hat(80),.16*g,-.25,.05); }
   case "taiko" -> { int[] acc={3,0,1,2,0,1,2,1}; if(acc[q%8]>0) put(t,taiko(acc[q%8]==1?96:62),(.25+.2*acc[q%8])*g,acc[q%8]==1?.3:0,.45); if(full&&(q==3||q==7)) put(t+spb/4,taiko(104),.3*g,-.3,.4); if(q==0&&b%2==0) put(t,kick(.5),.7*g,0,.1); if(full) put(t,block(q%2==0?900:1150),.16*g,.4,.2); }
   case "industrial" -> { if(on) put(t,kick(.3),.8*g,0,.05); if(q==2||q==6) put(t,clank(),.5*g,.2,.5); if(q==5) put(t,clank(),.25*g,-.4,.6); if(full) put(t,hat(45),.25*g,-.2,.1); if(q==0) put(t,taiko(50),.6*g,0,.5); }
   case "swing" -> { if(q==0||q==5) put(t,kick(.28),.75*g,0,.02); if(q==2||q==6) put(t,snare(),.42*g,0,.2); put(on?t:t+spb*.17,hat(on?60:35),.3*g,.3,.05); if(q%4==3) put(t+spb*.17,block(760),.22*g,-.3,.15); }
   case "train" -> { if(on) put(t,kick(.2),.6*g,0,.02); put(t,snare(),(on?.14:.34)*g,.1,.12); put(t+spb/4,snare(),.1*g,-.1,.1); if(q%4==2) put(t,block(1200),.22*g,.35,.15); }
   case "waltz" -> { if(q==0) put(t,taiko(58),.75*g,0,.5); if(q==2||q==4) put(t,taiko(98),.3*g,q==2?-.3:.3,.4); if(full&&q%2==1) put(t,hat(50),.2*g,.2,.2); if(full&&q==0) put(t,kick(.4),.6*g,0,.1); }
   default -> { if(q==0||q==4) put(t,kick(.26),.6*g,0,.02); if(q==4) put(t,snare(),.3*g,0,.3); put(t,hat(on?85:50),.22*g,on?-.3:.3,.08); if(full&&q%4==3) put(t,block(980),.15*g,.4,.3); } } }
 /** moods: {start second, name}. */
 float[][] make(double total,List<Object[]> moods,long seed,double bpm,int key,String style){
  st=STYLES.get(style); if(st==null) throw new IllegalArgumentException("no such style "+style); rnd=new Random(seed); int n=(int)((total+.2)*R); l=new float[n]; r=new float[n]; wl=new float[n]; wr=new float[n]; spb=60/bpm; root=key; int per=st.beats*2; double bar=spb*st.beats;
  mel=new int[per*4]; int[] half=new int[per]; int c0=2; for(int i=0;i<per;i++){ boolean strong=i%(st.beats==3?3:4)==0; if(!strong&&rnd.nextInt(100)<38){ half[i]=-99; continue; } c0=Math.max(0,Math.min(5,c0+rnd.nextInt(5)-2)); half[i]=c0; }
  for(int i=0;i<mel.length;i++){ int b=i/per,q=i%per; mel[i]=half[q]; if(b==1&&q>=per/2&&mel[i]!=-99) mel[i]=Math.min(5,mel[i]+1); if(b==3) mel[i]=q==0?2:q==per/2?0:q>per/2?-99:half[q]; }
  for(int b=0;b*bar<total;b++){ double t0=b*bar; int c=st.chords[b%4][0];
   for(int q=0;q<per;q++){ double t=t0+q*spb/2; if(t>=total) break; String m=mood(moods,t+.02); boolean start=q==0||!m.equals(mood(moods,t-spb/2)); double left=bar-q*spb/2; boolean on=q%2==0;
    switch(m){
     case "calm" -> { if(start) pad(t,c,left,.1); arp(t,c,q,.17,spb); if(q%2==0) lead(t,b,q,c,.22,0,spb); }
     case "sad" -> { if(start) pad(t,c,left,.11); if(q%4==0) lead(t,b,q,c,.3,0,spb*2); if(q==per-2) arp(t,c,2,.12,spb*2); }
     case "tense" -> { if(start) pad(t,c,left,.1); if(q%2==0) arp(t,c,q/2,.13,spb); if(q==0||q==3) put(t,taiko(60),q==0?.5:.32,0,.5); bass(t,c,q,.22); if(on) put(t,hat(70),.16,.3,.1); }
     case "build" -> { if(start) pad(t,c,left,.12); arp(t,c,q,.17,spb/2); if(on) put(t,kick(.3),.5,0,0); int d=q<per/2?1:2; for(int k=0;k<d;k++) put(t+k*spb/2/d,st.kit.equals("taiko")||st.kit.equals("waltz")?taiko(96):snare(),.1+.035*q,0,.3); bass(t,c,q,.26); }
     case "battle","win" -> { boolean win=m.equals("win"); double g=st.drive; if(start){ pad(t,c,left,win?.13:.1); if(q==0&&b%4==0||start&&q!=0) put(t,crash(),.26,0,.4); } drums(t,b,q,true,g); bass(t,c,q,.36); arp(t,c,q,.14,spb/2); lead(t,b,q,c,win?.32:.26,0,spb*(win?.9:.6)); if(win&&on) lead(t,b,q,c,.12,12,spb); }
     default -> {} } } }
  // the changes of scene: a riser into a fight, a boom on it
  for(int i=0;i<moods.size();i++){ double t=(double)moods.get(i)[0]; String m=(String)moods.get(i)[1],p=i==0?"":(String)moods.get(i-1)[1]; if(m.equals(p)) continue; if(Set.of("battle","win","hit","end").contains(m)){ boolean soft=st.kit.equals("train")||st.kit.equals("swing")||st.kit.equals("light"); put(t,boom(),soft?.45:.7,0,.4); put(t,crash(),.3,0,.5); double rs=Math.min(1.6,t); if(rs>.3) put(t-rs,riser(rs),.35,0,.3); } if(m.equals("end")){ int c=0; for(int k=0;k<4;k++){ put(t+k*.07,play(st.lead,root+12+st.up+chord(c,k),2.4),.26*gain(st.lead),(k-1.5)*.3,.8); } for(int k=0;k<3;k++) put(t,play(st.pad,root+12+chord(c,k),2.6),.13*gain(st.pad),(k-1)*.4,.8); } }
  verb(wl,l,new int[]{1557,1617,1491,1422,1277,1356}); verb(wr,r,new int[]{1580,1640,1514,1445,1300,1379}); return new float[][]{l,r}; }
 String mood(List<Object[]> m,double t){ String s=(String)m.get(0)[1]; for(Object[] o:m) if((double)o[0]<=t+1e-6) s=(String)o[1]; return s; }
 static void verb(float[] in,float[] out,int[] ds){ float[] sum=new float[in.length]; for(int d:ds){ float[] b=new float[d*2]; int p=0; float lp=0; for(int i=0;i<in.length;i++){ float y=b[p]; lp=y*.65f+lp*.35f; b[p]=in[i]+lp*.8f; p=(p+1)%b.length; sum[i]+=y; } } float[] a=new float[556*2]; int p=0; for(int i=0;i<in.length;i++){ float y=a[p],x=sum[i]*.12f; a[p]=x+y*.5f; p=(p+1)%a.length; out[i]+=y-x*.5f; } }
}
