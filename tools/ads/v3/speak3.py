# speak3.py <story>: the excited narrator (Kokoro, am_fenrir, pace 1.2) for every "> gap | line"; words marked *like this* are stressed
import sys,subprocess,glob,os,re,concurrent.futures as cf
W="D:/FairyCraft/workshop/"; B=glob.glob("D:/FairyCraft/voice/program/*/bin/sherpa-onnx-offline-tts.exe")[0]; M="D:/FairyCraft/voice/model/kokoro-multi-lang-v1_0/"; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; J="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java.exe"
CHAIN="aresample=48000:filter_size=64:phase_shift=12,highpass=f=80,equalizer=f=240:t=q:w=1:g=-1.5,equalizer=f=3400:t=q:w=0.9:g=2.5,equalizer=f=9500:t=q:w=0.8:g=1.5,acompressor=threshold=-20dB:ratio=3:attack=4:release=90:makeup=2"
def make(n,i,t,pace):
    b=W+f"voices3/{n}-{i}"; k=f"3 {pace} {t}"
    if os.path.exists(b+".key") and open(b+".key",encoding="utf-8").read()==k: return
    r=subprocess.run([B,f"--kokoro-model={M}model.onnx",f"--kokoro-voices={M}voices.bin",f"--kokoro-tokens={M}tokens.txt",f"--kokoro-data-dir={M}espeak-ng-data",f"--kokoro-lexicon={M}lexicon-us-en.txt","--num-threads=2","--sid=14",f"--kokoro-length-scale={pace}",f"--output-filename={b}.raw.wav",t.replace("*","")],capture_output=True,text=True,creationflags=0x4000)
    assert os.path.exists(b+".raw.wav"),r.stderr[-400:]
    subprocess.run([J,"-cp",W+"edit3/bin","Hype",b+".raw.wav",b+".h.wav",t],check=True); os.replace(b+".h.words",b+".words")
    subprocess.run([F,"-hide_banner","-loglevel","error","-y","-i",b+".h.wav","-af",CHAIN,"-ac","1","-c:a","pcm_s16le",b+".wav"],check=True)
    os.remove(b+".raw.wav"); os.remove(b+".h.wav"); open(b+".key","w",encoding="utf-8").write(k)
if __name__=="__main__":
    n=sys.argv[1]; L=[l.split("|",1) for l in open(W+f"stories3/{n}.txt",encoding="utf-8") if l.startswith(">")]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda q:make(n,q[0],q[1][1].strip(),float((q[1][0][1:].split()+["0.833"])[1])),enumerate(L)))
    at=0
    for i,(g,t) in enumerate(L):
        d=(os.path.getsize(W+f"voices3/{n}-{i}.wav")-78)/96000; at+=float(g[1:].split()[0]); print(f"{i:2d} {at:6.2f} {d:5.2f}  {t.strip()}"); at+=d
    print("total",round(at,1))
