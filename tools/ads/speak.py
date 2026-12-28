# speak.py [story ...]: makes the narrator's lines (Kokoro, voice af_heart) and reports lines that are too long for their place
import sys,subprocess,glob,os,re,wave,concurrent.futures as cf
VOICE=os.environ.get("ADS_VOICE","D:/FairyCraft/voice"); W=os.environ.get("ADS_WORK","D:/FairyCraft/workshop")+"/"; HERE=os.path.dirname(os.path.abspath(__file__))+"/"; B=glob.glob(VOICE+"/program/*/bin/sherpa-onnx-offline-tts.exe")[0]; M=VOICE+"/model/kokoro-multi-lang-v1_0/"; F=os.environ.get("ADS_FFMPEG","ffmpeg")
os.makedirs(W+"voices",exist_ok=True); SID=3; PACE=0.9
CHAIN="silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.02,areverse,silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.06,areverse,aresample=48000:filter_size=64:phase_shift=12,highpass=f=85,equalizer=f=250:t=q:w=1:g=-2,equalizer=f=3500:t=q:w=0.9:g=2.5,equalizer=f=9500:t=q:w=0.8:g=2,acompressor=threshold=-22dB:ratio=3:attack=4:release=90:makeup=2"
def make(n,i,text,pace=PACE):
    raw=W+f"voices/{n}-{i}.raw.wav"; out=W+f"voices/{n}-{i}.wav"; key=W+f"voices/{n}-{i}.key"; k=f"{SID} {pace} {text}"
    if not(os.path.exists(out) and os.path.exists(key) and open(key).read()==k):
        r=subprocess.run([B,f"--kokoro-model={M}model.onnx",f"--kokoro-voices={M}voices.bin",f"--kokoro-tokens={M}tokens.txt",f"--kokoro-data-dir={M}espeak-ng-data",f"--kokoro-lexicon={M}lexicon-us-en.txt","--num-threads=2",f"--sid={SID}",f"--kokoro-length-scale={pace}",f"--output-filename={raw}",text],capture_output=True,text=True,creationflags=0x4000)
        assert os.path.exists(raw),r.stderr[-400:]
        subprocess.run([F,"-hide_banner","-loglevel","error","-y","-i",raw,"-af",CHAIN,"-ac","1","-c:a","pcm_s16le",out],check=True); open(key,"w").write(k); os.remove(raw)
    with wave.open(out) as w: return w.getnframes()/w.getframerate()
def story(f):
    n=os.path.basename(f)[:-4]; at=0; L=[]; i=0
    for l in open(f,encoding="utf-8").read().splitlines():
        if not l.strip() or l[0] in "@#": continue
        p=[x.strip() for x in l.split("|")]+[""]*3; L.append((i,at,p[3])); at+=float(p[0].split()[2]); i+=1
    return n,L,at
if __name__=="__main__":
    fs=[f for f in sorted(glob.glob(HERE+"stories/*.txt")) if len(sys.argv)<2 or any(a in f for a in sys.argv[1:])]
    with cf.ThreadPoolExecutor(3) as ex:
        S=[story(f) for f in fs]; D={(n,i):ex.submit(make,n,i,t) for n,L,_ in S for i,_,t in L if t}
        for n,L,total in S:
            end=0; bad=[]
            for i,at,t in L:
                if not t: continue
                s=max(at+.08,end+.06); d=D[n,i].result()
                if s-at>.3: bad.append(f"{i} late {s-at-.08:.2f}s '{t}'")
                end=s+d
            print(n,f"{total:.1f}s voice ends {end:.1f}",("; ".join(bad) or "fits"))
