# mix.py: makes a voice pack whose slots 0.. are our own blends. In each Kokoro style the first 128 numbers are the sound of the voice, the last 128 how it talks.
import array,sys
M="D:/FairyCraft/voice/model/kokoro-multi-lang-v1_0/voices.bin"; a=array.array("f"); a.frombytes(open(M,"rb").read()); R=510*256; N=len(a)//R; print(N,"voices")
ID=dict(bella=2,heart=3,nicole=6,adam=11,echo=12,eric=13,fenrir=14,liam=15,michael=16,onyx=17,puck=18,fable=25,george=26,lewis=27)
men=[11,12,13,14,15,16,17,18]
def mean(ids,k): return sum(a[i*R+k] for i in ids)/len(ids)
def blend(d,k): return sum(w*a[ID[v]*R+k] for v,w in d.items())
# sound, talk, how much more than the average man's way of talking
P=[("fenrir plain",dict(fenrir=1),dict(fenrir=1),1),
   ("fenrir lively",dict(fenrir=1),dict(fenrir=1),1.5),
   ("fenrir + puck lively",dict(fenrir=.6,puck=.4),dict(fenrir=.5,puck=.5),1.4),
   ("michael + fenrir lively",dict(michael=.6,fenrir=.4),dict(michael=.5,fenrir=.5),1.4),
   ("fenrir talks like bella",dict(fenrir=1),dict(fenrir=.6,bella=.4),1),
   ("michael talks like heart",dict(michael=.7,fenrir=.3),dict(michael=.5,heart=.5),1)]
out=array.array("f",a)
for s,(n,snd,tlk,x) in enumerate(P):
    for r in range(510):
        for c in range(256):
            k=r*256+c
            if c<128: v=blend(snd,k)
            else:
                v=blend(tlk,k)
                if x!=1: m=mean(men,k); v=m+(v-m)*x
            out[s*R+k]=v
open("voices.bin","wb").write(out.tobytes()); open("names.txt","w").write("\n".join(p[0] for p in P))
