"""write(name, header, prefix, L, quiet, pace): one story file for Cut4. L = [(scene, pause before, line with *key* words or None for a beat without words, [shots], [seconds of the beat])]. {sound} takes with a full name in them (x:) aren't prefixed."""
import sys,re
V="D:/FairyCraft/workshop/"
def write(name,header,prefix,L,quiet=True,pace=3.5):
    name+="-quiet" if quiet else ""; o=["@ "+header]; n=0; wait=0
    def shot(s,plus=None):
        head,_,ex=s.partition("|"); head=head.strip()
        if head.startswith("END"):
            clip,inn=(head.split()[1:3]+["x-end","0.1"])[:2] if len(head.split())>2 else ("x-end","0.1"); at=[x for x in head.split() if x[0]=="@"]
            return f"{prefix+clip if clip!='x-end' else clip} {inn} 1 - end {at[0] if at else ''} | end:0"
        w=head.split()
        if plus is not None: w=[x for x in w if x[0] not in "@+"]+[f"+{plus:.2f}"]
        return prefix+" ".join(w)+(" | "+ex if ex else "")
    for row in L:
        sc,gap,t,shots=row[:4]; beat=row[4] if len(row)>4 else 1.7
        if quiet: o.append(f"> {gap:.2f} | {t or '.'} | {len(t.split())/pace+.12*len(re.findall('[,:]',t)) if t else beat:.2f}")
        elif t is None:
            end=float(open(V+f"voices3/{name}-{n-1}.words",encoding="utf-8").read().splitlines()[-1].split("\t")[2])
            for s in shots: m=re.search(r" \+([\d.]+)",s.split("|")[0]); o.append(shot(s,end+gap+(float(m[1]) if m else 0)))
            wait+=gap+beat; continue
        else:
            w=[x for x in open(V+f"voices3/{name}-{n}.words",encoding="utf-8").read().splitlines() if x]; m=t.split()
            if len(w)!=len(m): sys.exit(f"{name} line {n}: {len(w)} spoken, {len(m)} written")
            o.append(f"> {gap+wait:.2f} | {t}"); wait=0
        n+=1; o+=[shot(s) for s in shots]
    open(V+f"stories3/{name}.txt","w",encoding="utf-8").write("\n".join(o)+"\n"); print(name,n,"lines")
B=lambda who,a,b,w=None,t=0: f"bar:{t}:{who}:{a}:{b}"+(f":{w}" if w is not None else "")
H=lambda a,b,w=9: f"hearts:0:{a}:{b}:{w}"
M=lambda a,b,w=0,o=.25: f"mana:0:{a}:{b}:{w}:{o}"
