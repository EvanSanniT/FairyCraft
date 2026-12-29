# mids.py <story> [from to]: seconds in the middle of every shot, or at the given share of each shot
import re,sys
def shots(story):
    end=0; s=[]; silent=False; n=0
    for l in open(f"D:/FairyCraft/workshop/stories3/{story}.txt",encoding="utf-8"):
        if l[0]==">":
            p=[x.strip() for x in l[1:].split("|")]; a=end+float(p[0]); w=p[1].split()
            if len(p)>2:
                d=float(p[2]); wt=[1.6+len(re.sub("[^A-Za-z]","",x))*.55+(3 if re.search(r"[.!?]\*?$",x) else 1.8 if re.search(r"[,:]\*?$",x) else 0) for x in w]; c=[a]
                for x in wt: c.append(c[-1]+x/sum(wt)*d)
            else:
                import wave
                v=wave.open(f"D:/FairyCraft/workshop/voices3/{story}-{n}.wav"); d=v.getnframes()/v.getframerate(); c=[a+float(x.split("\t")[1]) for x in open(f"D:/FairyCraft/workshop/voices3/{story}-{n}.words",encoding="utf-8").read().splitlines() if x]
            n+=1; end=a+d
        elif l[0] not in "@#\n":
            h=l.split("|")[0].split(); at=(c[int(h[5][1:])]-.05 if h[5][0]=="@" else a+float(h[5])) if len(h)>5 else (a-.1 if s else 0); s.append((at,h[0]))
    return [(a,(s[i+1][0] if i+1<len(s) else end+1.1)-a,n) for i,(a,n) in enumerate(s)]
if __name__=="__main__":
    S=shots(sys.argv[1]); k=float(sys.argv[2]) if len(sys.argv)>2 else .6
    if len(sys.argv)>3: S=S[int(sys.argv[3]):int(sys.argv[4])]
    print(",".join(f"{a+d*k:.2f}" for a,d,_ in S)); print(" ".join(f"{i}:{n[4:]}={d:.1f}" for i,(a,d,n) in enumerate(S)),file=sys.stderr)
