"""The edits of the overnight stories: py cutsn.py <n01...|all>. Writes the voice version (if the voice is there) and the quiet one."""
import sys,os; sys.path.insert(0,"D:/FairyCraft/workshop/games"); from cutlib import *
import scripts
E={}
def ed(n,name,header,scenes,rows): E[n]=(name,header,scenes,rows)
def lines(n):
    """The script's scenes, one after the other, with whether a new paragraph starts there."""
    out=[]
    k=next(k for k in scripts.T if k.startswith(n))
    for p in scripts.T[k].split("\n\n"):
        for i,s in enumerate(p.split("|")): out.append((s.strip(),i==0))
    return k,out
if __name__=="__main__":
    exec(open("D:/FairyCraft/workshop/games/edits.py",encoding="utf-8").read())
    for n in (sorted(E) if sys.argv[1]=="all" else sys.argv[1:]):
        k,ls=lines(n); name,header,scenes,rows=E[n]; L=[]; i=0
        for sc,gap,bold,shots,*beat in rows:
            if bold is None: L.append((sc,gap,None,shots,*beat)); continue
            t,first=ls[i]; i+=1
            for b in [x.rstrip('.,?!') for x in bold.split()]: 
                m=re.search(r"(?<![\w*])"+re.escape(b)+r"(?=[\s.,?!;:]|$)([.,?!;:]*)",t); assert m,(n,b,t); t=t[:m.start()]+"*"+b+m[1]+"*"+t[m.end():]
            L.append((sc,gap,t,shots))
        assert i==len(ls),(n,i,len(ls)); write(k,header,n+"-",L,True)
        if os.path.exists(V+f"voices3/{k}-{i-1}.words"): write(k,header,n+"-",L,False)
