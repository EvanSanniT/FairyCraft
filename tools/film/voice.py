import sys,json,re,numpy as np; sys.path.insert(0,'/tmp/tts')
from say import say,save,ph
L=[('hook',"This player wanted to become a Dragon Slayer on my Minecraft server!"),
('rare',"But Dragon Slayer magic is so rare, almost nobody ever finds it."),
('fire',"So he started with basic fire magic,"),
('guild',"joined a guild,"),
('quest',"and took every quest he could find!"),
('boss',"Then he challenged Old Frostback, a giant lord of the wild!"),
('lose',"And he got absolutely destroyed!"),
('need',"He needed real power."),
('train',"So he rode the train across the whole kingdom,"),
('search',"searched every ruin,"),
('dragon',"and deep underground, he finally found a dragon!"),
('teach',"He trained with it for days,"),
('unlock',"and unlocked Fire Dragon Slayer magic!"),
('revenge',"Now it was time for revenge!"),
('fight',"Every single hit was devastating!"),
('final',"And with one final roar, Old Frostback was defeated!"),
('now',"Now he's one of the only Dragon Slayers on the server!"),
('join',"Think you can find the next dragon? Join FairyCraft with the IP on screen!")]
gap={'hook':.12,'rare':.15,'boss':.12,'lose':.55,'need':.1,'dragon':.35,'unlock':.7,'revenge':.2,'fight':.5,'final':.75,'now':.15}
sr=24000; t=.05; out=[]; tr=[]
for k,s in L:
    a=say(s,'am_puck',1.18); e=np.convolve(np.abs(a),np.ones(480)/480,'same'); i=np.where(e>.012)[0]; a=a[max(0,i[0]-300):i[-1]+900]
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
