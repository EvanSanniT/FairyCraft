import sys; sys.path.insert(0,"D:/FairyCraft/workshop/games"); from cutlib import *
G="FFC43A"
L=[
("Empty seats",.05,"In seven *days,* every *seat* in this arena will be *full.*",["open3 .3 1 - tense|panel:.25:FFC43A:7 DAYS TO THE/GRAND MAGIC/GAMES;sound:.05:boom:.8"]),
("Day one",.12,"Right now it's just *him,* so he trains. On day *one,* the wolves knock him *flat.*",["d1gate .9 1 - tense|sound:.1:boom:.5","d1run 1.25 1 - battle @8|panel:0:FFB02E:DAY/1","d1hit .3 1 - battle @12|hurt:.45;"+H(10,2,.45)]),
("Day three",.18,"By day *three,* he's the one still *standing.*",["d3swing .28 1 - battle|panel:0:FFB02E:DAY/3;sound:.75:boom:.9"]),
("Day six",.18,"And by day *six,* nothing lasts longer than *one* *breath.*",["d6harpy2 .42 1 - battle|panel:0:FFB02E:DAY/6;sound:.3:hit:.8","d6ogre .42 1 - battle @3|sound:.25:hit:.9","d6tiger .42 1 - battle @6|sound:.2:hit:.9","d6demon3 .95 1 - battle @8|sound:.25:boom:1"]),
("The Games",.3,"Then the seats fill *up,* and *everyone* finds out what he's been doing *here.*",["gopen .3 1 - battle|sound:0:win:.4","gcrowd .2 1 - battle @5","gdive .3 1 - tense @8"]),
("The Games",.15,None,["gface .4 1 - tense|hush:.1:.6","gwings4 .45 .8 - battle +.75|sound:.35:boom:1;stamp:1.3:FFC43A:CHAMPION"],2.6),
("The whole town",.2,"That *night,* a whole *town* cheers for someone *nobody* knew a week ago.",["s1 3.7 1 - win|sound:.1:win:.5","r0b .3 1 - win @7"]),
("Your turn",.25,"Somebody has to *win* the next one. It might as well be *you.*",["END end 1.8"])]
if __name__=="__main__": write("s15-empty-seats","41 126 43 training","es-",L,"voice" not in sys.argv,3.62)
