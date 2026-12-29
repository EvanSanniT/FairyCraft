"""The narration script for the version without a voice: every line with the second it starts and ends."""
import html,re,cuts14 as c
V="D:/FairyCraft/workshop/"
SEE=["His lightning sets Thunderhoof on fire, and it just stands there","His best spell does nothing, then he gets stomped","Three fails: too slow, from behind, and at night","Flat on his back again, then his magic fizzles out","Sunset, then he walks into the black cave","The dragon opens its eyes and sits up","Alone on a bare peak in the storm","Bolt, bolt, bolt. Then he stands up and licks his lips","He fights the dragon until it bows","The same field, in the rain","His best fight ever, then his magic runs out and he gets stomped","The sky opens. Slow motion. He eats it","A breath of silence, then one punch","He stands there glowing. VICTORY","Looking up at a tiny cloud. So is every boss","The storm far below him, then the logo and the address"]
HOW=["Quick and a little smug. Slow down for \"didn't care\".","Say the name like everybody should know it.","Lighter and faster each time. Tiny pause before \"while it was asleep\".","A sigh. He is tired of this.","Quieter now, like you're in the cave with him.","Slow. This is the important part, so let \"catch it\" land.","Dry, like it's completely normal advice.","Build it up, stop for a moment, then say \"delicious\" like you're surprised too.","Relaxed and proud of him.","Low and calm.","Get faster, then let it fall away at the end.","Start almost whispering. Leave a gap before \"and he ate it\".","Short and flat. Don't shout, let the picture do that.","Say nothing here. Let it breathe.","Smile while you say it.","Friendly, like you're talking to one person."]
q=[l for l in open(V+"stories3/s14-storm-eater-quiet.txt",encoding="utf-8").read().splitlines() if l.startswith(">")]
end=0; rows=[]; plain=[]
f=lambda t:f"{int(t//60)}:{t%60:04.1f}"
for i,l in enumerate(q):
    gap,t,d=[x.strip() for x in l[1:].split("|")]; a=end+float(gap); end=a+float(d); sc=c.L[i][0]
    t="" if t=="." else re.sub(r"\*([^*]+)\*",r"<b>\1</b>",html.escape(t,quote=False)).replace("</b> <b>"," ")
    rows.append((sc if i==0 or c.L[i-1][0]!=sc else "",a,end,t,SEE[i],HOW[i]))
total=end+1.1
o=["""<!DOCTYPE html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>The Storm Eater: script to read</title><style>
body{font:17px/1.5 "Segoe UI",system-ui,sans-serif;max-width:900px;margin:0 auto;padding:40px 24px 80px;color:#1c1a24;background:#fbfaf7}h1{font-size:34px;line-height:1.15;margin:0 0 6px}h2{font-size:15px;margin:34px 0 8px;color:#7a5200}p{margin:.4em 0;max-width:66ch}
.l{display:grid;grid-template-columns:104px 1fr;gap:20px;padding:14px 0;border-top:1px solid #ddd6c8;break-inside:avoid}.t{font-variant-numeric:tabular-nums;font-weight:600}.t small{display:block;font-weight:400;color:#66606f}.s{font-size:22px;line-height:1.42;margin:0}.s b{color:#a35a00}.n{font-size:15px;color:#5a5463;margin:6px 0 0}
li{margin:.3em 0;max-width:66ch}@media(max-width:560px){.l{grid-template-columns:1fr;gap:4px}.s{font-size:20px}}@media(prefers-color-scheme:dark){body{background:#17151d;color:#f0edf5}h2{color:#ffc96b}.l{border-color:#383342}.t small,.n{color:#aaa3b6}.s b{color:#ffc04d}}@media print{body{background:#fff;color:#000;padding:0}}
</style>""",f"<h1>The Storm Eater: script to read</h1><p>Read this over the version without narration. The video is {f(total)} long, and the times show when each line starts and when the next picture needs you to be done.</p>",
"""<h2>Before you record</h2><ul><li>Read it out loud twice first, without the video. Change any word that doesn't sound like you.</li><li>Talk to one friend, not to a crowd. The words in <b>bold</b> are the ones to lean on.</li><li>Record line by line. If you stumble, stop, breathe and say the whole line again.</li><li>Stay about a hand's width from the microphone, in a room with soft things in it, such as a bedroom.</li><li>In CapCut, put your voice on top and turn the video's own sound down to about 35%, so people can hear you.</li></ul>"""]
for sc,a,b,t,see,how in rows:
    if sc: o.append(f"<h2>{sc}</h2>")
    o.append(f'<div class="l"><div class="t">{f(a)}<small>to {f(b)}</small></div><div><p class="s">{t or "(Say nothing)"}</p><p class="n">On screen: {see}. How: {how}</p></div></div>')
o.append(f"<h2>At the end</h2><p>The logo and <b>FairyCraft.apexmc.co</b> stay on screen until {f(total)}. You don't need to read the address out.</p></html>")
open("D:/FairyCraft/ad-videos/next video/The Storm Eater - script to read.html","w",encoding="utf-8").write("\n".join(o)); print("total",f(total))
