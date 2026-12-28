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
cmd effect clear @p saturation
handheld 1
wait 40
school fire_dragon_slayer""".split("\n"): w(l)

boss(9); w("wait 6")
rec("a-bolt0","cam me 20 0 5.6 1.5 82 2.4 0 5.2 1.4 82 2.5","wait 4")
w("school lightning_dragon_slayer"); w("wait 4")
rec("a-bolt","cam me 60 -8 5.6 1.5 82 2.4 -14 5.2 1.4 82 2.5","wait 3\ncast lightning_dragons_roar\nwait 36")
w("school fire_dragon_slayer")
boss(7)
rec("b-now","cam me 70 10 6 1.6 84 2.8 -2 5.2 1.4 84 3","wait 5\ncast crimson_lotus_fire_dragons_fist\nwait 12\nhurt .5\nwait 5\nhurt .3\nwait 34")
boss(8); w("face 0 45"); w("sneak on"); w("wait 3")
rec("b-up","cam me 60 -10 4.8 1 84 2.6 -4 4.2 .9 84 2.8","wait 40")
w("sneak off"); w("face 0 0")
boss(9); w("power dragon_force"); w("wait 45")
rec("b-all","cam me 70 -12 6 1.6 84 2.6 -5 5.2 1.5 84 2.8","wait 4\ncast fire_dragons_roar\nwait 14\nhurt .3\nwait 26")
boss(8); w("power dragon_force"); w("wait 45")
rec("b-end","cam me 90 10 6.6 1.7 84 2.8 3 7.6 1.9 84 2.8","wait 3\ncast crimson_lotus_fire_dragons_fist\nwait 12\nslay\nwait 50")
w("leave"); w("quit")
open("run3/s8.txt","w").write("\n".join(o)+"\n")
