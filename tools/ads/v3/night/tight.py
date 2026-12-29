# tight.py <in.wav> <out.wav> <longest pause, s>: shortens silences inside a reading, never the words
import sys,numpy as np,soundfile as sf
x,sr=sf.read(sys.argv[1]); cap=float(sys.argv[3]); h=int(sr*.01); e=np.array([np.sqrt((x[i:i+h]**2).mean()) for i in range(0,len(x)-h,h)]); q=e<max(.004,e.max()*.022)
o=[];i=0;cut=0
while i<len(q):
    j=i
    while j<len(q) and q[j]==q[i]: j+=1
    a,b=i*h,(j*h if j<len(q) else len(x)); n=j-i
    if q[i] and n*.01>cap and i>0 and j<len(q):
        k=int(cap/2*sr); p,r=x[a:a+k].copy(),x[b-k:b].copy(); f=int(.01*sr); p[-f:]*=np.linspace(1,0,f); r[:f]*=np.linspace(0,1,f); o+=[p,r]; cut+=n*.01-cap
    else: o.append(x[a:b])
    i=j
y=np.concatenate(o); sf.write(sys.argv[2],y,sr); print(sys.argv[1],round(len(x)/sr,2),"->",round(len(y)/sr,2))
