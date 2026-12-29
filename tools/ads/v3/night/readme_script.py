"""page(title, story, L, SEE, HOW, out): the script to read over the version without a voice, with the second every line starts and ends."""
import html,re
V="D:/FairyCraft/workshop/"
CSS=re.search(r"<style>(.*?)</style>",open(V+"story12/storm_script.py",encoding="utf-8").read(),re.S)[1]
def page(title,story,L,SEE,HOW,out):
    q=[l for l in open(V+f"stories3/{story}-quiet.txt",encoding="utf-8").read().splitlines() if l.startswith(">")]; assert len(q)==len(L)==len(SEE)==len(HOW),(title,len(q),len(L),len(SEE),len(HOW))
    f=lambda t:f"{int(t//60)}:{t%60:04.1f}"; end=0; rows=[]
    for i,l in enumerate(q):
        gap,t,d=[x.strip() for x in l[1:].split("|")]; a=end+float(gap); end=a+float(d); sc=L[i][0]
        t="" if t=="." else re.sub(r"\*([^*]+)\*",r"<b>\1</b>",html.escape(t,quote=False)).replace("</b> <b>"," ")
        rows.append((sc if i==0 or L[i-1][0]!=sc else "",a,end,t,SEE[i],HOW[i]))
    total=end+1.1
    o=[f'<!DOCTYPE html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}: script to read</title><style>{CSS}</style>',f"<h1>{title}: script to read</h1><p>Read this over the version without a voice. The video is {f(total)} long. The times show when each line starts and when you need to be done with it.</p>","""<h2>Before you record</h2><ul><li>Read it out loud twice first, without the video. Change any word that doesn't sound like you.</li><li>Talk to one friend, not to a crowd. Lean on the words in <b>bold</b>.</li><li>In CapCut, put your voice on top and turn the video's own sound down to about 35%.</li></ul>"""]
    for sc,a,b,t,see,how in rows:
        if sc: o.append(f"<h2>{sc}</h2>")
        o.append(f'<div class="l"><div class="t">{f(a)}<small>to {f(b)}</small></div><div><p class="s">{t or "(Say nothing)"}</p><p class="n">On screen: {see}. How: {how}</p></div></div>')
    o.append(f"<h2>At the end</h2><p>The logo and <b>FairyCraft.apexmc.co</b> stay on screen until {f(total)}. You don't need to read the address out.</p></html>")
    open(out,"w",encoding="utf-8").write("\n".join(o)); print(title,f(total))
