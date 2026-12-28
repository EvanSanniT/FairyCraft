B='@e[tag=foe,distance=..120,limit=1]'
o=[]; w=o.append
def boss(d=11,scale=3.1,yaw=0):
    for l in f"""leave
wait 6
clear
sneak off
hand off
cmd execute in minecraft:overworld run tp @p -723.5 67 636.5 {yaw} 0
face {yaw} 0
wait 4
lord any -724 67 648
wait 5
bossai off
cmd execute at @p run tag @e[name="Wandering Colossus",distance=..60] add foe
bossfront {d}
aim boss
cmd execute at @p run attribute {B} minecraft:generic.scale base set {scale}
cmd execute at @p run team join film {B}
cmd execute at @p run data merge entity {B} {{Glowing:0b}}
wait 6""".split("\n"): w(l)
def rec(n,cam,body,pre=4):
    w(cam); w(f"wait {pre}"); w("rec "+n)
    for l in body.strip().split("\n"): w(l.strip())
    w("stop"); w("hand off")

R=f"cmd execute at @p as {B} at @s run particle "
def core(n,step=2):
    for _ in range(n): w(R+"minecraft:end_rod ^ ^5.4 ^2.1 .35 .35 .35 .02 10 force"); w(R+"minecraft:happy_villager ^ ^5.4 ^2.2 .5 .5 .3 0 6 force"); w(f"wait {step}")
def rec2(n,cam,f,pre=1):
    w(cam); w(f"wait {pre}"); w("rec "+n); f(); w("stop"); w("hand off")
# its core lights up while the arms go up
for n,cam in (("b-core","cam boss 100 -6 7.5 -1 70 1 4 6 -1 70 1.4"),("b-core2","cam duel 100 6 4.4 .3 84 3 0 4 .2 84 3.4")):
    boss(5); w("bossai on"); rec2(n,cam,lambda:core(34))
# attempt 100: walks in, dodges
boss(18)
rec("b-100","cam me 60 -12 3.8 .1 82 2.4 -4 4.6 .1 82 2.8","keys w\nwait 44")
boss(9); w("bossai on")
rec("b-dodge1","cam duel 130 0 5 1 82 1.6 0 5 1 82 1.6","wait 8\nkeys d sprint\nwait 20\nkeys a sprint\nwait 26\nkeys d sprint\nwait 26\nkeys s jump sprint\nwait 22",1)
boss(9); w("bossai on")
rec("b-dodge2","cam me 100 10 8 3.4 78 2 -8 7.5 3 78 2","wait 14\nkeys s sprint jump\nwait 14\nkeys d sprint\nwait 24\nkeys w a sprint\nwait 24\nkeys s sprint jump\nwait 14",1)
boss(8); w("bossai on")
rec2("b-wait","cam me 60 172 2.6 .2 62 .3 186 2.1 .2 62 .3",lambda:core(24))
# the hit
boss(5)
rec("b-now","cam duel 70 8 5.2 .5 84 2.2 -4 4.6 .4 84 2.4","wait 6\ncast crimson_lotus_fire_dragons_fist\nwait 14\nhurt .5\nshake 1\nwait 5\nhurt .3\nwait 40")
rec("b-up","cam duel 60 -10 5 .3 84 2.4 -4 4.4 .2 84 2.8","wait 44")
# everything
boss(8)
w("power dragon_force"); w("wait 45")
rec("b-power","cam me 60 166 3.6 .2 70 .5 186 3 .2 70 .5","wait 40")
rec("b-all","cam duel 70 -10 5.6 .9 84 2.2 -4 5 .8 84 2.4","wait 4\ncast fire_dragons_roar\nwait 16\nhurt .3\nshake 1\nwait 40")
rec("b-end","cam duel 90 8 5.6 .6 86 2.4 -2 6.4 .5 86 2.6","wait 3\ncast crimson_lotus_fire_dragons_fist\nwait 14\nshake 1\nslay\nwait 60")
w("clear"); w("wait 10")
rec("b-win","cam me 60 166 4 .2 70 .5 188 3.4 .2 70 .6","keys jump\nwait 6\nhand off\nwait 34")
# he turns round
boss(17,8.5)
rec("b-turn","cam me 70 -10 5.5 .2 84 3 4 6.6 .1 88 6","wait 54")
rec("b-one","cam me 50 176 2.6 .1 62 .3 180 2.2 .1 62 .3","wait 30")
w("bossai on")
rec("b-smash","cam me 80 -8 6 .1 90 6 6 7 .1 90 6","wait 60",1)
w("leave")
open("run3/s2.txt","w").write("\n".join(o)+"\n")
