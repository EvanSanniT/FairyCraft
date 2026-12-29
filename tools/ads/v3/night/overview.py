"""overview.py: one page listing every finished overnight video, with its script and a caption to post. Only lists stories whose four videos are really there."""
import os,re,html,subprocess,sys; sys.path.insert(0,"D:/FairyCraft/workshop/games"); import scripts
A="D:/FairyCraft/ad-videos/"; F="C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe"
CSS=re.search(r"<style>(.*?)</style>",open("D:/FairyCraft/workshop/story12/storm_script.py",encoding="utf-8").read(),re.S)[1]
E="""In seven days, every seat in this arena will be full. Right now it's just him, so he trains.

On day one, the wolves knock him flat. By day three, he's the one still standing. And by day six, nothing lasts longer than one breath.

Then the seats fill up, and everyone finds out what he's been doing here. That night, a whole town cheers for someone nobody knew a week ago.

Somebody has to win the next one. It might as well be you."""
V=[("es","Empty Seats","Sky God Slayer, the Grand Magic Games arena, seven monsters, the festival town","Seven days to the Grand Magic Games. Which magic are you bringing?"),
("n01","Wrong Animal","Animal Soul: goat, crab, frog, pig and griffin forms","Which one are you turning into first? (Please say crab.)"),
("n02","Pick a Number","The Pandemonium challenge: up to a hundred monsters","Be honest. What's your number?"),
("n03","Forty Ties","White and Shadow Dragon Slayers, and a Unison Raid","Tag the person you can't stand."),
("n04","The Other You","Edolas, and the duel with your own counterpart","Would you win against yourself?"),
("n05","The Cat","Exceeds: your flying cat companion","He's not useless. He's saving his energy."),
("n06","It Noticed","Wild giants and Titan magic","Day 4 of being ignored by a giant."),
("n07","Free Bread","A dark guild raid on a town","Would you have stayed in the square?"),
("n08","No Sword","A duel, and the Requip armours","He did bring a sword. He brought all of them."),
("n09","The Eighth Door","The labyrinth: take your winnings, or open another door","Are you going home, or are you opening it?"),
("n10","Three Friends","The Tartaros raid, the King, and a demon form","Which floor would you hold?"),
("n11","Twelve Keys","Celestial Spirits and Star Dress","Which of the twelve are you calling first?"),
("n12","Level One","Starting over at the top, and coming back stronger","Never laugh at a level one."),
("n13","Falling Star","The star fall event, fought together","Twelve minutes. Which way are you running?"),
("n14","Ten Seconds","Time magic, told by the person losing to it","You've already seen this video three times."),
("n15","Dragon vs God","Fire Dragon Force against a Fire God Slayer. The voice lists the story, guilds, wars, events and dimensions","Dragon or god. Pick one."),
("n16","Demon vs Griffin","The full Satan Soul against the griffin form. The voice lists the story, guilds, wars and dimensions","Which one of these is you?"),
("n17","Light vs Shadow","White Drive against Shadow Drive. The voice lists the story, events, dimensions, guilds and wars","Tag the friend you'd end up at war with."),
("n18","Star vs Devil","The Leo star dress against an Ice Devil Slayer. The voice lists guilds, wars, events, dimensions and the story","What would you do first?"),
("n19","Swords vs Darkness","The Heaven's Wheel armour against Dark Ecriture. The voice lists the story, guilds, wars, events and dimensions","Swords or darkness?")]
o=[]; n=0; missing=[]
for k,t,show,cap in V:
    vids=[f"{A}{t}/{t} - {v} - {f}.mp4" for v in ("voice 1","no narration") for f in ("4K wide","TikTok")]
    if not all(os.path.exists(v) for v in vids): missing.append(t); continue
    d=re.search(r"Duration: 00:00:([\d.]+)",subprocess.run([F,"-i",vids[0]],capture_output=True,text=True,encoding="utf-8",errors="ignore").stderr)[1]; n+=1
    s=E if k=="es" else next(v for x,v in scripts.T.items() if x.startswith(k)).replace("|","")
    link=lambda i,x:f'<a href="{html.escape(os.path.relpath(vids[i],A).replace(chr(92),"/").replace(" ","%20"))}">{x}</a>'
    o.append(f'<h2>{n}. {t}</h2><p><b>{float(d):.0f} seconds.</b> Shows: {html.escape(show)}.</p><p>{link(0,"Voice 1, 4K wide")} · {link(1,"Voice 1, TikTok")} · {link(2,"No narration, 4K wide")} · {link(3,"No narration, TikTok")} · <a href="{t.replace(" ","%20")}/{t.replace(" ","%20")}%20-%20script%20to%20read.html">Script to read</a></p>'+"".join(f'<p class="s">{html.escape(p.strip(),quote=False)}</p>' for p in s.split("\n\n"))+f'<p class="n">Caption idea: {html.escape(cap,quote=False)}</p>')
page=f'<!DOCTYPE html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>FairyCraft: new videos</title><style>{CSS} a{{color:inherit}} p.s{{font-size:1.05rem}}</style><h1>FairyCraft: new videos</h1><p>{n} finished stories. Each one comes with voice 1 and without narration, in 4K wide and cropped for TikTok.</p>'+"".join(o)+"</html>"
open(A+"New videos - overview.html","w",encoding="utf-8").write(page); print(n,"finished; not yet:",", ".join(missing))
