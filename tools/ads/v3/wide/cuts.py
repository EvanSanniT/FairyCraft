"""Writes stories3/<name>.txt for the twelve wide videos: which take runs under which words."""
import glob,re,sys
V="D:/FairyCraft/workshop/"
A={}
def story(name,music,boss,lines): A[name[:3]]=(name,music,boss,lines)
# a line: (extra pause, words to colour, [shots]);  shot: "take in speed fx mood [@n|+s] | extras", takes without their story number
B=lambda a,b,w=None,t=0: f"bar:{t}:BOSS:{a}:{b}"+(f":{w}" if w is not None else "")
story("w01-attempt-100","21 150 38 dragon","The Colossus",[
 (0,"8",["hit1 .55 1 - battle|"+B(100,100,0,0)+";hurt:.95;dmg:.95:640:1000:FF4A3D:-9,999","hit3 1.0 1 - battle @8|count:0:1:99:LOSSES;hurt:.45","walk .1 1 - tense @10"]),
 (.1,"5 13",["low .1 1 push tense|"+B(100,100,0,.2)+";sound:.1:boom:.8","hit2 .3 1 - battle @11"]),
 (.1,"8",["hit3 .1 1 - battle|watch:.1:0:2;hearts:0:10:0:1.4;hurt:1.4"]),
 (.1,"13",["beat .3 1 - sad","fire .1 1 - battle @9|panel:.1:FFB02E:TRIED/FIRE","stone .2 1 - sad @17|dmg:.15:560:700:FFFFFF:0 DAMAGE;sound:.15:sad:.6"]),
 (.1,"3 8 16",["ice .1 1 - battle|panel:0:6FD6FF:TRIED/ICE","bolt .1 1 - battle @4|panel:0:FFE34A:TRIED/LIGHTNING","run .3 1 - battle @9|panel:0:FF6A5A:TRIED/RUNNING","beat .4 1 grey sad @18|stamp:.05:FF3B30:DEFEAT"]),
 (.25,"7",["beat .6 1 push tense|panel:.2:B9A6FF:ATTEMPT/99"]),
 (.1,"14",["core 0 .6 - tense","core2 .05 .5 - tense @10|ring:.8:465:656:115;watch:1.1:0:1;sound:.8:ding:.9"]),
 (.1,"10",["w01-t1 .2 1 - battle|panel:0:7CFF9B:DAY/1","w01-t2 .2 1 - battle @4|panel:0:7CFF9B:DAY/3","w01-t3 .2 1 - battle @7|panel:0:7CFF9B:DAY/7"]),
 (.2,"6 7",["hundred .4 1 - battle|panel:.7:FFB02E:ATTEMPT/100;sound:.7:boom:1"]),
 (0,"",["dodge1 .7 1 - battle|"+B(100,100,0)+";hearts:0:10:10:9","dodge2 2.0 1 - battle @4|"+B(100,100)+";hearts:0:10:7:.5","wait .04 .54 push tense @9"]),
 (.15,"9",["wait 1.92 .7 - tense","now .1 1 - battle @5|"+B(100,4,.7)+";dmg:.75:560:640:FFD23F:-9,999"]),
 (.6,"8",["up .2 1 - tense|"+B(4,4),"up 1.4 1 push tense @4|"+B(4,4)+";hearts:0:7:1:.5","power .2 1 - battle @11|hearts:0:1:1:9"]),
 (.1,"",["end .1 1 - battle|"+B(4,0,.75)]),
 (1.2,"8",["win .2 1 - end|panel:.9:FFC93C:WINS/1;stamp:.05:FFC93C:VICTORY"]),
 (.25,"",["win 1.2 .7 - calm","turn .1 1 push tense @8"]),
 (.3,"7",["dad .3 .9 - battle|bar:.6:His Dad:100:100:0"]),
 (.5,"12",["one .1 1 - tense|panel:.1:FF3B30:ATTEMPT/1","END @7"])])
story("w02-frostback","22 118 45 frost","Old Frostback",[
 (0,"8 14",["leap .55 1 - battle|sound:.3:boom:.8","chest .1 .7 push tense @7|panel:.1:FFC93C:NEVER OPENED/THE CHEST","sleep .2 1 push tense @16"]),
 (.15,"3",["sleep .2 .8 push tense|"+B(100,100,0,.5)]),
 (.1,"12 13 14",["plan .1 .8 - calm|panel:.7:7CFF9B:THE PLAN/BE QUIET"]),
 (0,"",["sneak .1 1 - tense","sneak2 .3 1 - tense @11"]),
 (0,"15",["sneak2 1.7 .8 push tense","sneeze 1.35 .8 - tense @13|flash:.55;stamp:.55:FFFFFF:ACHOO!;sound:.55:boom:.6"]),
 (.45,"",["wake .1 .8 - tense","wake 1.5 .8 push tense @6|"+B(100,100,0,.1)]),
 (.1,"",["sorry .1 1 - tense","swat 1.0 1 - battle @6|"+B(100,100)+";hearts:0:10:6:.45;hurt:.45"]),
 (.1,"",["run .2 1 - battle","run2 .5 1 - battle @8"]),
 (.2,"7",["stop .1 1 push tense","fire .3 1 - battle @9|panel:.2:FF8A2E:HE IS A/FIRE MAGE"]),
 (.1,"16",["leap .5 1 - tense","blast .1 1 - battle @11|"+B(100,35,.75)+";dmg:.75:560:640:FFD23F:-6,500"]),
 (.45,"13",["final .1 1 - battle|"+B(35,0,.75)+";stamp:1.6:FFC93C:VICTORY"]),
 (.35,"17 20",["open .1 .9 - calm","chest2 .1 1 push calm @9|panel:1.7:BFE6FF:TREASURE/A BLANKET/AND A PILLOW"]),
 (.35,"",["bad .1 1 push sad|sound:.2:sad:.6"]),
 (.45,"10",["END 0"])])
story("w03-delivery","23 122 43 training","King of the Dunes",[
 (0,"4",["walk .1 1 - calm|panel:.5:FFC93C:EASY JOB/DELIVERY/1 SMALL PACKAGE","walk2 .1 1 - calm @13"]),
 (.1,"16",["far .1 1 push tense","king .2 1 - tense @13|sound:0:boom:.8"]),
 (.1,"2",["king 1.0 .8 - tense|"+B(100,100,0,.2),"talk .2 1 push tense @6"]),
 (0,"9 18",["talk .8 .8 - calm","flat .6 1 - battle @13|hurt:.8;hearts:0:10:3:.8;"+B(100,100)]),
 (.25,"15",["down .1 1 grey sad","up .2 1 push tense @9"]),
 (0,"",["putdown .1 1 - calm","back .1 1 - battle @8"]),
 (0,"3 14",["flat .1 1 - battle|"+B(100,100),"slow .3 1 - battle @8|"+B(100,100)]),
 (0,"21",["left .1 1 - battle|"+B(100,80,.7)+";dmg:.7:600:680:C8FFE8:-1,200","right .1 1 - battle @6|"+B(80,60,.7)+";dmg:.7:480:680:C8FFE8:-1,500","storm .1 1 - battle @14|"+B(60,20,.75)]),
 (.45,"",["final .1 1 - battle|"+B(20,0,.8)+";stamp:1.3:FFC93C:VICTORY","read .2 1 - calm @5","label .2 1 push calm @14"]),
 (.15,"5",["label 1.4 1 push tense|panel:.1:FFC93C:TO/KING OF THE DUNES/THE CANYON"]),
 (.45,"3",["cake2 .1 .9 push calm|sound:.1:win:.6"]),
 (.35,"4",["cake .1 1 - calm","cake2 2.0 .8 - calm @5"]),
 (.4,"13",["END 0"])])
story("w04-dishes","24 124 40 dawn","Cinderwing",[
 (0,"21",["w01-t1 .3 1 - battle","w01-bolt2 .3 1 - battle @14","magic .84 1 - calm @17|panel:.6:6FC8FF:HIS MAGIC/WATER"]),
 (.1,"12",["magic 1.6 1 grey sad|sound:.3:sad:.6","dishes .1 1 - calm @6"]),
 (0,"",["dishes 1.0 1 - calm","w01-t3 .2 1 - battle @7","dishes2 .3 1 - calm @11"]),
 (.2,"3",["wing .2 1 push tense|"+B(100,100,0,.8)+";sound:.4:boom:.8","wing2 .4 1 - battle @11"]),
 (0,"3",["nofeel .1 1 - battle","nofeel .8 .8 - tense @12|dmg:.1:560:640:FFFFFF:0 DAMAGE;"+B(100,100)]),
 (.2,"18 21",["dishes2 .4 .8 grey sad","look .2 1 push calm @11|panel:1.5:6FC8FF:THE GUY WITH/THE DISHES"]),
 (.2,"5",["alone .1 1 push tense"]),
 (.1,"15",["breath .1 1 - battle|"+B(100,100),"breath 1.75 .8 - tense @7"]),
 (.3,"6 11 18",["wave1 .1 1 - battle|"+B(100,75,.7),"wave2 .1 1 - battle @7|"+B(75,45,.7),"ocean .1 1 - battle @14|"+B(45,0,1.9)+";flash:1.9"]),
 (.6,"9",["ocean 2.6 .8 - calm","win .2 1 - end @7|stamp:.2:FFC93C:VICTORY"]),
 (.35,"15",["win 1.4 1 - end","win2 .2 1 push calm @9"]),
 (.4,"5",["END 0"])])
story("w05-the-bet","25 126 41 mischief","Ironshell",[
 (0,"5 15 16",["walk .1 1 - calm|panel:.8:FFC93C:THE BET/1,000 JEWELS/DON'T TAKE A STEP","shell .2 1 - tense @11"]),
 (.15,"8",["shell .8 .8 push tense|"+B(100,100,0,.4),"charge .4 1 - battle @6","yes .1 1 push tense @14"]),
 (.25,"2",["yes 1.6 1 push calm|sound:.05:ding:.7"]),
 (.2,"",["plant .1 1 - tense|panel:.2:7CFF9B:STEPS/0","plant 1.6 1 push tense @10"]),
 (0,"",["charge2 .9 .5 - battle|"+B(100,100),"again 1.3 1 - battle @9|hearts:0:10:7:.3;hurt:.3"]),
 (.2,"8 13 18",["yes .4 1 push battle","stand 1.0 .82 push calm @10|panel:.4:7CFF9B:STEPS/0"]),
 (0,"",["charge 1.15 .85 - battle|"+B(100,100),"again 1.4 1 - battle @4|hearts:0:7:5:.2;hurt:.2","again2 1.4 1 - battle @6|panel:.8:7CFF9B:STEPS/0"]),
 (.1,"10 12",["charge2 1.0 .6 - tense","charge 1.4 .8 push tense @6"]),
 (.1,"11 14",["plant 1.4 1 push tense","wall .5 1 - battle @7|"+B(100,45,1.5)+";flash:1.5;dmg:1.5:560:640:FFD23F:-5,500"]),
 (.45,"7",["mountain .1 1 - battle|"+B(45,20,.8),"final .1 1 - battle @4|"+B(20,0,.85)]),
 (1.2,"6",["proud .1 1 - end|stamp:.1:FFC93C:VICTORY;count:1.4:0:1000:JEWELS"]),
 (.25,"22",["proud 1.6 .9 push calm|panel:1.9:7CFF9B:STEPS/0","legs .5 .9 - sad @16|sound:.5:sad:.6"]),
 (.6,"10",["END 0"])])
story("w06-fishing","26 116 44 toybox","Deepcoil",[
 (0,"6 9",["fish .1 1 - calm","fish2 .4 1 - calm @10"]),
 (.1,"18",["fish .4 1 - calm","fish2 1.0 1 push calm @11"]),
 (.1,"4",["bite .7 .8 - tense|sound:.7:ding:.7","bite 1.4 .7 push tense @9"]),
 (.1,"12",["bite 1.0 .6 - tense","coil .2 1 push tense @8|"+B(100,100,0,.3)+";sound:.1:boom:.9","coil2 .2 1 - tense @18"]),
 (.15,"5",["sorry .1 1 - calm","eat .5 1 - battle @7|hurt:.95;hearts:0:10:7:.95;"+B(100,100),"sorry 1.6 .8 push sad @14"]),
 (.2,"10",["spark .1 1 - battle|panel:.9:FFE34A:LIGHTNING/MAGE","spark 1.7 .9 push battle @11"]),
 (.1,"11",["fast .3 1 - battle|"+B(100,100),"fast2 .05 .9 - battle @7|hurt:.6;hearts:0:7:3:.6"]),
 (.1,"19",["rear .1 1 push tense|"+B(100,100),"bolt .1 1 - battle @13|"+B(100,55,.7)]),
 (.35,"5",["sea .1 1 - battle|"+B(55,0,1.75)+";flash:1.75","sea 2.6 .8 - end @11|stamp:.2:FFC93C:VICTORY"]),
 (.4,"19 20",["home .1 1 - calm","home 1.6 1 - calm @9"]),
 (.35,"1",["nobody .1 1 push sad|sound:.2:sad:.6"]),
 (.45,"6",["END 0"])])
story("w07-the-egg","27 120 42 lullaby","Emerald Tyrant",[
 (0,"4 5 16",["egg .1 1 push calm","egg2 .2 1 - calm @10"]),
 (0,"14",["carry .1 1 - calm","mum .1 1 - tense @7|sound:.1:boom:.9"]),
 (.2,"3 4",["mum .8 1 push tense|"+B(100,100,0,.1),"mum2 .2 1 - tense @7"]),
 (0,"5",["run .2 1 - battle","run2 .4 1 - battle @6"]),
 (.1,"15 20",["roar .1 1 - battle|"+B(100,70,.7),"sword .1 1 - battle @6|"+B(70,45,.7),"lance .1 1 - battle @11|"+B(45,25,.7),"upagain .3 1 - battle @17|"+B(25,25)]),
 (.1,"",["upagain 1.2 1 - tense|"+B(25,25)+";hearts:0:4:2:.6;hurt:.6"]),
 (.2,"12",["getit .4 1 push tense"]),
 (.35,"7",["mom .2 .8 push sad"]),
 (.25,"12",["put .1 .9 - sad","put 1.5 .8 push calm @12"]),
 (0,"",["still .1 1 - tense","mom 1.2 .9 push tense @5","still 2.0 .8 push calm @11"]),
 (.35,"7 8 14",["egg2 1.0 1 grey sad","baby .2 .9 push calm @8|sound:.8:win:.6"]),
 (.2,"",["baby2 .1 1 - end"]),
 (.4,"7",["END 0"])])
story("w08-one-flower","28 112 45 blades","Queen of Petals",[
 (0,"4 5 15",["walk .1 1 - calm|panel:1.0:FF9AC8:HE NEEDS/1 FLOWER","field .1 1 - calm @11"]),
 (.1,"",["field 1.4 1 push calm","pick .2 1 - calm @9"]),
 (.1,"7",["behind .2 .8 push tense"]),
 (.1,"3 5",["queen .1 1 push tense|"+B(100,100,0,.2)+";sound:.1:boom:.8","field 2.0 .7 - tense @10"]),
 (.1,"8",["dive .5 1 - battle|"+B(100,100),"dive2 .6 1 - battle @9|hurt:.7;hearts:0:10:6:.7"]),
 (.1,"",["chase .1 1 - battle","dive2 2.6 1 - battle @7","chase 2.0 1 push battle @14|hearts:0:6:3:.4;hurt:.4"]),
 (.25,"7 9",["stop .1 1 push tense","freeze .1 1 - battle @5|panel:.6:8FE3FF:FREEZE/THE WIND"]),
 (.1,"13",["cage .3 .8 - tense","cage 1.9 .8 push tense @8"]),
 (.15,"6",["shot .1 1 - battle|"+B(100,5,.8)+";dmg:.8:560:640:8FE3FF:-9,500","shot 1.8 .8 - calm @8"]),
 (.3,"11",["give .1 .9 - calm","give 1.7 .8 push calm @12"]),
 (.15,"15",["think .1 1 push tense","bunch .4 1 - calm @9|sound:.2:win:.6;panel:.5:FF9AC8:SHE GAVE HIM/THE BUNCH"]),
 (.2,"25",["bunch 1.6 .8 - calm","friend .2 1 push end @11"]),
 (.4,"7",["END 0"])])
story("w09-the-wall","29 124 39 stars","Lacrima Titan",[
 (0,"10 11 17",["walk .1 1 - calm|panel:.9:C9A06A:DAY/3","dig2 .2 1 - calm @11"]),
 (.15,"4",["gem .1 1 push calm|sound:.6:ding:.7","dig .3 1 - calm @14"]),
 (.35,"4",["dig 1.9 .7 push tense|stamp:.55:FFFFFF:OW."]),
 (.45,"9 16 17",["foot .1 .9 push tense","titan .1 1 - tense @11|"+B(100,100,0,.9)+";sound:.1:boom:.9","titan2 .2 1 push tense @18"]),
 (0,"",["foot 2.2 .8 - calm","stomp .7 1 - battle @8|"+B(100,100)+";hurt:.7;hearts:0:10:6:.7"]),
 (.15,"13",["bounce .1 1 - battle|"+B(100,100)+";dmg:.7:560:640:FFFFFF:0 DAMAGE","bounce2 .1 1 - battle @7|"+B(100,100)+";dmg:.7:560:640:FFFFFF:0 DAMAGE","titan .8 1 push tense @14"]),
 (0,"3 4",["think .1 1 push tense|panel:.3:C9A06A:HE HAS DUG FOR/3 DAYS"]),
 (.15,"19 20",["think 1.8 .9 - tense","crack .1 .9 push tense @7|ring:.9:555:420:215;sound:.9:ding:.9"]),
 (.35,"11",["under .3 1 - battle|"+B(100,100),"crack 1.4 .8 push tense @8|ring:.2:585:440:225","hit .1 1 - battle @19|"+B(100,20,.75)+";dmg:.75:560:640:FFD23F:-8,000"]),
 (.3,"8",["final .1 1 - battle|"+B(20,0,.75)+";flash:.75"]),
 (1.0,"7 8",["rich .1 1 - end|stamp:.1:FFC93C:VICTORY","rich 1.9 .8 push calm @10"]),
 (.2,"14 16",["again .1 1 - calm","gem .4 1 push calm @7|sound:1.0:ding:.7"]),
 (.4,"8",["END 0"])])
story("w10-the-bags","30 128 38 piano","Moonfang",[
 (0,"0 26",["five .1 1 - tense","moon .3 1 push tense @7|"+B(100,100,0,.2),"bags .1 1 - calm @17|panel:1.2:FFC93C:HIS JOB/THE BAGS"]),
 (.15,"",["fall1 .4 1 - battle|sound:.95:hit:1;panel:.05:FF6A5A:MAGES LEFT/4","fall2 .5 1 - battle @11|sound:.85:hit:1;panel:.05:FF6A5A:MAGES LEFT/3"]),
 (.1,"",["fall3 .6 1 - battle|sound:.75:hit:1;panel:.05:FF6A5A:MAGES LEFT/2","fall4 .8 1 - battle @5|sound:.55:hit:1;panel:.05:FF6A5A:MAGES LEFT/1","fang .2 .8 push tense @9"]),
 (.2,"6",["kid .1 1 - calm","quiet .2 1 push tense @9"]),
 (.1,"",["kid 1.6 .8 push sad"]),
 (.15,"21",["watch .1 1 - calm","five2 .3 1 - calm @9","watch 1.9 .8 push tense @16"]),
 (.3,"8",["fire .1 1 - battle|"+B(100,75,.75)+";panel:.1:FF8A2E:MAGE 1/FIRE"]),
 (.35,"8 13",["ice .1 1 - battle|"+B(75,50,.75)+";panel:.1:6FD6FF:MAGE 2/ICE","bolt .1 1 - battle @9|"+B(50,25,.75)+";panel:.1:FFE34A:MAGE 3/LIGHTNING"]),
 (.45,"7",["sword .1 1 - battle|panel:.4:FFD35A:THE LEADER'S/SWORD","final .1 1 - battle @8|"+B(25,0,.75)]),
 (1.4,"",["final 1.7 .8 - end -1.3|stamp:.5:FFC93C:VICTORY","friends .1 1 - calm","pack .2 1 - calm @9"]),
 (.2,"",["pack 1.8 1 push calm","carry .1 1 - calm @8"]),
 (.4,"6",["END 0"])])
story("w11-the-sandwich","31 118 43 chase","Chief Grumbletusk",[
 (0,"8",["lunch .1 1 push calm","lunch 2.2 1 - calm @11"]),
 (0,"6 11",["gone .1 1 - tense|sound:.6:sad:.6;panel:.6:FF6A5A:SANDWICHES/0","prints .2 1 push tense @7"]),
 (.15,"15",["gone 1.6 .9 push calm","prints 1.4 1 - tense @8"]),
 (.1,"11 12",["walk .1 1 - calm","chief .1 1 - tense @9|"+B(100,100,0,.3)+";sound:.1:boom:.8","chief 2.2 .8 push tense @19"]),
 (.1,"7",["back .1 1 - calm","chief 1.2 1 - battle @9"]),
 (0,"",["throw .6 1 - battle|hurt:.75;hearts:0:10:5:.75;"+B(100,100),"down .2 1 grey sad @7"]),
 (.25,"9 10 18",["down 1.6 1 - tense","hungry .1 1 push tense @6"]),
 (.15,"",["grow .2 .85 - battle","eye .3 1 push tense @11"]),
 (.15,"6",["punch1 .1 1 - battle|"+B(100,70,.75),"brawl .3 1 - battle @6|"+B(70,45,1.0),"punch2 .1 1 - battle @14|"+B(45,20,.8)+";hurt:1.4","final .1 1 - battle @20|"+B(20,0,.75)+";flash:.75;dmg:.75:560:640:FFD23F:-9,999"]),
 (.9,"11 12",["final 2.2 .8 - end|stamp:.05:FFC93C:VICTORY","pile .1 1 push calm @6|count:.2:1:40:SANDWICHES"]),
 (.2,"14",["eat .1 1 - calm"]),
 (.4,"8",["END 0"])])
story("w12-the-stalker","32 104 37 dungeon","Dusk Stalker",[
 (0,"18 19",["dusk .1 1 push tense","shape .2 1 - tense @14|sound:0:boom:.7"]),
 (.15,"7",["walk .1 1 push tense"]),
 (.1,"13",["walk 2.0 .9 - tense","lightout .9 1 push tense @9|sound:1.1:stop:.7"]),
 (.25,"",["turn1 .3 1 - tense"]),
 (.2,"",["turn2 .3 1 - tense","breath .2 .9 push tense @9|"+B(100,100,0,1.6)]),
 (.2,"14",["run .2 1 - battle","run2 .3 1 - battle @8"]),
 (.1,"13",["hit .5 1 - battle|hurt:.9;hearts:0:10:4:.9;"+B(100,100),"hit2 .6 1 - battle @3|hurt:.7;hearts:0:4:2:.7","turn1 2.0 .8 push tense @10"]),
 (.25,"",["closed .1 .9 push tense|hearts:0:2:2:9"]),
 (0,"9",["purpose .1 .9 - tense","closed 1.5 .8 push tense @10"]),
 (.45,"9 20",["purpose 2.4 1 push tense","light .1 1 - battle @5|flash:.75;"+B(100,30,.75),"final .1 1 - battle @13|"+B(30,0,.85)+";flash:.85"]),
 (.9,"",["final 2.4 .8 - end|stamp:.05:FFC93C:VICTORY","night .2 1 - calm @7"]),
 (.35,"7 8",["behind .1 1 push tense"]),
 (.5,"6",["END 0"])])

def write(k):
    name,music,boss,lines=A[k]; o=["@ "+music]
    pauses=[float(m.group(1)) for m in re.finditer(r"pause after ([\d.]+)",open(V+f"story12/{name}.voice",encoding="utf-8").read())]
    n=len(glob.glob(V+f"voices3/{name}-*.words"))
    if n!=len(lines): sys.exit(f"{name}: {n} spoken lines, {len(lines)} cut lines")
    for i,(gap,keys,shots) in enumerate(lines):
        w=[l.split("\t")[0] for l in open(V+f"voices3/{name}-{i}.words",encoding="utf-8").read().splitlines() if l]
        for q in keys.split():
            q=int(q)
            if q>=len(w): q=len(w)-1
            w[q]="*"+w[q]+"*"
        o.append(f"> {(.05 if i==0 else pauses[i-1]+gap):.2f} | "+" ".join(w))
        for s in shots:
            if s.startswith("END"):
                at=s.split()[1]; o.append(f"x-end 0.1 1 - end{'' if at=='0' else ' '+at} | end:{'.1' if at=='0' else '0'}"); continue
            head,_,ex=s.partition("|"); h=head.split()
            c=h[0] if h[0].startswith(("w0","w1","x-")) else k+"-"+h[0]
            if len(h)>5 and h[5].startswith("@") and int(h[5][1:])>=len(w): sys.exit(f"{k} line {i}: no word {h[5]} of {len(w)}")
            o.append(" ".join([c]+h[1:])+(" | "+ex.replace("BOSS",boss) if ex else ""))
    open(V+f"stories3/{name}.txt","w",encoding="utf-8").write("\n".join(o)+"\n"); print(name,len(lines),"lines",sum(len(l[2]) for l in lines),"shots")
if __name__=="__main__":
    for k in (sys.argv[1:] or A): write(k)
