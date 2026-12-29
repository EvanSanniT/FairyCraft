# pick.py <story...>: hears every take, scores it on the right words, the same voice and a natural pace, and joins the best ones into voices3 (lines and word times)
import sys,os,re,glob,subprocess,difflib,shutil,json; sys.argv,A=["x","test/a-friend-1.wav"],sys.argv[1:]
import io,contextlib
with contextlib.redirect_stdout(io.StringIO()): exec(open("like.py",encoding="utf-8").read())
import numpy as np
sys.path.insert(0,"D:/FairyCraft/workshop/games"); import scripts
from concurrent.futures import ThreadPoolExecutor as TP
norm=lambda t: re.findall(r"[a-z']+",t.lower())
def score(f,text):
    b=feel(f); d=float(np.sqrt((((a[0]-b[0])/a[1])**2).mean())+np.abs(np.log(b[1]/a[1])).mean()); w,h=norm(text),norm(HEARD.get(os.path.basename(f),"")); wrong=1-difflib.SequenceMatcher(None,w,h).ratio(); pace=len(w)/b[4]
    return d+wrong*1.3+max(0,2.5-pace)*.35+max(0,pace-4)*.35+max(0,b[5]-1.0)*.2, d,wrong,pace,b[5]
def hear(st):
    os.makedirs("test/c/h",exist_ok=True)
    for f in glob.glob(f"night/w/{st}-*.wav"): shutil.copy(f,"test/c/h/")
    o=subprocess.run(["powershell","-NoProfile","-ExecutionPolicy","Bypass","-File","D:/FairyCraft/voice2/test/c/hear.ps1",st+"-*.wav"],capture_output=True,text=True).stdout
    for f in glob.glob(f"test/c/h/{st}-*.wav"): os.remove(f)
    return dict(l.split(": ",1) for l in o.splitlines() if ": " in l)
HEARD={}
with TP(5) as p:
    for h in p.map(hear,A): HEARD.update(h)
P=sys.executable; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"
for st in A:
    paras=[" ".join(re.sub(r"\| ?"," ",x).split()) for x in scripts.T[st].split("\n\n")]; best=[]
    for i,t in enumerate(paras):
        r=sorted((score(f,t),f) for f in glob.glob(f"night/w/{st}-{i}-*.wav")); s,f=r[0]; best.append(f); print(f"{os.path.basename(f)} score {s[0]:.2f}: voice {s[1]:.2f}, wrong {s[2]:.0%}, {s[3]:.1f} w/s, pause {s[4]:.1f}"+("   <-- LISTEN: "+HEARD.get(os.path.basename(f),"") if s[1]>.5 or s[2]>.35 else ""))
    with open(f"night/heard-{st}.txt","w",encoding="utf-8") as g:    # what was heard in each chosen take, next to what it should say
        for t,f in zip(paras,best): g.write(f"{os.path.basename(f)}\n  text:  {t}\n  heard: {HEARD.get(os.path.basename(f),'')}\n")
    q=[]
    for f in best: o=f.replace("night/w","night/t"); os.makedirs("night/t",exist_ok=True); subprocess.run([P,"tight.py",f,o,".36"],check=True,capture_output=True); q.append(o)
    subprocess.run([P,"join6.py",f"night/{st}-0.wav",".34",*q],check=True,capture_output=True); subprocess.run([F,"-v","error","-y","-i",f"night/{st}-0.wav","-af","atempo=1.05",f"night/{st}.wav"],check=True)
    open(f"D:/FairyCraft/workshop/voice4/{st}.txt","w",encoding="utf-8").write("\n".join(s.strip() for x in scripts.T[st].split("\n\n") for s in x.split("|"))+"\n")
    r=subprocess.run(["py","speak5.py",f"D:/FairyCraft/voice2/night/{st}.wav",st,st+".txt"],cwd="D:/FairyCraft/workshop",capture_output=True,text=True); n=len(open(f"D:/FairyCraft/workshop/voice4/{st}.txt",encoding="utf-8").readlines()); import soundfile as sf
    print(st,"OK" if r.returncode==0 else "FAILED "+r.stderr[-300:],n,"lines,",round(sf.info(f"night/{st}.wav").duration,1),"s\n",flush=True)
