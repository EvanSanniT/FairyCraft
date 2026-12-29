# like.py <sample.wav> <reading.wav...>: how close each reading sounds to the sample (0 = same speaker), with pitch, pace and the longest pause
import sys,os; os.environ["HF_HUB_OFFLINE"]="1"; import numpy as np,librosa
def feel(f):
    x,sr=librosa.load(f,sr=16000); m=librosa.feature.mfcc(y=x,sr=sr,n_mfcc=20); e=librosa.feature.rms(y=x)[0]; n=min(m.shape[1],len(e)); on=e[:n]>e.max()*.08; m=m[1:,:n][:,on]
    p=librosa.yin(x,fmin=60,fmax=350,sr=sr); n=min(len(p),len(e)); p=p[:n][e[:n]>e.max()*.15]; q=0;b=0
    for v in e>e.max()*.02: q=0 if v else q+1; b=max(b,q)
    return m.mean(1),m.std(1),np.median(p),np.percentile(p,90)-np.percentile(p,10),len(x)/sr,b*512/sr
a=feel(sys.argv[1]); print(f"sample: pitch {a[2]:.0f} Hz, range {a[3]:.0f}")
for f in sys.argv[2:]:
    b=feel(f); print(os.path.basename(f),f"distance {np.sqrt((((a[0]-b[0])/a[1])**2).mean())+np.abs(np.log(b[1]/a[1])).mean():.3f}, pitch {b[2]:.0f} Hz, range {b[3]:.0f}, {b[4]:.1f} s, longest pause {b[5]:.1f} s")
