# original music + sound effects, all synthesised; mixes with the narrator
import json,wave,numpy as np
SR=48000; rng=np.random.default_rng(7)
V=json.load(open('/tmp/ed/voice.json')); S={x['id']:x['start'] for x in V}; E={x['id']:x['end'] for x in V}
END=E['join']+.75; N=int(END*SR)
def T(d): return np.arange(int(d*SR))/SR
def lp(x,f):   # fft lowpass, soft
    X=np.fft.rfft(x); q=np.fft.rfftfreq(len(x),1/SR); return np.fft.irfft(X/(1+(q/f)**4),len(x))
def hp(x,f): return x-lp(x,f)
def noise(d): return rng.standard_normal(int(d*SR))
def env(t,a,d): return np.minimum(t/a,1)*np.exp(-np.maximum(t-a,0)/d)
def sweep(f0,f1,d,k=1): t=T(d); f=f1+(f0-f1)*np.exp(-t*k); return np.sin(2*np.pi*np.cumsum(f)/SR)
def norm(x,g=1): return x/max(1e-9,np.abs(x).max())*g
def add(b,x,t,g=1):
    i=int(t*SR)
    if i<0: x=x[-i:]; i=0
    n=min(len(x),len(b)-i)
    if n>0: b[i:i+n]+=x[:n]*g
def midi(m): return 440*2**((m-69)/12)
# ---- sfx
def whoosh(d=.45,up=True):
    t=T(d); n=noise(d); a=lp(n,900); b=hp(lp(n,5000),900); m=np.sin(np.pi*t/d)**2; k=t/d if up else 1-t/d
    return norm((a*(1-k)+b*k)*m)
def pop(): t=T(.12); return norm(sweep(900,420,.12,40)*np.exp(-t/.03))
def tick(): t=T(.05); return norm(np.sin(2*np.pi*1900*t)*np.exp(-t/.008)+.3*noise(.05)*np.exp(-t/.004))
def ding(ms=(88,95),d=.7): t=T(d); return norm(sum(np.sin(2*np.pi*midi(m)*t)*np.exp(-t/(.22-.04*i)) for i,m in enumerate(ms)))
def levelup(): 
    b=np.zeros(int(1.1*SR))
    for i,m in enumerate((72,76,79,84)): add(b,ding((m,m+12),.6),i*.07,.7)
    return norm(b)
def boom(d=1.1): t=T(d); return norm(np.tanh(2.2*sweep(130,34,d,9)*np.exp(-t/.33))+.55*lp(noise(d),1100)*np.exp(-t/.16))
def hit(): t=T(.32); return norm(np.tanh(3*sweep(260,60,.32,30)*np.exp(-t/.07))+.8*hp(lp(noise(.32),3800),300)*np.exp(-t/.045))
def fire(d=1.0): 
    t=T(d); n=lp(noise(d),1500); k=int(d/.02)+3; cr=np.interp(t,np.arange(k)*.02,rng.random(k)); return norm(n*(.5+.8*cr)*np.minimum(t/.06,1)*np.minimum((d-t)/.35,1))
def roar(d=1.5):
    t=T(d); f=78*(1+.35*np.exp(-t*2))+9*np.sin(2*np.pi*23*t)+5*np.sin(2*np.pi*5*t); p=np.cumsum(f)/SR
    s=sum(np.sin(2*np.pi*k*p)/k**.7 for k in range(1,18)); g=lp(noise(d),1400)*3
    x=lp(np.tanh(1.4*s)+.35*g*(.5+.5*np.sin(2*np.pi*31*t)),1500); return norm(x*np.minimum(t/.09,1)*np.minimum((d-t)/.55,1))
def riser(d=1.2): t=T(d); return norm((hp(lp(noise(d),7000),700)*.5+sweep(200,200,d)*0+np.sin(2*np.pi*np.cumsum(180*2**(t/d*2.2))/SR)*.5)*(t/d)**2)
def sad(): 
    b=np.zeros(int(1.4*SR))
    for i,m in enumerate((67,63,60)): t=T(.6); add(b,lp(np.sign(np.sin(2*np.pi*midi(m-12)*t))*np.exp(-t/.2),1200),i*.17)
    return norm(b)
def train(): 
    b=np.zeros(int(1.9*SR)); t=T(.75)
    w=sum(np.sin(2*np.pi*f*t+.4*np.sin(2*np.pi*5*t)) for f in (370,466,554))*np.minimum(t/.05,1)*np.minimum((.75-t)/.2,1)
    add(b,w,0.05,.16)
    for i in range(12): c=hit()[:int(.09*SR)]*np.linspace(1,0,int(.09*SR)); add(b,c,i*.155+(i%2)*.05,.5)
    return norm(b)
# ---- music: 150 bpm, D minor, folk-rock feel, original tune
bpm=150; q=60/bpm
def saw(f,d,det=.004): t=T(d); return sum(2*((f*(1+k*det)*t)%1)-1 for k in (-1,0,1))/3
def pad(ms,d): t=T(d); return lp(sum(saw(midi(m),d) for m in ms),1300)*np.minimum(t/.05,1)*np.minimum((d-t)/.08,1)/len(ms)
def pluck(m,d=.5): t=T(d); f=midi(m); return (np.sin(2*np.pi*f*t)+.5*np.sin(4*np.pi*f*t)*np.exp(-t/.08)+.3*np.sin(6*np.pi*f*t)*np.exp(-t/.05))*np.exp(-t/.16)
def flute(m,d): t=T(d); f=midi(m)*(1+.005*np.sin(2*np.pi*5.5*t)*np.minimum(t/.2,1)); p=np.cumsum(f)/SR; return (np.sin(2*np.pi*p)+.28*np.sin(4*np.pi*p)+.1*np.sin(6*np.pi*p)+.03*noise(d))*np.minimum(t/.03,1)*np.minimum((d-t)/.05,1)
kick=norm(sweep(170,46,.28,28)*np.exp(-T(.28)/.09)); 
snare=norm(hp(lp(noise(.2),7000),900)*np.exp(-T(.2)/.05)+.5*np.sin(2*np.pi*190*T(.2))*np.exp(-T(.2)/.04)); hat=norm(hp(noise(.05),7000)*np.exp(-T(.05)/.012))
CH=[(50,(62,65,69)),(46,(58,62,65)),(48,(60,64,67)),(45,(57,60,64)),(50,(62,65,69)),(46,(58,62,65)),(53,(60,65,69)),(48,(60,64,67))]
TUNE=[(74,1),(77,.5),(76,.5),(74,1),(69,1),(70,1),(74,.5),(72,.5),(70,2),(72,1),(76,.5),(74,.5),(72,1),(67,1),(69,1.5),(72,.5),(76,2),
 (74,1),(77,.5),(79,.5),(81,1),(77,1),(82,1),(81,.5),(79,.5),(77,2),(77,.5),(79,.5),(81,1),(77,1),(81,1),(79,1.5),(76,.5),(72,2)]
drums=np.zeros(N);mus=np.zeros(N)
quiet=[(S['lose']+.55,S['train']-.02)]       # everything stops after the defeat
light=[(S['train']-.02,S['dragon'])]
hot=[(S['revenge'],E['final'])]
inr=lambda t,r:any(a<=t<b for a,b in r)
nb=int(END/q)+1
for b in range(nb):
    t=b*q; bar=(b//4)%8; root,ch=CH[bar]
    if b%4==0 and not inr(t,quiet): add(mus,pad(ch,4*q),t,.30)
    if inr(t,quiet): continue
    lt=inr(t,light)
    if not lt:
        add(drums,kick,t,.9 if b%2==0 else .0); add(drums,kick,t+q*.5,.5 if b%4==2 else 0)
        if b%2==1: add(drums,snare,t,.55)
        for h in range(2): add(drums,hat,t+h*q/2,.22)
        if inr(t,hot): add(drums,kick,t+q*.75,.5); add(drums,hat,t+q*.25,.16); add(drums,hat,t+q*.75,.16)
    elif b%2==0: add(drums,kick,t,.4)
    for h in range(2):
        d=q*.46; x=lp(saw(midi(root-12),d),420)*np.minimum((d-T(d))/.03,1); add(mus,x,t+h*q/2,.55 if not lt else .28)
    for h,k in enumerate((0,1,2,1)): add(mus,pluck(ch[k]+12),t+h*q/4,.10)
t=0;i=0
while t<END:
    m,d=TUNE[i%len(TUNE)]; d*=q
    if not inr(t,quiet): add(mus,flute(m,d),t,.13); 
    if inr(t,hot): add(mus,lp(saw(midi(m-12),d),2600)*np.minimum((d-T(d))/.04,1),t,.14)
    t+=d;i+=1
fx=np.zeros(N)
CUES=json.load(open('/tmp/ed/cues.json')) if __import__('os').path.exists('/tmp/ed/cues.json') else []
FX=dict(whoosh=whoosh,pop=pop,tick=tick,ding=ding,levelup=levelup,boom=boom,hit=hit,fire=fire,roar=roar,riser=riser,sad=sad,train=train)
for n,at,g in CUES: add(fx,FX[n](),at,g)
w=wave.open('/tmp/ed/voice.wav'); v=np.frombuffer(w.readframes(w.getnframes()),np.int16)/32768.; v=np.interp(np.arange(int(len(v)*2))/2,np.arange(len(v)),v)[:N]; v=np.pad(v,(0,N-len(v)))
v=hp(v,85); v=np.tanh(1.5*v)/np.tanh(1.5)
e=np.convolve(np.abs(v),np.ones(4800)/4800,'same'); duck=1-.45*np.clip(e/.08,0,1)
mus=norm(mus)*.33+norm(drums)*.30
f=np.minimum((END-np.arange(N)/SR)/.5,1)
mix=(v*.95+(mus*duck)*.62+fx*.42*(1-.25*np.clip(e/.08,0,1)))*f
echo=np.zeros(N); 
for d,g in ((.031,.10),(.047,.07),(.071,.05)): k=int(d*SR); echo[k:]+=(mus*.6+fx*.4)[:-k]*g
L=np.tanh(mix+echo)*.92; k=int(.011*SR); R=np.tanh(mix+np.pad(echo,(k,0))[:N])*.92
o=wave.open('/tmp/ed/mix.wav','wb');o.setnchannels(2);o.setsampwidth(2);o.setframerate(SR);o.writeframes((np.stack([L,R],1)*32000).astype(np.int16).tobytes());o.close(); print('mix',END,np.sqrt((L**2).mean()))
