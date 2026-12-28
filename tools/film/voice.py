import sys,json,re,numpy as np; sys.path.insert(0,'/tmp/tts')
from say import say,save,ph
L=[('hook',"This player wanted to become a Dragon Slayer on my Minecraft server!"),
('rare',"But Dragon Slayer magic is so rare, almost nobody EVER finds it!"),
('fire',"So he started with basic fire magic!"),
('guild',"Joined a guild!"),
('quest',"And took EVERY quest he could find!"),
('boss',"Then he challenged Old Frostback, a giant lord of the wild!"),
('lose',"And he got absolutely destroyed!"),
('need',"He needed REAL power!"),
('train',"So he rode the train across the whole kingdom!"),
('search',"Searched every ruin!"),
('dragon',"And deep underground, he finally found a dragon!"),
('teach',"He trained with it for DAYS!"),
('unlock',"And unlocked Fire Dragon Slayer magic!"),
('revenge',"Now it was time for revenge!"),
('fight',"Every single hit was devastating!"),
('final',"And with one final roar, Old Frostback was defeated!"),
('now',"Now he's one of the only Dragon Slayers on the server!"),
('join',"Think you can find the next dragon? Join FairyCraft with the IP on screen!")]
import pyworld as pw
def gs(b,s): k=np.exp(-.5*(np.arange(-4*s,4*s+1)/s)**2); return np.convolve(b,k/k.sum(),"same")
KEY='Dragon Slayer rare EVER EVERY giant absolutely destroyed REAL whole dragon DAYS unlocked revenge devastating final defeated only FairyCraft next fire guild'.split()
def hype(a,s):
    "an excited read: wider and higher melody, a jump on the key words, a lift at the end"
    x=np.asarray(a,np.float64); f,t=pw.harvest(x,24000,f0_floor=65,f0_ceil=600); f=pw.stonemask(x,f,t,24000); sp=pw.cheaptrick(x,f,t,24000); ap=pw.d4c(x,f,t,24000)
    v=f>0; med=np.median(f[v]); st=12*np.log2(np.where(v,f,med)/med)
    ws=s.split(); n=np.array([len(re.sub(r"[ˈˌː\\s]","",ph(w)))+.9 for w in ws]); c=np.cumsum(np.r_[0,n])/n.sum()*len(f); b=np.zeros(len(f))
    for i,w in enumerate(ws):
        if w.strip(',.!?') in KEY: b[int(c[i]):int(c[i+1])]=1
    b=gs(b,9); up=np.linspace(0,1,len(f))**3
    st=np.clip(st*1.3+2.6*b+1.2*up,-9,15); g=np.where(v,168*2**(st/12),0)
    k=1.05; fr=np.arange(sp.shape[1]); sp=np.stack([np.interp(fr/k,fr,r) for r in sp])*(1+.9*b[:,None])   # a little brighter, key words louder
    return pw.synthesize(g,np.ascontiguousarray(sp),ap,24000)
gap={'hook':.12,'rare':.15,'boss':.12,'lose':.55,'need':.1,'dragon':.35,'unlock':.7,'revenge':.2,'fight':.5,'final':.75,'now':.15}
sr=24000; t=.05; out=[]; tr=[]
for k,s in L:
    a=hype(say(s.replace('EVER','ever').replace('REAL','real').replace('DAYS','days').replace('EVERY','every').replace('everY','every'),'am_fenrir',1.2),s); e=np.convolve(np.abs(a),np.ones(480)/480,'same'); i=np.where(e>.012)[0]; a=a[max(0,i[0]-300):i[-1]+900]
    a=a/np.abs(a).max()*.9
    d=len(a)/sr; ws=s.split(); w=[]
    for x in ws:
        n=len(re.sub(r"[ˈˌː\s]","",ph(x)))+.9
        if x[-1] in ',.': n+=2.2
        if x[-1] in '?': n+=5
        w.append(n)
    c=np.cumsum([0]+w)/sum(w)*(d-.03)
    tr.append(dict(id=k,start=round(t,3),end=round(t+d,3),words=[[x,round(t+c[j],3),round(t+c[j+1],3)] for j,x in enumerate(ws)]))
    out.append((int(t*sr),a)); t+=d+gap.get(k,.06)
buf=np.zeros(int((t+.8)*sr))
for i,a in out: buf[i:i+len(a)]+=a
save(buf,'/tmp/ed/voice.wav'); json.dump(tr,open('/tmp/ed/voice.json','w'),indent=0)
for x in tr: print(x['id'],x['start'],x['end'])
print(t)
