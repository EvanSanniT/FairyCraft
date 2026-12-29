# join6.py <out.wav> <gap> <pieces...>: trims, levels and joins takes of one voice into a full reading
import sys,numpy as np,soundfile as sf
o=[];ref=None
for f in sys.argv[3:]:
    x,sr=sf.read(f); h=int(sr*.01); e=np.array([np.sqrt((x[i:i+h]**2).mean()) for i in range(0,len(x)-h,h)]); on=np.where(e>.012)[0]; a=max(0,on[0]*h-int(.06*sr)); b=min(len(x),on[-1]*h+int(.18*sr)); x=x[a:b].copy()
    v=np.sqrt((e[e>e.max()*.15]**2).mean()); ref=ref or v; g=ref/v; x*=g; n=int(.02*sr); x[:n]*=np.linspace(0,1,n); m=int(.1*sr); x[-m:]*=np.linspace(1,0,m)
    print(f"{f.split('/')[-1]} {len(x)/sr:.1f} s, level {20*np.log10(v):.1f} dB, changed {20*np.log10(g):+.1f} dB, peak {np.abs(x).max():.2f}"); o+=[x,np.zeros(int(float(sys.argv[2])*sr))]
y=np.concatenate(o[:-1]); y=y*min(1,.97/np.abs(y).max()); sf.write(sys.argv[1],y,sr); print(round(len(y)/sr,1),"s in all")
