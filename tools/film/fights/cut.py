"""cut.py <story.py> <out.mp4|out.jpg> [t,t,...] : a real fight, jump-cut to the voice.
The story file gives SAY [(id, gap before)], SHOTS [(start, clip, source second, zoom, x, y)], TAGS, FREEZE and END as
functions of the voice times. Sounds come from the fight's own log: every spell and every hit is heard when it lands."""
import sys,json,subprocess,math,pickle,re,wave,os,numpy as np
sys.path.insert(0,'/tmp/ed')
from ui import *
from PIL import ImageEnhance
SR=48000; FPS=30
st={}; exec(open(sys.argv[1]).read(),st); OUT=sys.argv[2]; ST=[float(x) for x in sys.argv[3].split(',')] if len(sys.argv)>3 else None
C=pickle.load(open('/tmp/ed/lines.pkl','rb')); TXT={k:(t,sp) for k,sp,t in (l.rstrip('\n').split('|') for l in open(st['LINES']) if l.strip())}
t=0; AT={}; EN={}; CAP=[]; VO=[]
for k,g in st['SAY']:
    a=C[TXT[k]]; t+=g; d=len(a)/24000; AT[k]=t; EN[k]=t+d; VO.append((t,a)); ws=TXT[k][0].split()
    n=np.array([len(w)+1.2+(3 if w[-1] in ',.?!' else 0) for w in ws]); c=np.r_[0,np.cumsum(n)]/n.sum()*d+t
    i=0
    while i<len(ws):                         # two to four words at a time, broken where the sentence breaks
        j=i+1
        while j<len(ws) and j-i<4 and len(' '.join(ws[i:j+1]))<19 and ws[j-1][-1] not in ',.?!': j+=1
        CAP.append([c[i],c[j],' '.join(ws[i:j]).strip(',.').replace("I P's","IP's").replace('I P','IP')]); i=j
    t+=d
for a,b in zip(CAP,CAP[1:]): a[1]=min(a[1]+.25,b[0])
CAP[-1][1]+=.4
SHOTS=st['shots'](AT,EN); TAGS=st['tags'](AT,EN); FRZ=st['freeze'](AT,EN); END=st['end'](AT,EN)
@functools.lru_cache(None)
def cap(x,size=78,col=(255,255,255)):
    f=font(size); b=f.getbbox(x,stroke_width=9); im=Image.new('RGBA',(b[2]-b[0]+8,b[3]-b[1]+8),(0,0,0,0)); ImageDraw.Draw(im).text((4-b[0],4-b[1]),x,font=f,fill=col+(255,),stroke_width=9,stroke_fill=(0,0,0,255)); return im
GOLD=(255,214,70); RED=(255,70,60)
def circle(im,x,y,rx,ry,u):                  # drawn by hand: a wobbly red ring that closes in a quarter of a second
    d=ImageDraw.Draw(im); n=max(2,int(70*min(1,u/.25))); p=[]
    for i in range(n): a=-2.2+i/70*6.9; r=1+.05*math.sin(a*3+1)+.0006*i; p.append((x+rx*r*math.cos(a),y+ry*r*math.sin(a)))
    d.line(p,fill=(235,30,30),width=11,joint='curve')
def over(im,t):
    for a,b,x in CAP:
        if a<=t<b: put(im,cap(x),W//2,1290); break
    for a,b,x,cy,px,col in TAGS:
        if a<=t<b: o=mc(x,px,col); put(im,o,W//2,cy,pop(t-a,.16))
    for a,b,x,y,rx,ry in FRZ.get('rings',[]):
        if a<=t<b: circle(im,x,y,rx,ry,t-a)
    if t>=END[0]:
        u=t-END[0]; put(im,stack([mc('FAIRYCRAFT',14,(255,196,64)),mc(st['IP'],8,(110,235,120))],edge=(255,170,40)),W//2,520,pop(u))
    return im
def frame(raw,s,t):
    im=Image.frombytes('RGB',(W,H),raw); im=ImageEnhance.Color(im).enhance(st.get('COLOR',1.08)); im=ImageEnhance.Contrast(im).enhance(st.get('CONTRAST',1.03))
    z=s[3]+(s[6]*(t-s[0]) if len(s)>6 else 0)
    if z>1.002:
        w,h=W/z,H/z; x=min(max(0,s[4]*W-w/2),W-w); y=min(max(0,s[5]*H-h/2),H-h); im=im.resize((W,H),2,box=(x,y,x+w,y+h))
    return im
TOT=END[1]; SEG=list(zip(SHOTS,[x[0] for x in SHOTS[1:]]+[TOT]))
def path(c): return c if c[0]=='/' else f"{st['DIR']}/{c}.mp4"
if ST:
    ims=[]
    for t in ST:
        s=[x for x,e in SEG if x[0]<=t][-1]; fz=s[2]<0; src=abs(s[2])+(0 if fz else t-s[0])
        r=subprocess.run(['ffmpeg','-v','error','-ss',f'{src:.3f}','-i',path(s[1]),'-frames:v','1','-f','rawvideo','-pix_fmt','rgb24','-'],capture_output=True).stdout
        ims.append(over(frame(r,s,t),t).resize((270,480),2))
    n=min(9,len(ims)); sh=Image.new('RGB',(270*n,480*((len(ims)+n-1)//n)))
    for i,m in enumerate(ims): sh.paste(m,(i%n*270,i//n*480))
    sh.save(OUT,quality=88); print({k:round(v,2) for k,v in AT.items()},'end',round(TOT,2)); sys.exit()
# ---------------- sound
src=open('/tmp/ed/audio.py').read(); ns={}
head=src.split('# ---- music')[0].replace("V=json.load(open('/tmp/ed/voice.json'));","V=[];").replace("S={x['id']:x['start'] for x in V}; E={x['id']:x['end'] for x in V}","").replace("END=E['join']+.75; N=int(END*SR)",""); exec(head,ns)
mu=src.split('# ---- music')[1].split('CH=[')[0]; exec('#'+mu,ns)
add,lp,hp,norm,T=[ns[k] for k in ('add','lp','hp','norm','T')]; N=int(TOT*SR); fx=np.zeros(N); mus=np.zeros(N)
def ev(clip):
    try: return [l.split() for l in open(f"{st['EV']}/{clip}.ev")]
    except OSError: return []
rng=np.random.default_rng(3); vary=lambda x:np.interp(np.arange(0,len(x),rng.uniform(.88,1.14)),np.arange(len(x)),x)
for s,e in SEG:
    if s[2]<0 or s[1][0]=='/': continue
    for l in ev(s[1]):
        u=2+int(l[1])/20-s[2]+s[0]
        if not s[0]-.05<=u<e-.02: continue
        room=lambda x:x[:max(1,int((e-u+.12)*SR))]
        if l[2]=='cast': add(fx,room(vary(ns['whoosh'](.35))),u,.30); add(fx,room(vary(ns['fire'](.7))),u+.15,.34)
        elif l[2]=='boss' and len(l[3])>3: add(fx,room(vary(ns['hit']())),u,.55)
        elif l[2]=='hero': add(fx,room(vary(ns['hit']())),u,.9); add(fx,room(vary(ns['boom'](.6))),u,.55)
for n,at,g in st['cues'](AT,EN): add(fx,ns[n](),at,g)
# footsteps-and-wind bed, so the gaps between words are never dead silent
wind=lp(rng.standard_normal(N),420)*(.6+.4*np.sin(2*np.pi*np.arange(N)/SR*.23)); fx+=norm(wind)*.045
q=60/132; bass=[38,38,41,36]; quiet=st['quiet'](AT,EN)
b=0
while b*q<TOT:                               # a plain low beat under the fight; it stops dead when he dies
    at=b*q
    if not any(x<=at<y for x,y in quiet):
        add(mus,ns['kick'],at,.8) if b%2==0 else add(mus,ns['snare'],at,.3)
        for h in range(2): add(mus,ns['hat'],at+h*q/2+rng.normal(0,.004),.12); add(mus,lp(ns['saw'](ns['midi'](bass[b//8%4]-(0 if h==0 else 0)),q*.4),300)*np.linspace(1,.2,int(q*.4*SR)),at+h*q/2,.7)
        if b%8==6: add(mus,ns['pluck'](bass[b//8%4]+36),at,.2); add(mus,ns['pluck'](bass[b//8%4]+39),at+q/2,.2)
    b+=1
for x,y in quiet:
    i,j=int(x*SR),int(y*SR); mus[i:j]*=np.exp(-np.arange(len(mus[i:j]))/SR/.03)
v=np.zeros(N)
for at,a in VO: a=np.interp(np.arange(len(a)*2)/2,np.arange(len(a)),a); add(v,a,at)
v=hp(v,90); e=np.sqrt(np.convolve(v**2,np.ones(960)/960,'same')); v=v*np.minimum(1,(.16/np.maximum(e,1e-4))**.45)*1.35   # a soft compressor, like a headset mic
r=np.zeros(N)
for d,g in ((.009,.10),(.017,.07),(.026,.05)): k=int(d*SR); r[k:]+=v[:-k]*g   # a small room
v=v+lp(r,3500)+norm(lp(rng.standard_normal(N),2500))*.003
e=np.convolve(np.abs(v),np.ones(4800)/4800,'same'); duck=1-.45*np.clip(e/.08,0,1)
mix=(v*.95+norm(mus)*.20*duck+fx*.45*(1-.3*np.clip(e/.08,0,1)))*np.minimum((TOT-np.arange(N)/SR)/.3,1)
M=np.tanh(mix*1.1)*.9; o=wave.open(OUT+'.wav','wb');o.setnchannels(2);o.setsampwidth(2);o.setframerate(SR);o.writeframes((np.stack([M,M],1)*32000).astype(np.int16).tobytes());o.close()
def seg(a):
    i,(s,e)=a; f0=math.ceil(s[0]*FPS-1e-6); f1=math.ceil(e*FPS-1e-6); fz=s[2]<0
    p=subprocess.Popen(['ffmpeg','-v','error','-ss',f'{abs(s[2]):.3f}','-i',path(s[1]),'-f','rawvideo','-pix_fmt','rgb24','-'],stdout=subprocess.PIPE)
    o=f'{OUT}.{i:02d}.mkv'; enc=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r','30','-i','-','-c:v','libx264','-preset','ultrafast','-qp','10',o],stdin=subprocess.PIPE)
    last=None
    for f in range(f0,f1):
        if last is None or not fz:
            b=p.stdout.read(W*H*3)
            if len(b)==W*H*3: last=b
            elif f<f1-1: print('short',s[1],s[2],f-f0,f1-f0)
        enc.stdin.write(over(frame(last,s,f/FPS),f/FPS).tobytes())
    p.kill(); enc.stdin.close(); enc.wait(); return o
from multiprocessing import Pool
with Pool(int(os.environ.get('J','3'))) as p: L=p.map(seg,list(enumerate(SEG)),1)
open(OUT+'.txt','w').write(''.join(f"file '{x}'\n" for x in L))
subprocess.run(['ffmpeg','-v','error','-y','-f','concat','-safe','0','-i',OUT+'.txt','-i',OUT+'.wav','-map','0:v','-map','1:a','-c:v','libx264','-preset','medium','-crf','18','-maxrate','14M','-bufsize','20M','-pix_fmt','yuv420p','-af','loudnorm=I=-14:TP=-1.5','-ar','48000','-c:a','aac','-b:a','192k','-movflags','+faststart',OUT],check=True)
for x in L+[OUT+'.txt',OUT+'.wav']: os.remove(x)
print('done',OUT,round(TOT,2))
