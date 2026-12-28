# speak4.py <story> <slot> [tag]: whole passages in one breath, no pitch bending. Lines in voice4/<story>.txt, a blank line between passages, pace first.
import sys,subprocess,glob,os,re,concurrent.futures as cf
W="D:/FairyCraft/workshop/"; B=glob.glob("D:/FairyCraft/voice/program/*/bin/sherpa-onnx-offline-tts.exe")[0]; M="D:/FairyCraft/voice/model/kokoro-multi-lang-v1_0/"; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"; J="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot/bin/java.exe"
CHAIN="aresample=48000:filter_size=64:phase_shift=12,highpass=f=70,acompressor=threshold=-18dB:ratio=2:attack=12:release=160:makeup=1.3"
story,sid=sys.argv[1],sys.argv[2]; tag=sys.argv[3] if len(sys.argv)>3 else ""; O=W+f"voices3/{story}{tag}-"
P=[]; no=0
for b in re.split(r"\n\s*\n",open(W+f"voice4/{story}.txt",encoding="utf-8").read().replace("\r","").strip()):
    l=[x for x in b.split("\n") if not x.startswith("#")]; P.append((no,float(l[0]),l[1:])); no+=len(l)-1
def make(p):
    n,pace,L=p; w=W+f"voice4/{story}{tag}-p{n}"; open(w+".txt","w",encoding="utf-8").write("\n".join(L))
    r=subprocess.run([B,f"--kokoro-model={M}model.onnx",f"--kokoro-voices={W}voice4/voices.bin",f"--kokoro-tokens={M}tokens.txt",f"--kokoro-data-dir={M}espeak-ng-data",f"--kokoro-lexicon={M}lexicon-us-en.txt","--num-threads=3","--tts-max-num-sentences=20",f"--sid={sid}",f"--kokoro-length-scale={pace}",f"--output-filename={w}.wav"," ".join(L)],capture_output=True,text=True,creationflags=0x4000)
    assert r.returncode==0,r.stderr[-600:]
    t=subprocess.run([J,"-cp",W+"edit3/bin","Align",w+".wav",w+".txt",O,str(n)],capture_output=True,text=True); assert t.returncode==0,t.stderr
    for i in range(n,n+len(L)): subprocess.run([F,"-hide_banner","-loglevel","error","-y","-i",f"{O}{i}.raw.wav","-af",CHAIN,"-ac","1","-c:a","pcm_s16le",f"{O}{i}.wav"],check=True); os.remove(f"{O}{i}.raw.wav")
    return t.stdout
with cf.ThreadPoolExecutor(3) as ex:
    for t in ex.map(make,P): print(t,end="")
