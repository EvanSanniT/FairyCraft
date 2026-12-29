"""Writes stories3/s14-storm-eater-quiet.txt (no narrator, at a reading pace) and, once the voice exists, s14-storm-eater.txt; also the narration script."""
import sys,glob,re
V="D:/FairyCraft/workshop/"; PACE=3.0
B=lambda a,b,w=None,t=0: f"bar:{t}:Thunderhoof:{a}:{b}"+(f":{w}" if w is not None else "")
D=lambda a,b,w=None,t=0: f"bar:{t}:Lightning Dragon:{a}:{b}"+(f":{w}" if w is not None else "")
M=lambda a,b,w=0,o=.25: f"mana:0:{a}:{b}:{w}:{o}"
H=lambda a,b,w=9: f"hearts:0:{a}:{b}:{w}"
# (scene, pause before, the line with *key* words, [shots])
L=[
("The wall",.05,"This player had the *fastest* *lightning* on the whole server, and there was one boss that just *didn't* *care.*",
 ["open .25 1 - battle|sound:.4:boom:.6","grin .37 1 - battle @6","open3 .45 1 - battle @10|"+B(100,100,0,.2)+";sound:.3:boom:.6","chew .1 1 - calm @15|"+B(100,100)]),
("The wall",.3,"It's called *Thunderhoof,* and its skull is so thick that his best spell slid *right* *off* it.",
 ["chew2 .1 1 push tense|"+B(100,100)+";sound:.1:boom:.8","open2 .35 1 - battle @8|"+B(100,100)+";dmg:.5:560:700:FFFFFF:0 DAMAGE","hit2 1.05 1 - battle @14|"+H(10,0,.62)+";hurt:.62"]),
("Trial and error",.35,"So he tried being *faster,* and he tried hitting it from *behind,* and one time he even tried it at *night,* while it was *asleep.*",
 ["lost .1 1 grey sad|stamp:.05:FF3B30:LOST;panel:.1:FF6A5A:ATTEMPT/1","fast .3 1 - battle @3|panel:0:FFB02E:ATTEMPT 9/BE FASTER","behind .2 1 - battle @7|panel:0:FFB02E:ATTEMPT 17/HIT IT FROM BEHIND","lost2 .1 1 grey sad @10|stamp:.05:FF3B30:LOST","night .3 1 - tense @13|panel:0:FFB02E:ATTEMPT 30/WAIT UNTIL IT SLEEPS","night2 1.6 1 - tense @20|sound:.9:stop:.7"]),
("Trial and error",.3,"But it always *ended* the same way, because he ran out of *magic,* and Thunderhoof *never* ran out of anything.",
 ["lost3 .1 1 grey sad|stamp:.05:FF3B30:LOST","fizz .1 1 - tense @7|"+M(30,0,.4,.6)+";sound:1.0:stop:.8","chew .4 1 - tense @13|"+B(100,100)+";"+M(0,0)]),
("The dragon",.6,"After *thirty* *losses* he went looking for help, and he found it *fast* *asleep,* at the bottom of the deepest cave on the map.",
 ["sky .1 1 push sad","walk .1 1 - tense @4","wface .3 1 - tense @8","asleep .1 1 push tense @11|sound:.1:boom:.9"]),
("The dragon",.4,"The dragon told him that his problem was simple: he had spent his whole life *throwing* lightning, and he'd never learned how to *catch* it.",
 ["awake .1 1 - tense|panel:.2:FFE34A:LOST MAGIC/LIGHTNING/DRAGON SLAYER;sound:.1:boom:.9","talk .1 1 push tense @9|panel:.2:FFE34A:THE DRAGON SAYS/STOP THROWING IT","upface .1 1 push calm @17|panel:.2:FFE34A:THE DRAGON SAYS/START CATCHING IT"]),
("The trials",.5,"So it sent him out into the worst *storm* of the year, and it told him to *stand* *still.*",
 ["wide .1 1 - tense|panel:.6:FFE34A:TRIAL 1/SURVIVE THE STORM","stand .2 1 push tense @12"]),
("The trials",.35,"The first bolt knocked him *flat,* and so did the next *twenty,* until one of them hit him and he was still *standing* there, and for some reason it was *delicious.*",
 ["b1 .35 1 - battle|flash:.4;sound:.4:boom:1;"+H(10,6,.4),"b2 .3 1 - battle @6|sound:.32:boom:.9;"+H(6,4,.32),"b3 .25 1 - battle @9|sound:.27:boom:.9;"+H(4,2,.27),"flat .1 1 grey sad @11|count:0:3:21:BOLTS","eat .35 1 - battle @13|flash:.37;sound:.37:boom:1;"+M(10,70,.5,.6),"eat2 1.2 1 - calm @18","yum .1 1 push calm @24|sound:.9:win:.5"]),
("The trials",.4,"Then he went back down and fought the *dragon,* over and over, until it finally *bowed* its head.",
 ["duel1 .2 1 - battle|panel:0:FFE34A:TRIAL 2/BEAT THE DRAGON","duel2 .1 1 - battle @6|"+D(80,45,.6),"duel3 .1 1 - battle @9|"+D(45,5,.9),"bow .1 1 push calm @12|panel:.7:7CFF9B:MAGIC LEARNED/LIGHTNING/DRAGON SLAYER;sound:.7:win:.7"]),
("Attempt 31",.6,"For attempt *thirty-one,* he waited for *rain.*",
 ["rwalk .1 1 push tense|panel:.2:FFB02E:ATTEMPT/31"]),
("Attempt 31",.35,"He fought *better* than he ever had, and he still ran out of *magic,* just like every time before, and Thunderhoof put its head down to *finish* him.",
 ["rf4 .1 1 - battle|"+B(100,100)+";"+M(100,100),"rf5 .3 1 - battle @2|"+B(100,70,.35)+";"+M(100,55,.1)+";dmg:.35:560:680:FFE34A:-4,800","rf3 .2 1 - battle @5|"+B(70,40,.5)+";"+M(55,15,.1)+";dmg:.5:560:680:FFE34A:-6,400","rfizz .1 1 - tense @8|"+M(15,0,.4,.6)+";sound:1.0:stop:.8","rf1 .95 1 - battle @14|"+B(40,40)+";"+M(0,0)+";"+H(10,1,.72)+";hurt:.72","rcharge .3 1 - tense @19|"+B(40,40)+";"+M(0,0)+";"+H(1,1),"rlow .3 1 push tense @24|"+B(40,40)+";"+M(0,0)+";"+H(1,1)]),
("The bolt",.55,"Then the sky *cracked* *open,* and a bolt of lightning came down right on top of him, and he *ate* *it.*",
 ["rbolt5 .05 .3 push tense|"+M(0,0)+";"+H(1,1)+";hush:.3:1.3","rbolt5 .56 .4 - battle @5|flash:.1;sound:.1:boom:1;"+M(0,0)+";"+H(1,1),"rbolt4 .56 .4 - battle @10|"+M(0,45,.3,1.4)+";"+H(1,1),"rbolt4 1.5 .9 push battle @17|"+M(45,100,.1,.3)+";"+H(1,10,.3)+";sound:.05:riser:.8"]),
("The win",.6,"One *punch* later it was *over,* and they heard the thunder three towns *away.*",
 ["reyes 1.2 1 push tense","rpunch .25 .45 - battle @3|"+B(40,0,.95)+";sound:.95:boom:1","rfar .3 .8 - battle @6|sound:.45:boom:.9","rfar2 .3 .8 - battle @9"]),
("The win",.5,None,["rwin .1 1 - end|stamp:.05:FFC93C:VICTORY;panel:.5:FFC93C:WINS/1"]),
("The morning after",.4,"Now he checks the *weather* every single morning, and so does every *boss* on the server.",
 ["mlook .1 1 - calm|panel:.7:9FD8FF:TODAY/CHANCE OF RAIN 90%","mlook2 .1 1 push calm @5","mpeek2 .6 1 - calm @8|sound:.8:sad:.5","mpeek0 .8 1 - calm @12"]),
("The invite",.5,"If you want a *magic* that almost *nobody* has, come and find it, on *FairyCraft.*",
 ["wide 3.0 1 - calm","END @9"])]
def write(quiet):
    name="s14-storm-eater"+("-quiet" if quiet else ""); o=["@ 47 124 40 dragon"]; n=0; wait=0
    for sc,gap,t,shots in L:
        if quiet: o.append(f"> {gap:.2f} | {t or '.'} | {len(t.split())/PACE+.12*len(re.findall('[,:]',t)) if t else 1.7:.2f}")
        elif t is None: # no words: its shot plays after the last line, and the next line waits for it
            end=float(open(V+f"voices3/{name}-{n-1}.words",encoding="utf-8").read().splitlines()[-1].split("\t")[2])
            for s in shots:
                head,_,ex=s.partition("|"); o.append(f"w14-{head.strip()} +{end+gap:.2f}"+(" | "+ex if ex else ""))
            wait=gap+1.7; continue
        else:
            w=[x.split("\t")[0] for x in open(V+f"voices3/{name}-{n}.words",encoding="utf-8").read().splitlines() if x]; m=t.split()
            if len(w)!=len(m): sys.exit(f"line {n}: {len(w)} spoken, {len(m)} written")
            o.append(f"> {gap+wait:.2f} | {t}"); wait=0
        n+=1
        for s in shots:
            if s.startswith("END"): o.append(f"x-end 0.1 1 - end {s.split()[1]} | end:0"); continue
            head,_,ex=s.partition("|"); o.append("w14-"+head.strip()+(" | "+ex if ex else ""))
    open(V+f"stories3/{name}.txt","w",encoding="utf-8").write("\n".join(o)+"\n"); print(name,n,"lines")
if __name__=="__main__": write((sys.argv+["quiet"])[1]=="quiet")
