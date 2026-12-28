B='@e[tag=foe,distance=..120,limit=1]'
o=[]; w=o.append
def boss(d=11,scale=3.1,yaw=0):
    for l in f"""leave
wait 6
clear
sneak off
hand off
cmd execute in minecraft:overworld run tp @p -723.5 67 642.5 {yaw} 0
face {yaw} 0
wait 4
lord any -724 67 652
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
    for _ in range(n): w(R+"minecraft:end_rod ^.6 ^6.5 ^2.4 .12 .12 .05 .03 1 force"); w(R+"minecraft:glow ^.6 ^6.5 ^2.4 .3 .3 .1 .1 6 force"); w(f"wait {step}")
def rec2(n,cam,f,pre=1):
    w(cam); w(f"wait {pre}"); w("rec "+n); f(); w("stop"); w("hand off")

for l in """flashes .22
numbers off
names off
exceed off
cmd pet away
clear
aim me
free
cmd gamemode survival @p
cmd time set 2300
cmd clear @p
god off
cmd team add film
cmd team modify film nametagVisibility never
cmd team modify film collisionRule never
cmd effect give @p resistance infinite 4 true
cmd effect give @p saturation infinite 4 true
handheld 1
wait 5
school fire_dragon_slayer""".split("\n"): w(l)
boss(9); w("bossai on")
rec("a-hit1","cam me 100 9 5.6 1.5 84 2.8 3 5 1.3 84 3","wait 70",1)
boss(9)
rec("a-fire","cam me 60 -14 5.6 1.5 82 2.4 -8 5.2 1.4 82 2.5","wait 4\ncast fire_dragons_roar\nwait 40")
w("school ice_make"); w("wait 4")
rec("a-ice","cam me 60 14 5.6 1.5 82 2.4 8 5.2 1.4 82 2.5","wait 3\ncast ice_make_lance\nwait 40")
w("school lightning_dragon_slayer"); w("wait 4")
rec("a-bolt","cam me 60 -8 5.6 1.5 82 2.4 -14 5.2 1.4 82 2.5","wait 3\ncast lightning_dragons_roar\nwait 36")
w("school fire_dragon_slayer")
boss(5); w("bossai on"); rec2("b-core","cam boss 100 -6 7.5 .5 70 2 4 6 .5 70 2.4",lambda:core(26))
boss(7); w("bossai on"); rec2("b-core2","cam me 100 10 5 .6 84 3.4 3 4.4 .5 84 3.8",lambda:core(26))
w("wait 40")
boss(9); w("bossai on")
rec("b-dodge1","cam me 130 -8 8 3 80 2.2 8 7.5 2.8 80 2.2","keys d sprint\nwait 20\nkeys w a sprint jump\nwait 24\nkeys d sprint\nwait 24\nkeys s jump sprint\nwait 20",1)
boss(7)
rec("b-now","cam me 70 10 6 1.6 84 2.8 -2 5.2 1.4 84 3","wait 5\ncast crimson_lotus_fire_dragons_fist\nwait 12\nhurt .5\nshake 1\nwait 5\nhurt .3\nwait 34")
w("face 0 50"); w("sneak on"); w("wait 3")
rec("b-up","cam me 60 -12 4.6 .9 84 3 -4 4 .8 84 3.2","wait 40")
w("sneak off"); w("face 0 0"); w("aim boss"); w("power dragon_force"); w("wait 45")
rec("b-all","cam me 70 -14 6.4 1.6 84 2.8 -5 5.6 1.5 84 3","wait 4\ncast fire_dragons_roar\nwait 16\nhurt .3\nshake 1\nwait 30")
rec("b-end","cam me 90 12 7 1.7 84 3 2 8 1.9 84 3","wait 3\ncast crimson_lotus_fire_dragons_fist\nwait 12\nshake 1\nslay\nwait 56")
w("clear"); w("cmd clear @p"); w("wait 30"); w("aim me"); w("free"); w("face 0 -6"); w("wait 6")
rec("b-win","cam me 60 166 4.2 .4 70 .4 188 3.4 .3 70 .5","keys jump\nwait 5\nkeys d\nwait 3\nhand off\nwait 28")
rec("b-one","cam me 50 176 2.6 .1 62 .3 180 2.2 .1 62 .3","look 0 -6\nwait 30")
w("leave")
A="cmd execute in minecraft:overworld positioned -884.5 0 43.5 positioned over motion_blocking_no_leaves run tp @p ~ ~ ~ 180 0"
w("cmd execute in minecraft:overworld run tp @p -884.5 90 60 180 0"); w("wait 40"); w("cmd execute at @p run kill @e[type=!player,distance=..60]")
for n,t,c,b in (("t-1",800,"cam me 50 160 4.4 .5 76 .8 176 4 .5 76 .8","keys w sprint\nwait 10\nkeys w sprint jump\nwait 12\nkeys d sprint\nwait 14"),
                ("t-2",6000,"cam me 50 -16 5.4 1.2 78 1.4 -4 5 1.1 78 1.6","keys a sprint jump\nwait 13\nkeys d sprint jump\nwait 13\nkeys a sprint\nwait 12"),
                ("t-3",12600,"cam me 50 168 4 .4 74 .6 184 3.4 .3 74 .6","wait 3\ncast crimson_lotus_exploding_flame_blade\nwait 36")):
    w(f"cmd time set {t}"); w(A); w("face 180 0"); w("wait 12"); w("where"); rec(n,c,b)
w("cmd time set 2300"); w("cmd gamemode spectator @p"); w("cmd execute in minecraft:overworld run tp @p 0.5 90 -30 180 20"); w("wait 60")
rec("end","fly 100 0 96 34 0 70 -60 78 0 86 16 0 72 -60 72","wait 80")
w("quit")
open("run3/s6.txt","w").write("\n".join(o)+"\n")
