"voice: several takes of each line from two blended voices, keep the liveliest; no pitch effects, only a small overall lift"
import sys,numpy as np; sys.path.insert(0,'/tmp/tts')
import say as K, pyworld as pw
SR=24000; VD='/tmp/tts/x_kokoro-js-1.2.1/package/voices/'
vec=lambda n:np.fromfile(f'{VD}{n}.bin',dtype=np.float32).reshape(-1,1,256)
P,F=vec('am_puck'),vec('am_fenrir'); IN=[i.name for i in K.S.get_inputs()]
def raw(t,mix,sp):
    ids=[K.V[c] for c in K.ph(t) if c in K.V]; st=(P*mix+F*(1-mix))[len(ids)]
    return K.S.run(None,{IN[0]:np.array([[0]+ids+[0]],dtype=np.int64),IN[1]:st,IN[2]:np.array([sp],dtype=np.float32)})[0].ravel()
def trim(a):
    e=np.convolve(np.abs(a),np.ones(480)/480,'same'); i=np.where(e>.012)[0]; return a[max(0,i[0]-300):i[-1]+900]
def sd(a):
    f,t=pw.dio(np.asarray(a,np.float64),SR,f0_floor=65,f0_ceil=500); f=pw.stonemask(np.asarray(a,np.float64),f,t,SR); v=f[f>0]; m=np.median(v)
    c=np.clip(12*np.log2(v/m),-12,14); return m,np.std(c)
LIFT=1.09
def line(t,sp=1.0):
    best=None
    for mix in (.7,.45):
        for k in (.94,1.02):
            a=trim(raw(t,mix,sp*k/LIFT)); m,s=sd(a)
            if best is None or s>best[0]: best=(s,mix,k,m,a)
    s,mix,k,m,a=best; n=int(len(a)/LIFT); a=np.interp(np.arange(n)*LIFT,np.arange(len(a)),a)
    print(f'{t[:44]:46s} mix {mix} x{k} {m*LIFT:.0f} Hz sd {s:.1f} {n/SR:.2f}s',flush=True); return a/np.abs(a).max()*.9
