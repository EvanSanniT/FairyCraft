"""deliver.py <n01...|es>: puts one finished story in its own folder: both versions, wide and upright, the reading script and the voice on its own."""
import sys,os,shutil,hashlib,subprocess; sys.path.insert(0,"D:/FairyCraft/workshop/games")
from cutlib import *; import readme_script,scripts
V="D:/FairyCraft/workshop/"; A="D:/FairyCraft/ad-videos/"; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"
h=lambda f: hashlib.md5(open(f,"rb").read()).hexdigest()
def put(story,title,L,see,how,voice):
    d=A+title; os.makedirs(d,exist_ok=True)
    for src,name in ((story,"voice 1"),(story+"-quiet","no narration")):
        for sub,kind in (("","4K wide"),("up/","TikTok")):
            a,b=V+f"out4/{sub}{src}.mp4",f"{d}/{title} - {name} - {kind}.mp4"; shutil.copyfile(a,b); assert h(a)==h(b); print(f"{os.path.basename(b)} {os.path.getsize(b)/1e6:.0f} MB")
    readme_script.page(title,story,L,see,how,f"{d}/{title} - script to read.html"); subprocess.run([F,"-v","error","-y","-i",voice,"-c:a","aac","-b:a","192k",f"{d}/Voice 1 - full reading.m4a"],check=True)
if __name__=="__main__":
    for n in sys.argv[1:]:
        if n=="es":
            import cuts15; see=["The empty arena, then the title","Wolves come out of the dark gate and knock him down","A stone golem swings, and he answers with one huge blade","A harpy, an ogre, a weretiger and a demon, one after another","The same arena with every seat full, and a wyvern drops in","He waits, then two black wings bring it down. CHAMPION","The town festival","The empty arena in the morning, then the logo and address"]
            how=["Slow and quiet. Let \"full\" ring out.","Quicker. A small wince on \"flat\".","Steady.","Count it out, then stop after \"breath\".","Let it grow.","Say nothing here.","Warm, like you were there.","Straight to one person."]; put("s15-empty-seats","Empty Seats",cuts15.L,see,how,"D:/FairyCraft/voice2/games/full.wav"); continue
        import notes; E={}
        def ed(k,name,header,scenes,rows): E[k]=(name,header,scenes,rows)
        exec(open(V+"games/edits.py",encoding="utf-8").read()); k=next(x for x in scripts.T if x.startswith(n)); a=[l.split(" ~ ") for l in notes.N[n].splitlines()]
        put(k,E[n][0],E[n][3],[x[0] for x in a],[x[1] for x in a],f"D:/FairyCraft/voice2/night/{k}.wav")
